package com.financas.sistema.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record DashboardResumoDTO(
        BigDecimal saldoTotalContas,
        BigDecimal totalEntradasMes,
        BigDecimal totalSaidasMes,
        BigDecimal balancoMes,
        Map<String, BigDecimal> gastosPorCategoria,
        Map<String, BigDecimal> gastosPorComportamento,
        List<PontoAtencaoDTO> pontosDeAtencao,
        List<SaldoPorContaDTO> saldosPorConta
) {
}
