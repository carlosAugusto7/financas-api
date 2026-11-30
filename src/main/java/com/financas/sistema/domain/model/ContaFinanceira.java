package com.financas.sistema.domain.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.financas.sistema.domain.enums.TipoConta;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "tb_contas_financeiras")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ContaFinanceira {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    private String instituicao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoConta tipo;

    @Column(nullable = false)
    private BigDecimal saldoAtual = BigDecimal.ZERO;

    private BigDecimal limiteCartao;

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_titular_id", nullable = false)
    @JsonIgnore
    private Usuario titular;

    @Column(nullable = false)
    private boolean compartilhada;
}
