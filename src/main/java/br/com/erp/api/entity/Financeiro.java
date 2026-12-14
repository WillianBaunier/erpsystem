package br.com.erp.api.entity;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Tabela unica de lancamentos financeiros, cobrindo tanto Contas a Receber
 * (originadas de um Pedido finalizado) quanto Contas a Pagar (fornecedores).
 * O fluxo de Caixa (entradas/saidas/saldo) e obtido por agregacao sobre esta
 * mesma tabela filtrando por tipo + status=PAGO (ver RelatorioRepository),
 * sem necessidade de uma tabela adicional de "movimentos de caixa".
 */
@Entity
@Table(name = "financeiro")
public class Financeiro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoFinanceiro tipo;

    /** Preenchido apenas para lancamentos do tipo A_RECEBER. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    /** Preenchido apenas para lancamentos do tipo A_RECEBER, originados de um pedido. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_numero")
    private Pedido pedido;

    /** Preenchido apenas para lancamentos do tipo A_PAGAR. */
    @Column(length = 150)
    private String fornecedor;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(nullable = false)
    private LocalDate vencimento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusFinanceiro status = StatusFinanceiro.PENDENTE;

    @Column(name = "data_lancamento", nullable = false, updatable = false)
    private LocalDateTime dataLancamento;

    @Column(name = "data_pagamento")
    private LocalDateTime dataPagamento;

    @Version
    @Column(name = "versao")
    private Long versao;

    @PrePersist
    void aoPersistir() {
        if (dataLancamento == null) {
            dataLancamento = LocalDateTime.now();
        }
    }

    /**
     * Status exibido ao usuario: lancamento em aberto com vencimento passado conta como ATRASADO.
     * E calculado na consulta; no banco continua PENDENTE (e pode ser pago normalmente).
     */
    public StatusFinanceiro statusEm(LocalDate data) {
        if (status == StatusFinanceiro.PENDENTE && vencimento != null && vencimento.isBefore(data)) {
            return StatusFinanceiro.ATRASADO;
        }
        return status;
    }

    public enum TipoFinanceiro {
        A_RECEBER, A_PAGAR
    }

    public enum StatusFinanceiro {
        PENDENTE, PAGO, ATRASADO, CANCELADO
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public TipoFinanceiro getTipo() {
        return tipo;
    }

    public void setTipo(TipoFinanceiro tipo) {
        this.tipo = tipo;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public Pedido getPedido() {
        return pedido;
    }

    public void setPedido(Pedido pedido) {
        this.pedido = pedido;
    }

    public String getFornecedor() {
        return fornecedor;
    }

    public void setFornecedor(String fornecedor) {
        this.fornecedor = fornecedor;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public void setValor(BigDecimal valor) {
        this.valor = valor;
    }

    public LocalDate getVencimento() {
        return vencimento;
    }

    public void setVencimento(LocalDate vencimento) {
        this.vencimento = vencimento;
    }

    public StatusFinanceiro getStatus() {
        return status;
    }

    public void setStatus(StatusFinanceiro status) {
        this.status = status;
    }

    public LocalDateTime getDataLancamento() {
        return dataLancamento;
    }

    public LocalDateTime getDataPagamento() {
        return dataPagamento;
    }

    public void setDataPagamento(LocalDateTime dataPagamento) {
        this.dataPagamento = dataPagamento;
    }
}
