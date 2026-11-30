package com.financas.sistema.config;

import com.financas.sistema.domain.enums.PerfilUsuario;
import com.financas.sistema.domain.enums.StatusTransacao;
import com.financas.sistema.domain.enums.TipoClassificacao;
import com.financas.sistema.domain.enums.TipoConta;
import com.financas.sistema.domain.enums.TipoTransacao;
import com.financas.sistema.domain.model.ContaFinanceira;
import com.financas.sistema.domain.model.PerfilFinanceiro;
import com.financas.sistema.domain.model.Transacao;
import com.financas.sistema.domain.model.Usuario;
import com.financas.sistema.repository.ContaFinanceiraRepository;
import com.financas.sistema.repository.PerfilFinanceiroRepository;
import com.financas.sistema.repository.TransacaoRepository;
import com.financas.sistema.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Configuration
@Profile("dev")
public class DataLoader implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final TransacaoRepository transacaoRepository;
    private final ContaFinanceiraRepository contaFinanceiraRepository;
    private final PerfilFinanceiroRepository perfilFinanceiroRepository;
    private final PasswordEncoder passwordEncoder;

    public DataLoader(UsuarioRepository usuarioRepository,
                      TransacaoRepository transacaoRepository,
                      ContaFinanceiraRepository contaFinanceiraRepository,
                      PerfilFinanceiroRepository perfilFinanceiroRepository,
                      PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.transacaoRepository = transacaoRepository;
        this.contaFinanceiraRepository = contaFinanceiraRepository;
        this.perfilFinanceiroRepository = perfilFinanceiroRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (usuarioRepository.count() == 0) {
            Usuario carlos = new Usuario();
            carlos.setNome("Carlos");
            carlos.setEmail("carlos@email.com");
            carlos.setSenha(passwordEncoder.encode("123456"));
            carlos.setPerfil(PerfilUsuario.ADMIN);

            Usuario cecilia = new Usuario();
            cecilia.setNome("Cecília");
            cecilia.setEmail("cecilia@email.com");
            cecilia.setSenha(passwordEncoder.encode("123456"));
            cecilia.setPerfil(PerfilUsuario.USER);

            usuarioRepository.saveAll(List.of(carlos, cecilia));

            ContaFinanceira itau = criarConta(
                    "Conta Corrente", "Itaú", TipoConta.CONTA_CORRENTE,
                    new BigDecimal("8750.00"), null, carlos, true);
            ContaFinanceira nubank = criarConta(
                    "Cartão Principal", "Nubank", TipoConta.CARTAO_CREDITO,
                    new BigDecimal("-640.00"), new BigDecimal("12000.00"), carlos, true);
            ContaFinanceira carteira = criarConta(
                    "Carteira", "Dinheiro", TipoConta.CARTEIRA,
                    new BigDecimal("250.00"), null, carlos, false);
            contaFinanceiraRepository.saveAll(List.of(itau, nubank, carteira));

            if (transacaoRepository.count() == 0) {
                Transacao salario = criarTransacao(
                        "Salário mensal", new BigDecimal("7200.00"), "Itaú", "Receita",
                        TipoTransacao.RECEITA, StatusTransacao.PAGO, TipoClassificacao.NECESSARIO,
                        LocalDateTime.now().withDayOfMonth(1), null, null, null, itau, carlos, true);
                Transacao supermercado = criarTransacao(
                        "Supermercado Guanabara", new BigDecimal("485.90"), "Itaú", "Supermercado",
                        TipoTransacao.DESPESA, StatusTransacao.PAGO, TipoClassificacao.NECESSARIO,
                        LocalDateTime.now().minusDays(3), null, null, null, itau, carlos, true);
                supermercado.setRespondidoPor(carlos);

                Transacao restaurante = criarTransacao(
                        "iFood Burger King", new BigDecimal("89.90"), "Nubank", "Restaurante",
                        TipoTransacao.DESPESA, StatusTransacao.PAGO, TipoClassificacao.VONTADE_PROPRIA,
                        LocalDateTime.now().minusDays(2), null, null, null, nubank, carlos, true);
                restaurante.setRespondidoPor(cecilia);

                Transacao parcelaFutura = criarTransacao(
                        "Notebook — parcela 2/12", new BigDecimal("310.00"), "Nubank", "Eletrônicos",
                        TipoTransacao.DESPESA, StatusTransacao.PENDENTE, TipoClassificacao.NECESSARIO,
                        LocalDateTime.now(), 2, 12, LocalDate.now().plusDays(12), nubank, carlos, true);

                Transacao pendenciaIa = criarTransacao(
                        "Padaria Pão Quente", new BigDecimal("42.30"), "Itaú", "Supermercado",
                        TipoTransacao.DESPESA, StatusTransacao.PAGO, TipoClassificacao.PENDENTE,
                        LocalDateTime.now().minusHours(5), null, null, null, itau, carlos, true);
                pendenciaIa.setPerguntaIa(
                        "Compra de R$ 42,30 na Padaria Pão Quente: foi necessária ou vontade própria?");

                Transacao despesaAtrasada = criarTransacao(
                        "Conta de internet", new BigDecimal("119.90"), "Itaú", "Moradia",
                        TipoTransacao.DESPESA, StatusTransacao.ATRASADO, TipoClassificacao.NECESSARIO,
                        LocalDateTime.now().minusDays(10), null, null,
                        LocalDate.now().minusDays(2), itau, carlos, true);
                transacaoRepository.saveAll(List.of(
                        salario, supermercado, restaurante, parcelaFutura, pendenciaIa, despesaAtrasada));
            }

            if (perfilFinanceiroRepository.count() == 0) {
                PerfilFinanceiro perfil = new PerfilFinanceiro(
                        null,
                        new BigDecimal("5500.00"),
                        new BigDecimal("2200.00"),
                        new BigDecimal("1000.00"),
                        "Reserva de Emergência",
                        new BigDecimal("15000.00"),
                        new BigDecimal("4200.00")
                );
                perfil.setTitular(carlos);
                perfil.setCompartilhada(true);
                perfilFinanceiroRepository.save(perfil);
            }
        }
    }

    private ContaFinanceira criarConta(
            String nome, String instituicao, TipoConta tipo, BigDecimal saldo,
            BigDecimal limite, Usuario titular, boolean compartilhada) {
        ContaFinanceira conta = new ContaFinanceira();
        conta.setNome(nome);
        conta.setInstituicao(instituicao);
        conta.setTipo(tipo);
        conta.setSaldoAtual(saldo);
        conta.setLimiteCartao(limite);
        conta.setTitular(titular);
        conta.setCompartilhada(compartilhada);
        return conta;
    }

    private Transacao criarTransacao(
            String descricao, BigDecimal valor, String banco, String categoria,
            TipoTransacao tipo, StatusTransacao status, TipoClassificacao classificacao,
            LocalDateTime dataTransacao, Integer parcelaAtual, Integer totalParcelas,
            LocalDate dataVencimento, ContaFinanceira conta, Usuario titular, boolean compartilhada) {
        Transacao transacao = new Transacao();
        transacao.setDescricao(descricao);
        transacao.setValor(valor);
        transacao.setBancoOrigem(banco);
        transacao.setCategoria(categoria);
        transacao.setTipo(tipo);
        transacao.setStatus(status);
        transacao.setClassificacao(classificacao);
        transacao.setDataTransacao(dataTransacao);
        transacao.setParcelaAtual(parcelaAtual);
        transacao.setTotalParcelas(totalParcelas);
        transacao.setDataVencimento(dataVencimento);
        transacao.setConta(conta);
        transacao.setTitular(titular);
        transacao.setCompartilhada(compartilhada);
        return transacao;
    }
}