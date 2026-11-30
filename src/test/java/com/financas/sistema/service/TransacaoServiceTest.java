package com.financas.sistema.service;

import com.financas.sistema.domain.enums.StatusTransacao;
import com.financas.sistema.domain.enums.TipoConta;
import com.financas.sistema.domain.enums.TipoTransacao;
import com.financas.sistema.domain.model.ContaFinanceira;
import com.financas.sistema.domain.model.Transacao;
import com.financas.sistema.domain.model.Usuario;
import com.financas.sistema.dto.TransacaoRequestDTO;
import com.financas.sistema.repository.ContaFinanceiraRepository;
import com.financas.sistema.repository.TransacaoRepository;
import com.financas.sistema.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TransacaoServiceTest {

    private TransacaoRepository transacaoRepository;
    private ContaFinanceiraRepository contaRepository;
    private TransacaoService service;
    private ContaFinanceira conta;

    @BeforeEach
    void setUp() {
        transacaoRepository = mock(TransacaoRepository.class);
        contaRepository = mock(ContaFinanceiraRepository.class);
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        GeminiService geminiService = mock(GeminiService.class);

        Usuario titular = new Usuario();
        titular.setId(9L);
        titular.setEmail("carlos@email.com");
        when(usuarioRepository.findByEmail("carlos@email.com")).thenReturn(Optional.of(titular));

        conta = new ContaFinanceira();
        conta.setId(10L);
        conta.setNome("Conta corrente");
        conta.setTipo(TipoConta.CONTA_CORRENTE);
        conta.setSaldoAtual(new BigDecimal("100.00"));
        conta.setTitular(titular);
        when(contaRepository.findVisibleById(10L, 9L)).thenReturn(Optional.of(conta));
        when(transacaoRepository.save(any(Transacao.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(geminiService.detectarCategoria(anyString())).thenReturn("Outros");
        when(geminiService.gerarPerguntaCompra(anyString(), any()))
                .thenReturn("Foi necessária?");

        service = new TransacaoService(
                transacaoRepository, contaRepository, usuarioRepository, geminiService);
    }

    @Test
    void receitaPagaAumentaSaldoDaContaAssociada() {
        service.registrarNovaTransacao(
                new TransacaoRequestDTO(
                        "Pagamento", new BigDecimal("50.00"), null,
                        TipoTransacao.RECEITA, StatusTransacao.PAGO, 10L,
                        null, null, null, null, false),
                "carlos@email.com");

        assertEquals(new BigDecimal("150.00"), conta.getSaldoAtual());
        verify(contaRepository).save(conta);
    }

    @Test
    void despesaPendenteNaoAlteraSaldoDaConta() {
        service.registrarNovaTransacao(
                new TransacaoRequestDTO(
                        "Compra", new BigDecimal("50.00"), null,
                        TipoTransacao.DESPESA, StatusTransacao.PENDENTE, 10L,
                        null, null, null, null, false),
                "carlos@email.com");

        assertEquals(new BigDecimal("100.00"), conta.getSaldoAtual());
        verify(contaRepository, never()).save(any(ContaFinanceira.class));
    }
}
