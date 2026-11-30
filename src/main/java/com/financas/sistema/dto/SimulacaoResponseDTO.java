package com.financas.sistema.dto;

import java.math.BigDecimal;

public record SimulacaoResponseDTO(
        String descricao,
        BigDecimal valorTotal,
        CenarioSimulacaoDTO cenarioAtual,
        CenarioSimulacaoDTO cenarioEntrada20,
        CenarioSimulacaoDTO cenarioCompraAdiada,
        String parecerIa
) {
}
