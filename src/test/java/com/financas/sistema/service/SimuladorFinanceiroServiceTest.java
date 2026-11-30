package com.financas.sistema.service;

import com.financas.sistema.domain.model.PerfilFinanceiro;
import com.financas.sistema.domain.model.Usuario;
import com.financas.sistema.dto.SimulacaoRequestDTO;
import com.financas.sistema.dto.SimulacaoResponseDTO;
import com.financas.sistema.repository.PerfilFinanceiroRepository;
import com.financas.sistema.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SimuladorFinanceiroServiceTest {

    private UsuarioRepository usuarioRepository;
    private PerfilFinanceiroRepository perfilFinanceiroRepository;
    private GeminiService geminiService;
    private SimuladorFinanceiroService service;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        perfilFinanceiroRepository = mock(PerfilFinanceiroRepository.class);
        geminiService = mock(GeminiService.class);
        service = new SimuladorFinanceiroService(
                usuarioRepository, perfilFinanceiroRepository, geminiService);

        Usuario usuario = new Usuario();
        usuario.setId(7L);
        usuario.setEmail("carlos@email.com");
        when(usuarioRepository.findByEmail("carlos@email.com")).thenReturn(Optional.of(usuario));

        PerfilFinanceiro perfil = new PerfilFinanceiro();
        perfil.setRendaMensalLiquida(new BigDecimal("5000.00"));
        perfil.setGastosFixosPrevistos(new BigDecimal("2000.00"));
        perfil.setMetaEconomiaMensal(new BigDecimal("1000.00"));
        when(perfilFinanceiroRepository.findVisibleToTitular(7L)).thenReturn(List.of(perfil));
        when(geminiService.gerarParecerSimulacao(anyString(), eq(false)))
                .thenReturn("Parecer de teste");
        when(geminiService.gerarParecerSimulacao(anyString(), eq(true)))
                .thenReturn("Parecer de teste");
    }

    @Test
    void calculaCenariosSemJurosComValoresDeterministicos() {
        SimulacaoResponseDTO resultado = service.simular(
                new SimulacaoRequestDTO(
                        "Notebook",
                        new BigDecimal("1000.00"),
                        BigDecimal.ZERO,
                        5,
                        BigDecimal.ZERO),
                "carlos@email.com");

        assertEquals(new BigDecimal("200.00"), resultado.cenarioAtual().valorParcela());
        assertEquals(new BigDecimal("1000.00"), resultado.cenarioAtual().totalPago());
        assertEquals(new BigDecimal("0.00"), resultado.cenarioAtual().jurosTotais());
        assertEquals(new BigDecimal("200.00"), resultado.cenarioEntrada20().valorEntrada());
        assertEquals(5, resultado.cenarioCompraAdiada().mesesParaCompra());
        assertEquals("Parecer de teste", resultado.parecerIa());
    }

    @Test
    void incluiJurosPriceNoTotalPago() {
        SimulacaoResponseDTO resultado = service.simular(
                new SimulacaoRequestDTO(
                        "Eletrodoméstico",
                        new BigDecimal("1200.00"),
                        BigDecimal.ZERO,
                        12,
                        new BigDecimal("2.00")),
                "carlos@email.com");

        assertEquals(new BigDecimal("0.00"), resultado.cenarioAtual().valorEntrada());
        assertEquals(
                resultado.cenarioAtual().totalPago().subtract(new BigDecimal("1200.00")),
                resultado.cenarioAtual().jurosTotais());
        assertTrue(resultado.cenarioAtual().jurosTotais().signum() > 0);
    }
}
