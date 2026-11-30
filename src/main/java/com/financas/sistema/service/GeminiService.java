package com.financas.sistema.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.financas.sistema.domain.enums.StatusTransacao;
import com.financas.sistema.domain.enums.TipoClassificacao;
import com.financas.sistema.domain.enums.TipoTransacao;
import com.financas.sistema.domain.model.PerfilFinanceiro;
import com.financas.sistema.domain.model.Transacao;
import com.financas.sistema.service.ai.AiProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class GeminiService implements AiProvider {

    private final RestClient geminiClient;
    private final RestClient groqClient;
    private final ObjectMapper objectMapper;

    @Value("${gemini.api.key:}")
    private String geminiApiKey;

    @Value("${groq.api.key:}")
    private String groqApiKey;

    public GeminiService(RestClient.Builder restClientBuilder, ObjectMapper objectMapper) {
        SimpleClientHttpRequestFactory fastTimeout = new SimpleClientHttpRequestFactory();
        fastTimeout.setConnectTimeout(3000);
        fastTimeout.setReadTimeout(8000);

        this.geminiClient = restClientBuilder
                .baseUrl("https://generativelanguage.googleapis.com/v1beta")
                .requestFactory(fastTimeout)
                .build();

        this.groqClient = restClientBuilder
                .baseUrl("https://api.groq.com/openai/v1")
                .requestFactory(fastTimeout)
                .build();

        this.objectMapper = objectMapper;
    }

    private boolean temChaveGemini() {
        return geminiApiKey != null && !geminiApiKey.isBlank() && !geminiApiKey.equals("sua_chave_aqui");
    }

    private boolean temChaveGroq() {
        return groqApiKey != null && !groqApiKey.isBlank();
    }

    public String chamarIaComFailover(String prompt) {
        // 1ª Camada: Google Gemini
        if (temChaveGemini()) {
            for (String modelo : List.of("gemini-3.8-flash", "gemini-3.8-flash-lite")) {
                try {
                    Map<String, Object> body = Map.of(
                            "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt))))
                    );
                    String raw = geminiClient.post()
                            .uri("/models/" + modelo + ":generateContent")
                            .header("x-goog-api-key", geminiApiKey.trim())
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(body)
                            .retrieve()
                            .body(String.class);

                    JsonNode root = objectMapper.readTree(raw);
                    return root.path("candidates").get(0)
                            .path("content").path("parts").get(0)
                            .path("text").asText();
                } catch (Exception e) {
                    System.err.println("[IA] Falha no Gemini (" + modelo + "): " + e.getMessage());
                }
            }
        }

        // 2ª Camada: Groq (Llama 3.3 70B)
        if (temChaveGroq()) {
            try {
                Map<String, Object> body = Map.of(
                        "model", "llama-3.3-70b-versatile",
                        "messages", List.of(Map.of("role", "user", "content", prompt)),
                        "temperature", 0.3
                );
                String raw = groqClient.post()
                        .uri("/chat/completions")
                        .header("Authorization", "Bearer " + groqApiKey.trim())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(String.class);

                JsonNode root = objectMapper.readTree(raw);
                return root.path("choices").get(0)
                        .path("message").path("content").asText();
            } catch (Exception e) {
                System.err.println("[IA] Falha na Groq: " + e.getMessage());
            }
        } else {
            System.err.println("[IA] GROQ_API_KEY não carregada no ambiente. Reinicie o VS Code se acabou de rodar setx.");
        }

        throw new RuntimeException("Provedores em nuvem indisponíveis.");
    }

    public String gerarParecerSimulacao(String resumoSanitizado, boolean metaComprometida) {
        String prompt = """
                Você é um consultor financeiro. Os cálculos abaixo foram feitos deterministicamente no backend.
                Não refaça nem altere números. Compare os cenários, destaque o efeito sobre a meta mensal
                e dê uma recomendação consultiva breve, sem inventar dados não informados.

                Resumo anonimizado:
                %s
                """.formatted(resumoSanitizado);
        try {
            return chamarIaComFailover(prompt);
        } catch (RuntimeException e) {
            if (metaComprometida) {
                return "Parecer local: a parcela ultrapassa a margem disponível depois dos gastos fixos "
                        + "e da meta de economia. Prefira a compra adiada ou aumente a entrada.";
            }
            return "Parecer local: a parcela cabe na margem mensal estimada. Compare a economia de juros "
                    + "com o prazo de poupança e preserve a meta mensal antes de assumir o financiamento.";
        }
    }

    @Override
    public String detectarCategoria(String descricao) {
        String desc = descricao.toLowerCase();
        if (desc.contains("ifood") || desc.contains("burger") || desc.contains("outback") || desc.contains("restaurante") || desc.contains("pizza")) {
            return "Restaurante";
        } else if (desc.contains("mercado") || desc.contains("assai") || desc.contains("guanabara") || desc.contains("padaria")) {
            return "Supermercado";
        } else if (desc.contains("uber") || desc.contains("99") || desc.contains("posto") || desc.contains("gasolina") || desc.contains("jae")) {
            return "Transporte";
        } else if (desc.contains("netflix") || desc.contains("spotify") || desc.contains("steam") || desc.contains("cinema") || desc.contains("ps5")) {
            return "Lazer";
        } else if (desc.contains("farmacia") || desc.contains("drogaria")) {
            return "Saúde";
        }
        return "Outros";
    }

    @Override
    public String gerarPerguntaCompra(String descricao, BigDecimal valor) {
        try {
            String prompt = String.format("""
                Você é o assistente financeiro pessoal do Carlos e da Cecília.
                Foi registrada uma compra: "%s" no valor de R$ %.2f.
                Escreva UMA única frase curta, amigável e direta perguntando se essa compra foi uma necessidade ou vontade própria. Sem aspas.
                """, descricao, valor);
            return chamarIaComFailover(prompt).trim();
        } catch (Exception e) {
            return String.format("Gasto de R$ %.2f em '%s' registrado. Foi necessidade ou vontade própria?", valor, descricao);
        }
    }

    private String normalizar(String texto) {
        return Normalizer.normalize(texto.toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }

    private int extrairParcelas(String textoNorm) {
        Matcher mNum = Pattern.compile("(\\d{1,2})\\s*(?:x|vezes|parcelas)").matcher(textoNorm);
        if (mNum.find()) {
            return Math.max(1, Integer.parseInt(mNum.group(1)));
        }
        Map<String, Integer> palavras = Map.ofEntries(
                Map.entry("duas", 2), Map.entry("dois", 2), Map.entry("tres", 3),
                Map.entry("quatro", 4), Map.entry("cinco", 5), Map.entry("seis", 6),
                Map.entry("sete", 7), Map.entry("oito", 8), Map.entry("nove", 9),
                Map.entry("dez", 10), Map.entry("onze", 11), Map.entry("doze", 12)
        );
        for (var entry : palavras.entrySet()) {
            if (textoNorm.matches(".*\\b" + entry.getKey() + "\\s*(?:x|vezes|parcelas)\\b.*")) {
                return entry.getValue();
            }
        }
        return 1;
    }

    private BigDecimal extrairValorMonetario(String textoNorm) {
        // 1. Tenta capturar valores numéricos (ex: 3800, 3.800,00, R$ 3800) ignorando "10x" ou "ps5"
        String semParcelas = textoNorm.replaceAll("\\b\\d{1,2}\\s*(?:x|vezes|parcelas)\\b", " ");
        Matcher mDigit = Pattern.compile("(?:r\\$\\s*)?(?<![a-z0-9])(\\d{1,3}(?:\\.\\d{3})+(?:,\\d{1,2})?|\\d+(?:[.,]\\d{1,2})?)(?![a-z0-9])").matcher(semParcelas);
        BigDecimal maiorEncontrado = BigDecimal.ZERO;
        while (mDigit.find()) {
            String raw = mDigit.group(1);
            if (raw.contains(".") && raw.contains(",")) {
                raw = raw.replace(".", "").replace(",", ".");
            } else if (raw.contains(",")) {
                raw = raw.replace(",", ".");
            } else if (raw.matches("\\d{1,3}\\.\\d{3}")) {
                raw = raw.replace(".", "");
            }
            BigDecimal val = new BigDecimal(raw);
            if (val.compareTo(maiorEncontrado) > 0) {
                maiorEncontrado = val;
            }
        }
        if (maiorEncontrado.compareTo(BigDecimal.ZERO) > 0) {
            return maiorEncontrado;
        }

        // 2. Fallback para valores escritos por extenso em português (ex: "tres mil e oitocentos")
        Map<String, Integer> nums = Map.ofEntries(
                Map.entry("um", 1), Map.entry("uma", 1), Map.entry("dois", 2), Map.entry("duas", 2),
                Map.entry("tres", 3), Map.entry("quatro", 4), Map.entry("cinco", 5),
                Map.entry("seis", 6), Map.entry("sete", 7), Map.entry("oito", 8), Map.entry("nove", 9),
                Map.entry("dez", 10), Map.entry("vinte", 20), Map.entry("trinta", 30),
                Map.entry("quarenta", 40), Map.entry("cinquenta", 50), Map.entry("sessenta", 60),
                Map.entry("setenta", 70), Map.entry("oitenta", 80), Map.entry("noventa", 90),
                Map.entry("cem", 100), Map.entry("cento", 100), Map.entry("duzentos", 200),
                Map.entry("trezentos", 300), Map.entry("quatrocentos", 400), Map.entry("quinhentos", 500),
                Map.entry("seiscentos", 600), Map.entry("setecentos", 700), Map.entry("oitocentos", 800),
                Map.entry("novecentos", 900)
        );

        int total = 0;
        int atual = 0;
        for (String token : semParcelas.replaceAll("[^a-z\\s]", " ").split("\\s+")) {
            if (token.equals("mil")) {
                total += (atual == 0 ? 1 : atual) * 1000;
                atual = 0;
            } else if (nums.containsKey(token)) {
                atual += nums.get(token);
            }
        }
        total += atual;
        return total > 0 ? BigDecimal.valueOf(total) : BigDecimal.ZERO;
    }

    private String responderPeloMotorLocal(String pergunta, PerfilFinanceiro perfil, List<Transacao> transacoes,
                                           BigDecimal totalGeral, BigDecimal totalNecessario, BigDecimal totalVontade) {
        String p = normalizar(pergunta);
        BigDecimal renda = perfil != null ? perfil.getRendaMensalLiquida() : BigDecimal.ZERO;
        BigDecimal fixos = perfil != null && perfil.getGastosFixosPrevistos() != null ? perfil.getGastosFixosPrevistos() : BigDecimal.ZERO;
        BigDecimal metaMensal = perfil != null ? perfil.getMetaEconomiaMensal() : BigDecimal.ZERO;
        BigDecimal saldoLivre = renda.subtract(totalGeral);
        BigDecimal tetoGastos = renda.subtract(metaMensal);

        // Simulação de compra (ex: "comprar um ps5 de 3800 em 10x")
        boolean ehSimulacaoCompra = p.contains("comprar") || p.contains("vale a pena") || p.contains("parcela")
                || p.contains("parcelado") || p.contains("vezes") || p.contains("adquirir") || p.contains("afetar");
        BigDecimal valorCompra = extrairValorMonetario(p);

        if (ehSimulacaoCompra && valorCompra.compareTo(BigDecimal.ZERO) > 0) {
            int parcelas = extrairParcelas(p);
            BigDecimal valorParcela = valorCompra.divide(BigDecimal.valueOf(parcelas), 2, RoundingMode.HALF_UP);
            BigDecimal novoTotalMes = totalGeral.add(valorParcela);
            BigDecimal margemAposCompra = tetoGastos.subtract(novoTotalMes);
            BigDecimal margemComFixos = margemAposCompra.subtract(fixos);
            BigDecimal percRenda = renda.compareTo(BigDecimal.ZERO) > 0
                    ? valorParcela.multiply(BigDecimal.valueOf(100)).divide(renda, 1, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            String veredito;
            if (margemAposCompra.compareTo(BigDecimal.ZERO) < 0) {
                veredito = "❌ **Não recomendado agora:** a parcela estoura seu teto ideal de gastos e compromete sua meta de economia mensal.";
            } else if (margemComFixos.compareTo(BigDecimal.ZERO) < 0) {
                veredito = "⚠️ **Atenção (Impacto nos Fixos):** cabe no teto atual, mas ao somar seus gastos fixos previstos (R$ "
                        + String.format("%.2f", fixos) + "), vai apertar sua meta de guardar R$ " + String.format("%.2f", metaMensal) + "/mês.";
            } else {
                veredito = "✅ **Viável no orçamento do mês:** a parcela cabe dentro do seu teto mesmo preservando sua meta de economia e os gastos fixos previstos.";
            }

            return String.format("""
                🛒 **Simulação de Impacto Financeiro:**
                • **Compra:** R$ %.2f (%dx de **R$ %.2f/mês** — **%s%%** da sua renda líquida)
                • **Categoria:** Vontade Própria / Lazer (compromete o orçamento pelos próximos **%d meses**)
                • **Impacto neste mês:** seus gastos sobem de R$ %.2f para **R$ %.2f** (teto ideal: R$ %.2f)
                • **Margem livre após parcela:** R$ %.2f no teto (ou **R$ %.2f** já descontando R$ %.2f de gastos fixos previstos)

                %s
                """, valorCompra, parcelas, valorParcela, percRenda, parcelas,
                    totalGeral, novoTotalMes, tetoGastos, margemAposCompra, margemComFixos, fixos, veredito);
        }

        if (p.contains("meta") || p.contains("reserva") || p.contains("guardar")) {
            if (perfil == null) return "Configure sua meta no botão **⚙️ Renda & Metas** no topo.";
            BigDecimal faltaMeta = perfil.getValorAlvoMeta().subtract(perfil.getValorAtualGuardado()).max(BigDecimal.ZERO);
            BigDecimal margem = tetoGastos.subtract(totalGeral);
            return String.format("""
                🎯 **Análise da Meta (%s):**
                • Progresso atual: **R$ %.2f** de **R$ %.2f** (faltam **R$ %.2f**).
                • Para bater a economia alvo de **R$ %.2f/mês**, seu teto de gastos é **R$ %.2f**.
                • Como vocês gastaram **R$ %.2f**, ainda há **R$ %.2f** de margem segura neste mês.
                """, perfil.getNomeMetaPrincipal(), perfil.getValorAtualGuardado(), perfil.getValorAlvoMeta(),
                    faltaMeta, metaMensal, tetoGastos, totalGeral, margem);
        }

        if (p.contains("impulso") || p.contains("vontade") || p.contains("economizar") || p.contains("cortar")) {
            BigDecimal projecaoAnual = totalVontade.multiply(BigDecimal.valueOf(12));
            return String.format("""
                💡 **Análise de Impulsos & Economia:**
                • Gastos classificados como **Vontade Própria**: **R$ %.2f** (contra **R$ %.2f** em Necessários).
                • Se vocês redirecionarem esse valor mensal para a meta, acumulam **R$ %.2f** extras em 12 meses.
                """, totalVontade, totalNecessario, projecaoAnual);
        }

        String maiorCategoria = transacoes.stream()
                .collect(Collectors.groupingBy(t -> t.getCategoria() != null ? t.getCategoria() : "Outros",
                        Collectors.reducing(BigDecimal.ZERO, Transacao::getValor, BigDecimal::add)))
                .entrySet().stream()
                .max(Comparator.comparing(Map.Entry::getValue))
                .map(e -> String.format("%s (R$ %.2f)", e.getKey(), e.getValue()))
                .orElse("Nenhuma");

        BigDecimal percTeto = tetoGastos.compareTo(BigDecimal.ZERO) > 0
                ? totalGeral.multiply(BigDecimal.valueOf(100)).divide(tetoGastos, 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        return String.format("""
            📊 **Diagnóstico Instantâneo do Mês:**
            • Renda Líquida: **R$ %.2f** | Saldo Livre Hoje: **R$ %.2f**
            • Total Gasto: **R$ %.2f** (**%s%%** do teto ideal de R$ %.2f)
            • Maior peso no orçamento: **%s**
            • Necessário: **R$ %.2f** | Vontade própria: **R$ %.2f**
            """, renda, saldoLivre, totalGeral, percTeto, tetoGastos, maiorCategoria, totalNecessario, totalVontade);
    }

    @Override
    public String conversarSobreFinancas(
            String mensagemUsuario, List<Transacao> transacoes, PerfilFinanceiro perfil) {
        YearMonth mesAtual = YearMonth.now();
        List<Transacao> transacoesDoMes = transacoes.stream()
                .filter(t -> t.getDataTransacao() != null
                        && YearMonth.from(t.getDataTransacao()).equals(mesAtual))
                .toList();
        List<Transacao> despesasPagas = transacoesDoMes.stream()
                .filter(t -> t.getTipo() == null || t.getTipo() == TipoTransacao.DESPESA)
                .filter(t -> t.getStatus() == null || t.getStatus() == StatusTransacao.PAGO)
                .toList();
        BigDecimal totalGeral = despesasPagas.stream()
                .map(Transacao::getValor).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalReceitas = transacoesDoMes.stream()
                .filter(t -> t.getTipo() == TipoTransacao.RECEITA)
                .filter(t -> t.getStatus() == null || t.getStatus() == StatusTransacao.PAGO)
                .map(Transacao::getValor).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalNecessario = despesasPagas.stream()
                .filter(t -> t.getClassificacao() == TipoClassificacao.NECESSARIO)
                .map(Transacao::getValor).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalVontade = despesasPagas.stream()
                .filter(t -> t.getClassificacao() == TipoClassificacao.VONTADE_PROPRIA)
                .map(Transacao::getValor).reduce(BigDecimal.ZERO, BigDecimal::add);

        StringBuilder contexto = new StringBuilder();
        if (perfil != null) {
            BigDecimal saldoDisponivel = perfil.getRendaMensalLiquida().subtract(totalGeral);
            BigDecimal tetoGastos = perfil.getRendaMensalLiquida().subtract(perfil.getMetaEconomiaMensal());
            BigDecimal margemParaMeta = tetoGastos.subtract(totalGeral);

            contexto.append(String.format("""
                PERFIL FINANCEIRO DO CASAL:
                - Renda Mensal Líquida: R$ %.2f
                - Gastos Fixos Previstos: R$ %.2f
                - Meta de Economia Mensal: R$ %.2f
                - Receitas Registradas no Mês: R$ %.2f
                - Teto Ideal de Gastos no Mês (Renda - Meta Economia): R$ %.2f
                - Total Já Gasto no Mês: R$ %.2f
                - Total Já Classificado como Vontade Própria: R$ %.2f
                - Saldo Realmente Disponível Hoje: R$ %.2f
                - Margem Restante para Não Furar a Meta de Economia: R$ %.2f
                - Meta Principal: %s (Guardado: R$ %.2f de R$ %.2f)

                """, perfil.getRendaMensalLiquida(), perfil.getGastosFixosPrevistos(),
                    perfil.getMetaEconomiaMensal(), totalReceitas, tetoGastos, totalGeral, totalVontade, saldoDisponivel,
                    margemParaMeta, perfil.getNomeMetaPrincipal(), perfil.getValorAtualGuardado(), perfil.getValorAlvoMeta()));
        }

        contexto.append("TRANSAÇÕES DO MÊS:\n");
        for (Transacao t : transacoesDoMes) {
            String quem = t.getRespondidoPor() != null ? t.getRespondidoPor().getNome() : "Não classificado";
            contexto.append(String.format(
                    "- %s | R$ %.2f | Categoria: %s | Banco: %s | Operação: %s | Status: %s | Classificação: %s | Por: %s\n",
                    t.getDescricao(), t.getValor(), t.getCategoria(), t.getBancoOrigem(),
                    t.getTipo(), t.getStatus(), t.getClassificacao(), quem));
        }

        String prompt = String.format("""
            Você é o consultor financeiro pessoal do Carlos (administrador) e da Cecília (usuária autorizada).
            Responda à pergunta usando EXCLUSIVAMENTE os dados financeiros reais fornecidos abaixo.

            REGRAS QUANDO O USUÁRIO PERGUNTAR SE VALE A PENA COMPRAR ALGO OU SIMULAR UMA COMPRA:
            1. Calcule o valor da parcela mensal (se for parcelado) e o percentual da renda líquida comprometido.
            2. Classifique a compra como "Vontade Própria / Lazer" (ou "Necessidade" se for item essencial) e mostre quanto os gastos de Vontade Própria vão subir.
            3. Compare (Total Já Gasto + Gastos Fixos Previstos + Nova Parcela) contra o Teto Ideal de Gastos para verificar se fura a Meta de Economia Mensal.
            4. Alerte sobre o comprometimento futuro (quantos meses o orçamento ficará preso com essa parcela).
            5. Dê um veredito direto (Vale a pena agora / Vale com cautela / Melhor adiar) e sugira uma estratégia prática (ex.: poupar a parcela por X meses para comprar à vista com desconto sem comprometer o limite).

            %s

            Pergunta do usuário: "%s"
            """, contexto, mensagemUsuario);

        try {
            return chamarIaComFailover(prompt);
        } catch (RuntimeException e) {
            return responderPeloMotorLocal(
                    mensagemUsuario, perfil, despesasPagas, totalGeral, totalNecessario, totalVontade);
        }
    }
}