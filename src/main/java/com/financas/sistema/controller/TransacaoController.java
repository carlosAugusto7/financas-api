package com.financas.sistema.controller;

import com.financas.sistema.domain.model.Transacao;
import com.financas.sistema.domain.model.Usuario;
import com.financas.sistema.dto.RespostaIaDTO;
import com.financas.sistema.dto.TransacaoRequestDTO;
import com.financas.sistema.repository.UsuarioRepository;
import com.financas.sistema.service.TransacaoService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transacoes")
public class TransacaoController {

    private final TransacaoService transacaoService;
    private final UsuarioRepository usuarioRepository;

    // 1. Injeção do UsuarioRepository no construtor
    public TransacaoController(TransacaoService transacaoService, UsuarioRepository usuarioRepository) {
        this.transacaoService = transacaoService;
        this.usuarioRepository = usuarioRepository;
    }

    @PostMapping
    public ResponseEntity<Transacao> criarTransacao(@RequestBody TransacaoRequestDTO dto) {
        Transacao novaTransacao = transacaoService.registrarNovaTransacao(
                dto.descricao(),
                dto.valor(),
                dto.bancoOrigem()
        );
        return ResponseEntity.ok(novaTransacao);
    }

    @GetMapping
    public ResponseEntity<List<Transacao>> listarTodas() {
        return ResponseEntity.ok(transacaoService.listarTodas());
    }

    @GetMapping("/pendentes")
    public ResponseEntity<List<Transacao>> listarPendentes() {
        return ResponseEntity.ok(transacaoService.listarPendentes());
    }

    // 2. Busca o usuário autenticado pela sessão (Authentication) e usa o ID real dele
    @PostMapping("/{id}/responder")
    public ResponseEntity<Transacao> responderPergunta(
            @PathVariable Long id,
            @RequestBody RespostaIaDTO dto,
            Authentication authentication) {
        Usuario usuarioLogado = usuarioRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Usuário logado não encontrado"));

        Transacao transacaoAtualizada = transacaoService.responderPerguntaIa(
                id,
                usuarioLogado.getId(),
                dto.resposta()
        );
        return ResponseEntity.ok(transacaoAtualizada);
    }
}