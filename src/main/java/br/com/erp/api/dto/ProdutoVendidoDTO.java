package br.com.erp.api.dto;

import java.math.BigDecimal;

public class ProdutoVendidoDTO {
    private String codigo;
    private String descricao;
    private long quantidadeVendida;
    private BigDecimal totalVendido;

    public ProdutoVendidoDTO(String codigo, String descricao, long quantidadeVendida, BigDecimal totalVendido) {
        this.codigo = codigo;
        this.descricao = descricao;
        this.quantidadeVendida = quantidadeVendida;
        this.totalVendido = totalVendido;
    }

    public String getCodigo() { return codigo; }
    public String getDescricao() { return descricao; }
    public long getQuantidadeVendida() { return quantidadeVendida; }
    public BigDecimal getTotalVendido() { return totalVendido; }
}
