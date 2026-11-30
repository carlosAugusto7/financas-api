package com.financas.sistema.repository;

import com.financas.sistema.domain.model.Transacao;
import com.financas.sistema.domain.enums.TipoClassificacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TransacaoRepository extends JpaRepository<Transacao, Long> {
    @Query("""
            select t from Transacao t
            where t.titular.id = :titularId or t.compartilhada = true
            """)
    List<Transacao> findVisibleToTitular(@Param("titularId") Long titularId);

    @Query("""
            select t from Transacao t
            where (t.titular.id = :titularId or t.compartilhada = true)
              and t.classificacao = :classificacao
            """)
    List<Transacao> findVisibleByClassificacao(
            @Param("titularId") Long titularId,
            @Param("classificacao") TipoClassificacao classificacao);

    @Query("""
            select t from Transacao t
            where t.id = :id
              and (t.titular.id = :titularId or t.compartilhada = true)
            """)
    Optional<Transacao> findVisibleById(
            @Param("id") Long id,
            @Param("titularId") Long titularId);
}