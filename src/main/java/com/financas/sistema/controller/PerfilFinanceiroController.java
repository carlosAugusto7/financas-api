package com.financas.sistema.controller;

import com.financas.sistema.domain.model.PerfilFinanceiro;
import com.financas.sistema.domain.model.Usuario;
import com.financas.sistema.repository.PerfilFinanceiroRepository;
import com.financas.sistema.repository.UsuarioRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/perfil-financeiro")
public class PerfilFinanceiroController {

    private final PerfilFinanceiroRepository repository;
    private final UsuarioRepository usuarioRepository;

    public PerfilFinanceiroController(
            PerfilFinanceiroRepository repository, UsuarioRepository usuarioRepository) {
        this.repository = repository;
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping
    public ResponseEntity<PerfilFinanceiro> obterPerfil(Authentication authentication) {
        Usuario titular = buscarUsuario(authentication.getName());
        PerfilFinanceiro perfil = repository.findVisibleToTitular(titular.getId()).stream()
                .findFirst()
                .orElseGet(() -> {
                    PerfilFinanceiro novoPerfil = new PerfilFinanceiro(
                            null,
                            new BigDecimal("5500.00"),
                            new BigDecimal("2200.00"),
                            new BigDecimal("1000.00"),
                            "Reserva de Emergência",
                            new BigDecimal("15000.00"),
                            new BigDecimal("4200.00")
                    );
                    novoPerfil.setTitular(titular);
                    return repository.save(novoPerfil);
                });
        return ResponseEntity.ok(perfil);
    }

    @PutMapping
    public ResponseEntity<PerfilFinanceiro> atualizarPerfil(
            @RequestBody PerfilFinanceiro dados, Authentication authentication) {
        Usuario titular = buscarUsuario(authentication.getName());
        PerfilFinanceiro atual = repository.findVisibleToTitular(titular.getId()).stream()
                .findFirst()
                .orElseGet(() -> {
                    PerfilFinanceiro novoPerfil = new PerfilFinanceiro();
                    novoPerfil.setTitular(titular);
                    return novoPerfil;
                });

        atual.setRendaMensalLiquida(dados.getRendaMensalLiquida());
        atual.setGastosFixosPrevistos(dados.getGastosFixosPrevistos());
        atual.setMetaEconomiaMensal(dados.getMetaEconomiaMensal());
        atual.setNomeMetaPrincipal(dados.getNomeMetaPrincipal());
        atual.setValorAlvoMeta(dados.getValorAlvoMeta());
        atual.setValorAtualGuardado(dados.getValorAtualGuardado());

        return ResponseEntity.ok(repository.save(atual));
    }

    private Usuario buscarUsuario(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Usuário autenticado não encontrado"));
    }
}
