package br.com.erp.api.dto;

public class ProdutoSemEstoqueDTO {
    private Long id;
    private String codigo;
    private String descricao;
    private int quantidade;
    private int estoqueMinimo;

    public ProdutoSemEstoqueDTO(Long id, String codigo, String descricao, int quantidade, int estoqueMinimo) {
        this.id = id;
        this.codigo = codigo;
        this.descricao = descricao;
        this.quantidade = quantidade;
        this.estoqueMinimo = estoqueMinimo;
    }

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getDescricao() { return descricao; }
    public int getQuantidade() { return quantidade; }
    public int getEstoqueMinimo() { return estoqueMinimo; }
}
