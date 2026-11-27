package com.financas.sistema.repository;

import com.financas.sistema.domain.model.PerfilFinanceiro;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PerfilFinanceiroRepository extends JpaRepository<PerfilFinanceiro, Long> {
}