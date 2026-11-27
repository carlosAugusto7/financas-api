package com.financas.sistema.service.ai;

import com.financas.sistema.domain.model.Transacao;
import java.math.BigDecimal;
import java.util.List;

public interface AiProvider {
    String detectarCategoria(String descricao);
    String gerarPerguntaCompra(String descricao, BigDecimal valor);
    String conversarSobreFinancas(String mensagemUsuario, List<Transacao> transacoes);
}