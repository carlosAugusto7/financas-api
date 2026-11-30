package com.financas.sistema.repository;

import com.financas.sistema.domain.model.ContaFinanceira;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ContaFinanceiraRepository extends JpaRepository<ContaFinanceira, Long> {

    @Query("""
            select c from ContaFinanceira c
            where c.titular.id = :titularId or c.compartilhada = true
            order by c.id
            """)
    List<ContaFinanceira> findVisibleToTitular(@Param("titularId") Long titularId);

    @Query("""
            select c from ContaFinanceira c
            where c.id = :id
              and (c.titular.id = :titularId or c.compartilhada = true)
            """)
    Optional<ContaFinanceira> findVisibleById(
            @Param("id") Long id,
            @Param("titularId") Long titularId);
}
