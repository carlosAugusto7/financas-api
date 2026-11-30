package com.financas.sistema.domain.model;

import com.financas.sistema.domain.enums.TipoClassificacao;
import com.financas.sistema.domain.enums.StatusTransacao;
import com.financas.sistema.domain.enums.TipoTransacao;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "tb_transacoes")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
public class Transacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String descricao;

    @Column(nullable = false)
    private BigDecimal valor;

    @Column(nullable = false)
    private LocalDateTime dataTransacao;

    private String categoria;

    private String bancoOrigem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoClassificacao classificacao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20) default 'DESPESA'")
    private TipoTransacao tipo = TipoTransacao.DESPESA;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "varchar(20) default 'PAGO'")
    private StatusTransacao status = StatusTransacao.PAGO;

    @ManyToOne
    @JoinColumn(name = "conta_financeira_id")
    private ContaFinanceira conta;

    private Integer parcelaAtual;

    private Integer totalParcelas;

    private LocalDate dataVencimento;

    @Column(length = 500)
    private String perguntaIa;

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_titular_id", nullable = false)
    @JsonIgnore
    private Usuario titular;

    @Column(nullable = false)
    private boolean compartilhada;

    @ManyToOne
    @JoinColumn(name = "usuario_resposta_id")
    private Usuario respondidoPor;

    @PrePersist
    private void aplicarValoresPadrao() {
        if (tipo == null) {
            tipo = TipoTransacao.DESPESA;
        }
        if (status == null) {
            status = StatusTransacao.PAGO;
        }
    }
}