package br.com.erp.api.dto;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Digits;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

public class ItemPedidoDTO {

    @Schema(readOnly = true)
    private Long id;

    @NotNull(message = "produtoId e obrigatorio")
    private Long produtoId;

    @Schema(readOnly = true)
    private String produtoDescricao;

    @NotNull(message = "quantidade e obrigatoria")
    @Min(value = 1, message = "quantidade deve ser ao menos 1")
    private Integer quantidade;

    /** Opcional: se nao informado, o Service usa o preco atual do produto. */
    @DecimalMin(value = "0.01", message = "valorUnitario deve ser maior que zero")
    @Digits(integer = 10, fraction = 2, message = "valorUnitario deve ter no maximo 2 casas decimais")
    private BigDecimal valorUnitario;

    @DecimalMin(value = "0.00", message = "desconto nao pode ser negativo")
    @Digits(integer = 10, fraction = 2, message = "desconto deve ter no maximo 2 casas decimais")
    private BigDecimal desconto = BigDecimal.ZERO;

    @Schema(readOnly = true)
    private BigDecimal subtotal;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProdutoId() {
        return produtoId;
    }

    public void setProdutoId(Long produtoId) {
        this.produtoId = produtoId;
    }

    public String getProdutoDescricao() {
        return produtoDescricao;
    }

    public void setProdutoDescricao(String produtoDescricao) {
        this.produtoDescricao = produtoDescricao;
    }

    public Integer getQuantidade() {
        return quantidade;
    }

    public void setQuantidade(Integer quantidade) {
        this.quantidade = quantidade;
    }

    public BigDecimal getValorUnitario() {
        return valorUnitario;
    }

    public void setValorUnitario(BigDecimal valorUnitario) {
        this.valorUnitario = valorUnitario;
    }

    public BigDecimal getDesconto() {
        return desconto;
    }

    public void setDesconto(BigDecimal desconto) {
        this.desconto = desconto;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }
}
