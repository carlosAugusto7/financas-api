package com.financas.sistema.controller;

import com.financas.sistema.domain.enums.EscopoDados;
import com.financas.sistema.domain.model.ContaFinanceira;
import com.financas.sistema.dto.ContaFinanceiraRequestDTO;
import com.financas.sistema.service.ContaFinanceiraService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/contas")
public class ContaFinanceiraController {

    private final ContaFinanceiraService contaFinanceiraService;

    public ContaFinanceiraController(ContaFinanceiraService contaFinanceiraService) {
        this.contaFinanceiraService = contaFinanceiraService;
    }

    @GetMapping
    public ResponseEntity<List<ContaFinanceira>> listar(
            Authentication authentication,
            @RequestParam(defaultValue = "CONSOLIDADO") EscopoDados escopo) {
        return ResponseEntity.ok(contaFinanceiraService.listar(authentication.getName(), escopo));
    }

    @PostMapping
    public ResponseEntity<ContaFinanceira> criar(
            @RequestBody ContaFinanceiraRequestDTO dados,
            Authentication authentication) {
        return ResponseEntity.ok(contaFinanceiraService.criar(authentication.getName(), dados));
    }
}
