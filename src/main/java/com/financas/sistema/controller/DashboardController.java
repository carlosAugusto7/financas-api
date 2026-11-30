package com.financas.sistema.controller;

import com.financas.sistema.domain.enums.EscopoDados;
import com.financas.sistema.dto.DashboardResumoDTO;
import com.financas.sistema.service.TransacaoService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final TransacaoService transacaoService;

    public DashboardController(TransacaoService transacaoService) {
        this.transacaoService = transacaoService;
    }

    @GetMapping("/resumo")
    public ResponseEntity<DashboardResumoDTO> obterResumo(
            Authentication authentication,
            @RequestParam(defaultValue = "CONSOLIDADO") EscopoDados escopo) {
        return ResponseEntity.ok(
                transacaoService.obterResumo(authentication.getName(), escopo));
    }
}
