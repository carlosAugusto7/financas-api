package com.financas.sistema.service;

import com.financas.sistema.domain.enums.TipoClassificacao;
import com.financas.sistema.domain.model.Transacao;
import com.financas.sistema.domain.model.Usuario;
import com.financas.sistema.repository.TransacaoRepository;
import com.financas.sistema.repository.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class TransacaoService {

    private final TransacaoRepository transacaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final GeminiService geminiService;

    public TransacaoService(TransacaoRepository transacaoRepository,
                            UsuarioRepository usuarioRepository,
                            GeminiService geminiService) {
        this.transacaoRepository = transacaoRepository;
        this.usuarioRepository = usuarioRepository;
        this.geminiService = geminiService;
    }

    public Transacao registrarNovaTransacao(
            String descricao, BigDecimal valor, String bancoOrigem, String emailTitular) {
        Usuario titular = usuarioRepository.findByEmail(emailTitular)
                .orElseThrow(() -> new RuntimeException("Usuário autenticado não encontrado"));

        Transacao transacao = new Transacao();
        transacao.setDescricao(descricao);
        transacao.setValor(valor);
        transacao.setBancoOrigem(bancoOrigem);
        transacao.setDataTransacao(LocalDateTime.now());
        transacao.setCategoria(geminiService.detectarCategoria(descricao));
        transacao.setClassificacao(TipoClassificacao.PENDENTE);
        transacao.setPerguntaIa(geminiService.gerarPerguntaCompra(descricao, valor));
        transacao.setTitular(titular);

        return transacaoRepository.save(transacao);
    }

    public Transacao responderPerguntaIa(
            Long transacaoId, String emailUsuario, TipoClassificacao resposta) {
        Usuario usuario = usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new RuntimeException("Usuário não encontrado"));

        Transacao transacao = transacaoRepository.findVisibleById(transacaoId, usuario.getId())
                .orElseThrow(() -> new RuntimeException("Transação não encontrada"));

        transacao.setClassificacao(resposta);
        transacao.setRespondidoPor(usuario);

        return transacaoRepository.save(transacao);
    }

    public List<Transacao> listarTodas(String emailUsuario) {
        Usuario usuario = buscarUsuario(emailUsuario);
        return transacaoRepository.findVisibleToTitular(usuario.getId());
    }

    public List<Transacao> listarPendentes(String emailUsuario) {
        Usuario usuario = buscarUsuario(emailUsuario);
        return transacaoRepository.findVisibleByClassificacao(
                usuario.getId(), TipoClassificacao.PENDENTE);
    }

    private Usuario buscarUsuario(String emailUsuario) {
        return usuarioRepository.findByEmail(emailUsuario)
                .orElseThrow(() -> new RuntimeException("Usuário autenticado não encontrado"));
    }
}