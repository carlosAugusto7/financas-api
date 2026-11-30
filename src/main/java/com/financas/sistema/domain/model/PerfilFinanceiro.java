package com.financas.sistema.domain.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "TB_PERFIL_FINANCEIRO")
public class PerfilFinanceiro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private BigDecimal rendaMensalLiquida;
    private BigDecimal gastosFixosPrevistos;
    private BigDecimal metaEconomiaMensal;
    private String nomeMetaPrincipal;
    private BigDecimal valorAlvoMeta;
    private BigDecimal valorAtualGuardado;

    @ManyToOne(optional = false)
    @JoinColumn(name = "usuario_titular_id", nullable = false)
    private Usuario titular;

    @Column(nullable = false)
    private boolean compartilhada;

    public PerfilFinanceiro() {}

    public PerfilFinanceiro(Long id, BigDecimal rendaMensalLiquida, BigDecimal gastosFixosPrevistos,
                            BigDecimal metaEconomiaMensal, String nomeMetaPrincipal,
                            BigDecimal valorAlvoMeta, BigDecimal valorAtualGuardado) {
        this.id = id;
        this.rendaMensalLiquida = rendaMensalLiquida;
        this.gastosFixosPrevistos = gastosFixosPrevistos;
        this.metaEconomiaMensal = metaEconomiaMensal;
        this.nomeMetaPrincipal = nomeMetaPrincipal;
        this.valorAlvoMeta = valorAlvoMeta;
        this.valorAtualGuardado = valorAtualGuardado;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public BigDecimal getRendaMensalLiquida() { return rendaMensalLiquida; }
    public void setRendaMensalLiquida(BigDecimal rendaMensalLiquida) { this.rendaMensalLiquida = rendaMensalLiquida; }

    public BigDecimal getGastosFixosPrevistos() { return gastosFixosPrevistos; }
    public void setGastosFixosPrevistos(BigDecimal gastosFixosPrevistos) { this.gastosFixosPrevistos = gastosFixosPrevistos; }

    public BigDecimal getMetaEconomiaMensal() { return metaEconomiaMensal; }
    public void setMetaEconomiaMensal(BigDecimal metaEconomiaMensal) { this.metaEconomiaMensal = metaEconomiaMensal; }

    public String getNomeMetaPrincipal() { return nomeMetaPrincipal; }
    public void setNomeMetaPrincipal(String nomeMetaPrincipal) { this.nomeMetaPrincipal = nomeMetaPrincipal; }

    public BigDecimal getValorAlvoMeta() { return valorAlvoMeta; }
    public void setValorAlvoMeta(BigDecimal valorAlvoMeta) { this.valorAlvoMeta = valorAlvoMeta; }

    public BigDecimal getValorAtualGuardado() { return valorAtualGuardado; }
    public void setValorAtualGuardado(BigDecimal valorAtualGuardado) { this.valorAtualGuardado = valorAtualGuardado; }

    public Usuario getTitular() { return titular; }
    public void setTitular(Usuario titular) { this.titular = titular; }

    public boolean isCompartilhada() { return compartilhada; }
    public void setCompartilhada(boolean compartilhada) { this.compartilhada = compartilhada; }
}