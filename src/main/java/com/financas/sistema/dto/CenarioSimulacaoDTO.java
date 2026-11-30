package com.financas.sistema.dto;

import java.math.BigDecimal;

public record CenarioSimulacaoDTO(
        String nome,
        BigDecimal valorEntrada,
        BigDecimal valorFinanciado,
        BigDecimal valorParcela,
        BigDecimal totalPago,
        BigDecimal jurosTotais,
        BigDecimal percentualComprometimentoRenda,
        BigDecimal economiaJurosVsAtual,
        Integer mesesParaCompra
) {
}
