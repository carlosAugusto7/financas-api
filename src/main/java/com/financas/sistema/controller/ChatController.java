package com.financas.sistema.controller;

import com.financas.sistema.domain.model.Transacao;
import com.financas.sistema.domain.model.PerfilFinanceiro;
import com.financas.sistema.domain.model.Usuario;
import com.financas.sistema.repository.PerfilFinanceiroRepository;
import com.financas.sistema.repository.TransacaoRepository;
import com.financas.sistema.repository.UsuarioRepository;
import com.financas.sistema.service.GeminiService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final GeminiService geminiService;
    private final TransacaoRepository transacaoRepository;
    private final PerfilFinanceiroRepository perfilFinanceiroRepository;
    private final UsuarioRepository usuarioRepository;

    public ChatController(
            GeminiService geminiService,
            TransacaoRepository transacaoRepository,
            PerfilFinanceiroRepository perfilFinanceiroRepository,
            UsuarioRepository usuarioRepository) {
        this.geminiService = geminiService;
        this.transacaoRepository = transacaoRepository;
        this.perfilFinanceiroRepository = perfilFinanceiroRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @PostMapping
    public ResponseEntity<?> conversar(
            @RequestBody Map<String, String> payload, Authentication authentication) {
        Usuario usuario = usuarioRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Usuário autenticado não encontrado"));
        String mensagem = payload.getOrDefault("mensagem", "Como está meu mês?");
        List<Transacao> transacoes = transacaoRepository.findVisibleToTitular(usuario.getId());
        List<PerfilFinanceiro> perfis = perfilFinanceiroRepository.findVisibleToTitular(usuario.getId());
        PerfilFinanceiro perfil = perfis.isEmpty() ? null : perfis.get(0);
        String resposta = geminiService.conversarSobreFinancas(mensagem, transacoes, perfil);
        return ResponseEntity.ok(Map.of("resposta", resposta));
    }
}