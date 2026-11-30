package com.financas.sistema.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.financas.sistema.domain.enums.StatusTransacao;
import com.financas.sistema.domain.enums.TipoClassificacao;
import com.financas.sistema.domain.enums.TipoTransacao;
import com.financas.sistema.domain.model.Transacao;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class GeminiServiceTest {

    @Test
    void contabilizaSomenteDespesasPagasDoMesNoContextoLocal() {
        GeminiService service = new GeminiService(RestClient.builder(), new ObjectMapper());
        List<Transacao> transacoes = List.of(
                criarTransacao(TipoTransacao.DESPESA, StatusTransacao.PAGO, "100.00", LocalDateTime.now()),
                criarTransacao(TipoTransacao.RECEITA, StatusTransacao.PAGO, "2000.00", LocalDateTime.now()),
                criarTransacao(TipoTransacao.DESPESA, StatusTransacao.PENDENTE, "250.00", LocalDateTime.now()),
                criarTransacao(
                        TipoTransacao.DESPESA, StatusTransacao.PAGO, "500.00",
                        LocalDateTime.now().minusMonths(1)));

        String resposta = service.conversarSobreFinancas("resumo do orçamento", transacoes, null);

        assertTrue(resposta.contains("Total Gasto: **R$ 100.00**"));
    }

    private Transacao criarTransacao(
            TipoTransacao tipo, StatusTransacao status, String valor, LocalDateTime data) {
        Transacao transacao = new Transacao();
        transacao.setTipo(tipo);
        transacao.setStatus(status);
        transacao.setValor(new BigDecimal(valor));
        transacao.setDescricao("Exemplo");
        transacao.setDataTransacao(data);
        transacao.setClassificacao(TipoClassificacao.NECESSARIO);
        return transacao;
    }
}
