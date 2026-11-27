package com.financas.sistema.controller;

import com.financas.sistema.domain.model.Transacao;
import com.financas.sistema.repository.TransacaoRepository;
import com.financas.sistema.service.GeminiService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final GeminiService geminiService;
    private final TransacaoRepository transacaoRepository;

    public ChatController(GeminiService geminiService, TransacaoRepository transacaoRepository) {
        this.geminiService = geminiService;
        this.transacaoRepository = transacaoRepository;
    }

    @PostMapping
    public ResponseEntity<?> conversar(@RequestBody Map<String, String> payload) {
        String mensagem = payload.getOrDefault("mensagem", "Como está meu mês?");
        List<Transacao> transacoes = transacaoRepository.findAll();
        String resposta = geminiService.conversarSobreFinancas(mensagem, transacoes);
        return ResponseEntity.ok(Map.of("resposta", resposta));
    }
}