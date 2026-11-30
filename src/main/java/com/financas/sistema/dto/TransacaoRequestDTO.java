package com.financas.sistema.dto;

import com.financas.sistema.domain.enums.StatusTransacao;
import com.financas.sistema.domain.enums.TipoTransacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record TransacaoRequestDTO(
        String descricao,
        BigDecimal valor,
        String bancoOrigem,
        TipoTransacao tipo,
        StatusTransacao status,
        Long contaId,
        Integer parcelaAtual,
        Integer totalParcelas,
        LocalDate dataVencimento,
        LocalDateTime dataTransacao,
        boolean compartilhada
) {
}