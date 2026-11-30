package com.financas.sistema.dto;

import com.financas.sistema.domain.enums.TipoConta;

import java.math.BigDecimal;

public record SaldoPorContaDTO(
        Long id,
        String nome,
        String instituicao,
        TipoConta tipo,
        BigDecimal saldoAtual,
        BigDecimal limiteCartao,
        boolean compartilhada
) {
}
