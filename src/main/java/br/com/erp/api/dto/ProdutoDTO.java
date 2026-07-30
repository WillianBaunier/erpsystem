package br.com.erp.api.dto;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import javax.validation.constraints.*;
import java.math.BigDecimal;

public class ProdutoDTO {

    @Schema(readOnly = true)
    private Long id;

    @NotBlank(message = "codigo e obrigatorio")
    @Size(max = 50)
    private String codigo;

    @NotBlank(message = "descricao e obrigatoria")
    @Size(max = 200)
    private String descricao;

    @Size(max = 100)
    private String categoria;

    @NotNull(message = "preco e obrigatorio")
    @DecimalMin(value = "0.01", message = "preco deve ser maior que zero")
    private BigDecimal preco;

    @NotNull(message = "quantidade e obrigatoria")
    @Min(value = 0, message = "quantidade nao pode ser negativa")
    private Integer quantidade;

    @NotNull(message = "estoqueMinimo e obrigatorio")
    @Min(value = 0, message = "estoqueMinimo nao pode ser negativo")
    private Integer estoqueMinimo;

    @Size(max = 150)
    private String fornecedor;

    private Boolean ativo;

    @Schema(readOnly = true, description = "Indica se a quantidade em estoque esta no ou abaixo do minimo configurado")
    private Boolean estoqueBaixo;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public void setPreco(BigDecimal preco) {
        this.preco = preco;
    }

    public Integer getQuantidade() {
        return quantidade;
    }

    public void setQuantidade(Integer quantidade) {
        this.quantidade = quantidade;
    }

    public Integer getEstoqueMinimo() {
        return estoqueMinimo;
    }

    public void setEstoqueMinimo(Integer estoqueMinimo) {
        this.estoqueMinimo = estoqueMinimo;
    }

    public String getFornecedor() {
        return fornecedor;
    }

    public void setFornecedor(String fornecedor) {
        this.fornecedor = fornecedor;
    }

    public Boolean getAtivo() {
        return ativo;
    }

    public void setAtivo(Boolean ativo) {
        this.ativo = ativo;
    }

    public Boolean getEstoqueBaixo() {
        return estoqueBaixo;
    }

    public void setEstoqueBaixo(Boolean estoqueBaixo) {
        this.estoqueBaixo = estoqueBaixo;
    }
}
