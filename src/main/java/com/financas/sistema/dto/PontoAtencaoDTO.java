package com.financas.sistema.dto;

import com.financas.sistema.domain.enums.StatusTransacao;
import com.financas.sistema.domain.enums.TipoClassificacao;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PontoAtencaoDTO(
        Long transacaoId,
        String tipo,
        String descricao,
        BigDecimal valor,
        String perguntaIa,
        LocalDate dataVencimento,
        TipoClassificacao classificacao,
        StatusTransacao status
) {
}
