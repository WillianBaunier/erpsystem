package br.com.erp.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class FaturamentoDTO {
    private LocalDate periodoInicio;
    private LocalDate periodoFim;
    private long totalPedidos;
    private BigDecimal totalFaturado;

    public FaturamentoDTO(LocalDate periodoInicio, LocalDate periodoFim, long totalPedidos, BigDecimal totalFaturado) {
        this.periodoInicio = periodoInicio;
        this.periodoFim = periodoFim;
        this.totalPedidos = totalPedidos;
        this.totalFaturado = totalFaturado;
    }

    public LocalDate getPeriodoInicio() { return periodoInicio; }
    public LocalDate getPeriodoFim() { return periodoFim; }
    public long getTotalPedidos() { return totalPedidos; }
    public BigDecimal getTotalFaturado() { return totalFaturado; }
}
