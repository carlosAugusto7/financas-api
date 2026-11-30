package com.financas.sistema.controller;

import com.financas.sistema.dto.SimulacaoRequestDTO;
import com.financas.sistema.dto.SimulacaoResponseDTO;
import com.financas.sistema.service.SimuladorFinanceiroService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/simulador")
public class SimuladorFinanceiroController {

    private final SimuladorFinanceiroService simuladorFinanceiroService;

    public SimuladorFinanceiroController(SimuladorFinanceiroService simuladorFinanceiroService) {
        this.simuladorFinanceiroService = simuladorFinanceiroService;
    }

    @PostMapping
    public ResponseEntity<SimulacaoResponseDTO> simular(
            @RequestBody SimulacaoRequestDTO dados,
            Authentication authentication) {
        return ResponseEntity.ok(
                simuladorFinanceiroService.simular(dados, authentication.getName()));
    }
}
