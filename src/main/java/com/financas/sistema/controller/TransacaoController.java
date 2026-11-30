package com.financas.sistema.controller;

import com.financas.sistema.domain.enums.EscopoDados;
import com.financas.sistema.domain.model.Transacao;
import com.financas.sistema.dto.RespostaIaDTO;
import com.financas.sistema.dto.TransacaoRequestDTO;
import com.financas.sistema.service.TransacaoService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transacoes")
public class TransacaoController {

    private final TransacaoService transacaoService;

    public TransacaoController(TransacaoService transacaoService) {
        this.transacaoService = transacaoService;
    }

    @PostMapping
    public ResponseEntity<Transacao> criarTransacao(
            @RequestBody TransacaoRequestDTO dto, Authentication authentication) {
        Transacao novaTransacao = transacaoService.registrarNovaTransacao(dto, authentication.getName());
        return ResponseEntity.ok(novaTransacao);
    }

    @GetMapping
    public ResponseEntity<List<Transacao>> listarTodas(
            Authentication authentication,
            @RequestParam(defaultValue = "CONSOLIDADO") EscopoDados escopo) {
        return ResponseEntity.ok(transacaoService.listarTodas(authentication.getName(), escopo));
    }

    @GetMapping("/pendentes")
    public ResponseEntity<List<Transacao>> listarPendentes(
            Authentication authentication,
            @RequestParam(defaultValue = "CONSOLIDADO") EscopoDados escopo) {
        return ResponseEntity.ok(transacaoService.listarPendentes(authentication.getName(), escopo));
    }

    @PostMapping("/{id}/responder")
    public ResponseEntity<Transacao> responderPergunta(
            @PathVariable Long id,
            @RequestBody RespostaIaDTO dto,
            Authentication authentication) {
        Transacao transacaoAtualizada = transacaoService.responderPerguntaIa(
                id,
                authentication.getName(),
                dto.resposta()
        );
        return ResponseEntity.ok(transacaoAtualizada);
    }
}