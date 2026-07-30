package br.com.erp.api.dto;

import java.math.BigDecimal;

public class TopClienteDTO {
    private Long clienteId;
    private String nome;
    private long totalPedidos;
    private BigDecimal totalComprado;

    public TopClienteDTO(Long clienteId, String nome, long totalPedidos, BigDecimal totalComprado) {
        this.clienteId = clienteId;
        this.nome = nome;
        this.totalPedidos = totalPedidos;
        this.totalComprado = totalComprado;
    }

    public Long getClienteId() { return clienteId; }
    public String getNome() { return nome; }
    public long getTotalPedidos() { return totalPedidos; }
    public BigDecimal getTotalComprado() { return totalComprado; }
}
