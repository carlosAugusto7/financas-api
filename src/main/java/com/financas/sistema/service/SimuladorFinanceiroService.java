package com.financas.sistema.service;

import com.financas.sistema.domain.model.PerfilFinanceiro;
import com.financas.sistema.domain.model.Usuario;
import com.financas.sistema.dto.CenarioSimulacaoDTO;
import com.financas.sistema.dto.SimulacaoRequestDTO;
import com.financas.sistema.dto.SimulacaoResponseDTO;
import com.financas.sistema.repository.PerfilFinanceiroRepository;
import com.financas.sistema.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

@Service
public class SimuladorFinanceiroService {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);
    private static final BigDecimal VINTE_POR_CENTO = new BigDecimal("0.20");
    private static final MathContext PRECISAO = MathContext.DECIMAL128;

    private final UsuarioRepository usuarioRepository;
    private final PerfilFinanceiroRepository perfilFinanceiroRepository;
    private final GeminiService geminiService;

    public SimuladorFinanceiroService(
            UsuarioRepository usuarioRepository,
            PerfilFinanceiroRepository perfilFinanceiroRepository,
            GeminiService geminiService) {
        this.usuarioRepository = usuarioRepository;
        this.perfilFinanceiroRepository = perfilFinanceiroRepository;
        this.geminiService = geminiService;
    }

    @Transactional(readOnly = true)
    public SimulacaoResponseDTO simular(SimulacaoRequestDTO dados, String emailUsuario) {
        validar(dados);
        Usuario usuario = usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Usuário autenticado não encontrado."));
        PerfilFinanceiro perfil = perfilFinanceiroRepository
                .findVisibleToTitular(usuario.getId()).stream()
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Perfil financeiro não encontrado."));
        BigDecimal renda = perfil.getRendaMensalLiquida();
        if (renda == null || renda.signum() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Configure uma renda mensal positiva antes de simular.");
        }

        BigDecimal entradaAtual = dados.valorEntrada() != null
                ? dados.valorEntrada().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal financiadoAtual = dados.valorTotal().subtract(entradaAtual);
        BigDecimal taxaMensal = dados.taxaJurosMensal().movePointLeft(2);
        CenarioSimulacaoDTO cenarioAtual = calcularCenario(
                "Cenário Atual", entradaAtual, financiadoAtual,
                dados.numeroParcelas(), taxaMensal, renda);

        BigDecimal entradaVinte = dados.valorTotal()
                .multiply(VINTE_POR_CENTO)
                .setScale(2, RoundingMode.HALF_UP);
        CenarioSimulacaoDTO cenarioEntrada20Calculado = calcularCenario(
                "Entrada de 20% do valor total", entradaVinte,
                dados.valorTotal().subtract(entradaVinte),
                dados.numeroParcelas(), taxaMensal, renda);
        CenarioSimulacaoDTO cenarioEntrada20 = comEconomiaVsAtual(
                cenarioEntrada20Calculado,
                cenarioAtual.jurosTotais().subtract(cenarioEntrada20Calculado.jurosTotais()));

        int mesesParaCompra = dados.valorTotal()
                .divide(cenarioAtual.valorParcela(), 0, RoundingMode.CEILING)
                .intValueExact();
        CenarioSimulacaoDTO cenarioAdiada = new CenarioSimulacaoDTO(
                "Compra adiada (poupança mensal)",
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                dados.valorTotal().setScale(2, RoundingMode.HALF_UP),
                cenarioAtual.valorParcela(),
                dados.valorTotal().setScale(2, RoundingMode.HALF_UP),
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                percentual(cenarioAtual.valorParcela(), renda),
                cenarioAtual.jurosTotais(),
                mesesParaCompra);

        BigDecimal margemMensalParaParcelas = renda
                .subtract(valorOuZero(perfil.getGastosFixosPrevistos()))
                .subtract(valorOuZero(perfil.getMetaEconomiaMensal()));
        boolean metaComprometida = cenarioAtual.valorParcela()
                .compareTo(margemMensalParaParcelas) > 0;
        String resumoSanitizado = resumirSemIdentificadores(
                cenarioAtual, cenarioEntrada20, cenarioAdiada, metaComprometida);
        String parecer = geminiService.gerarParecerSimulacao(
                resumoSanitizado, metaComprometida);

        return new SimulacaoResponseDTO(
                dados.descricao().trim(),
                dados.valorTotal().setScale(2, RoundingMode.HALF_UP),
                cenarioAtual,
                cenarioEntrada20,
                cenarioAdiada,
                parecer);
    }

    private CenarioSimulacaoDTO calcularCenario(
            String nome,
            BigDecimal entrada,
            BigDecimal principal,
            int parcelas,
            BigDecimal taxaMensal,
            BigDecimal renda) {
        BigDecimal parcelaExata;
        if (taxaMensal.signum() == 0) {
            parcelaExata = principal.divide(BigDecimal.valueOf(parcelas), PRECISAO);
        } else {
            BigDecimal fator = BigDecimal.ONE.add(taxaMensal, PRECISAO)
                    .pow(parcelas, PRECISAO);
            BigDecimal fatorAnuidade = taxaMensal.multiply(fator, PRECISAO)
                    .divide(fator.subtract(BigDecimal.ONE, PRECISAO), PRECISAO);
            parcelaExata = principal.multiply(fatorAnuidade, PRECISAO);
        }

        BigDecimal parcela = parcelaExata.setScale(2, RoundingMode.HALF_UP)
                .max(new BigDecimal("0.01"));
        BigDecimal saldoDevedor = principal;
        BigDecimal jurosTotais = BigDecimal.ZERO;
        BigDecimal pagamentos = BigDecimal.ZERO;
        for (int numero = 1; numero <= parcelas; numero++) {
            if (saldoDevedor.signum() == 0) {
                break;
            }
            BigDecimal jurosDoMes = saldoDevedor.multiply(taxaMensal, PRECISAO)
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal valorDevido = saldoDevedor.add(jurosDoMes).setScale(2, RoundingMode.HALF_UP);
            BigDecimal parcelaDoMes = numero == parcelas || parcela.compareTo(valorDevido) >= 0
                    ? valorDevido
                    : parcela;
            BigDecimal amortizacao = parcelaDoMes.subtract(jurosDoMes);
            if (amortizacao.signum() < 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "A taxa informada não permite amortização neste prazo.");
            }
            saldoDevedor = saldoDevedor.subtract(amortizacao).max(BigDecimal.ZERO);
            pagamentos = pagamentos.add(parcelaDoMes);
            jurosTotais = jurosTotais.add(jurosDoMes);
        }

        return new CenarioSimulacaoDTO(
                nome,
                entrada.setScale(2, RoundingMode.HALF_UP),
                principal.setScale(2, RoundingMode.HALF_UP),
                parcela,
                entrada.add(pagamentos).setScale(2, RoundingMode.HALF_UP),
                jurosTotais.setScale(2, RoundingMode.HALF_UP),
                percentual(parcela, renda),
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                null);
    }

    private CenarioSimulacaoDTO comEconomiaVsAtual(
            CenarioSimulacaoDTO cenario, BigDecimal economia) {
        return new CenarioSimulacaoDTO(
                cenario.nome(),
                cenario.valorEntrada(),
                cenario.valorFinanciado(),
                cenario.valorParcela(),
                cenario.totalPago(),
                cenario.jurosTotais(),
                cenario.percentualComprometimentoRenda(),
                economia.setScale(2, RoundingMode.HALF_UP),
                cenario.mesesParaCompra());
    }

    private BigDecimal percentual(BigDecimal parcela, BigDecimal renda) {
        return parcela.multiply(CEM)
                .divide(renda, 2, RoundingMode.HALF_UP);
    }

    private String resumirSemIdentificadores(
            CenarioSimulacaoDTO atual,
            CenarioSimulacaoDTO entrada20,
            CenarioSimulacaoDTO adiada,
            boolean metaComprometida) {
        return """
                Cenário financiado: parcela %s, total %s, juros %s, comprometimento de renda %s%%.
                Cenário com entrada de 20%% do valor total: parcela %s, total %s, juros %s, economia de juros %s.
                Compra adiada: poupança mensal de %s por %d meses, custo sem juros de %s e juros evitados %s.
                A parcela atual ultrapassa o limite mensal após gastos fixos e meta de economia: %s.
                """.formatted(
                atual.valorParcela().toPlainString(), atual.totalPago().toPlainString(),
                atual.jurosTotais().toPlainString(),
                atual.percentualComprometimentoRenda().toPlainString(),
                entrada20.valorParcela().toPlainString(), entrada20.totalPago().toPlainString(),
                entrada20.jurosTotais().toPlainString(), entrada20.economiaJurosVsAtual().toPlainString(),
                adiada.valorParcela().toPlainString(), adiada.mesesParaCompra(),
                adiada.totalPago().toPlainString(), adiada.economiaJurosVsAtual().toPlainString(),
                metaComprometida ? "sim" : "não");
    }

    private BigDecimal valorOuZero(BigDecimal valor) {
        return valor != null ? valor : BigDecimal.ZERO;
    }

    private void validar(SimulacaoRequestDTO dados) {
        if (dados == null || dados.descricao() == null || dados.descricao().isBlank()
                || dados.descricao().length() > 150
                || dados.valorTotal() == null || dados.valorTotal().signum() <= 0
                || dados.taxaJurosMensal() == null || dados.taxaJurosMensal().signum() < 0
                || dados.taxaJurosMensal().compareTo(new BigDecimal("100")) > 0
                || dados.numeroParcelas() == null || dados.numeroParcelas() < 1
                || dados.numeroParcelas() > 360) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Informe descrição, valor, taxa e prazo válidos.");
        }
        if (dados.valorTotal().stripTrailingZeros().scale() > 2
                || dados.taxaJurosMensal().stripTrailingZeros().scale() > 4) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Use até duas casas para valores e quatro para a taxa.");
        }
        if (dados.valorEntrada() != null
                && (dados.valorEntrada().signum() < 0
                || dados.valorEntrada().compareTo(dados.valorTotal()) >= 0
                || dados.valorEntrada().stripTrailingZeros().scale() > 2)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "A entrada deve ser positiva ou zero e menor que o valor total.");
        }
    }
}
