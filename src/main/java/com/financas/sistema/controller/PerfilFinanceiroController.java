package com.financas.sistema.controller;

import com.financas.sistema.domain.model.PerfilFinanceiro;
import com.financas.sistema.repository.PerfilFinanceiroRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/perfil-financeiro")
public class PerfilFinanceiroController {

    private final PerfilFinanceiroRepository repository;

    public PerfilFinanceiroController(PerfilFinanceiroRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public ResponseEntity<PerfilFinanceiro> obterPerfil() {
        PerfilFinanceiro perfil = repository.findAll().stream().findFirst()
                .orElseGet(() -> repository.save(new PerfilFinanceiro(
                        null,
                        new BigDecimal("5500.00"),
                        new BigDecimal("2200.00"),
                        new BigDecimal("1000.00"),
                        "Reserva de Emergência",
                        new BigDecimal("15000.00"),
                        new BigDecimal("4200.00")
                )));
        return ResponseEntity.ok(perfil);
    }

    @PutMapping
    public ResponseEntity<PerfilFinanceiro> atualizarPerfil(@RequestBody PerfilFinanceiro dados) {
        PerfilFinanceiro atual = repository.findAll().stream().findFirst()
                .orElse(new PerfilFinanceiro());

        atual.setRendaMensalLiquida(dados.getRendaMensalLiquida());
        atual.setGastosFixosPrevistos(dados.getGastosFixosPrevistos());
        atual.setMetaEconomiaMensal(dados.getMetaEconomiaMensal());
        atual.setNomeMetaPrincipal(dados.getNomeMetaPrincipal());
        atual.setValorAlvoMeta(dados.getValorAlvoMeta());
        atual.setValorAtualGuardado(dados.getValorAtualGuardado());

        return ResponseEntity.ok(repository.save(atual));
    }
}
