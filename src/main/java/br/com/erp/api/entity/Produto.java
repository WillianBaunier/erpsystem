package br.com.erp.api.entity;

import javax.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "produto", uniqueConstraints = @UniqueConstraint(name = "uk_produto_codigo", columnNames = "codigo"))
public class Produto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String codigo;

    @Column(nullable = false, length = 200)
    private String descricao;

    @Column(length = 100)
    private String categoria;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal preco;

    @Column(nullable = false)
    private Integer quantidade = 0;

    @Column(name = "estoque_minimo", nullable = false)
    private Integer estoqueMinimo = 0;

    @Column(length = 150)
    private String fornecedor;

    @Column(nullable = false)
    private Boolean ativo = true;

    /** Caminho relativo do arquivo de imagem enviado (upload), se houver. */
    @Column(name = "imagem_path", length = 300)
    private String imagemPath;

    @Version
    @Column(name = "versao")
    private Long versao;

    /**
     * Conta somente as edicoes dos dados cadastrais. A "versao" acima tambem muda a cada venda ou
     * movimentacao de estoque, o que faria a edicao acusar conflito sem ninguem ter mexido no cadastro.
     */
    @Column(name = "versao_cadastro", nullable = false)
    private long versaoCadastro;

    public void registrarEdicaoCadastral() {
        versaoCadastro++;
    }

    public Long getVersaoCadastro() {
        return versaoCadastro;
    }

    public boolean estoqueBaixo() {
        return quantidade != null && estoqueMinimo != null && quantidade <= estoqueMinimo;
    }

    public boolean semEstoque() {
        return quantidade == null || quantidade <= 0;
    }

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

    public String getImagemPath() {
        return imagemPath;
    }

    public void setImagemPath(String imagemPath) {
        this.imagemPath = imagemPath;
    }
}
