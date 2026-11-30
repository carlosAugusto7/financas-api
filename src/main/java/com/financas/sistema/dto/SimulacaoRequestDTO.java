package com.financas.sistema.dto;

import java.math.BigDecimal;

public record SimulacaoRequestDTO(
        String descricao,
        BigDecimal valorTotal,
        BigDecimal valorEntrada,
        Integer numeroParcelas,
        BigDecimal taxaJurosMensal
) {
}
