package com.financas.sistema.repository;

import com.financas.sistema.domain.model.PerfilFinanceiro;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PerfilFinanceiroRepository extends JpaRepository<PerfilFinanceiro, Long> {
    @Query("""
            select p from PerfilFinanceiro p
            where p.titular.id = :titularId or p.compartilhada = true
            order by case when p.titular.id = :titularId then 0 else 1 end, p.id
            """)
    List<PerfilFinanceiro> findVisibleToTitular(@Param("titularId") Long titularId);
}