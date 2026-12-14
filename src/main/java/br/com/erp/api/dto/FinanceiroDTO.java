package br.com.erp.api.dto;

import javax.validation.constraints.Digits;
import javax.validation.constraints.Size;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class FinanceiroDTO {

    @Schema(readOnly = true)
    private Long id;

    @Schema(readOnly = true)
    private String tipo;

    @Schema(readOnly = true)
    private Long clienteId;

    @Schema(readOnly = true)
    private String clienteNome;

    @Schema(readOnly = true)
    private Long pedidoNumero;

    /** Obrigatorio apenas para lancamentos de Contas a Pagar (POST /financeiro/contas-pagar). */
    @Size(max = 150)
    private String fornecedor;

    @NotNull(message = "valor e obrigatorio")
    @DecimalMin(value = "0.01", message = "valor deve ser maior que zero")
    @Digits(integer = 10, fraction = 2, message = "valor deve ter no maximo 2 casas decimais")
    private BigDecimal valor;

    @NotNull(message = "vencimento e obrigatorio")
    private LocalDate vencimento;

    @Schema(readOnly = true)
    private String status;

    @Schema(readOnly = true)
    private LocalDateTime dataLancamento;

    @Schema(readOnly = true)
    private LocalDateTime dataPagamento;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public Long getClienteId() {
        return clienteId;
    }

    public void setClienteId(Long clienteId) {
        this.clienteId = clienteId;
    }

    public String getClienteNome() {
        return clienteNome;
    }

    public void setClienteNome(String clienteNome) {
        this.clienteNome = clienteNome;
    }

    public Long getPedidoNumero() {
        return pedidoNumero;
    }

    public void setPedidoNumero(Long pedidoNumero) {
        this.pedidoNumero = pedidoNumero;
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getDataLancamento() {
        return dataLancamento;
    }

    public void setDataLancamento(LocalDateTime dataLancamento) {
        this.dataLancamento = dataLancamento;
    }

    public LocalDateTime getDataPagamento() {
        return dataPagamento;
    }

    public void setDataPagamento(LocalDateTime dataPagamento) {
        this.dataPagamento = dataPagamento;
    }
}
