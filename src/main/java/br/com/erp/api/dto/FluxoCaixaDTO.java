package br.com.erp.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class FluxoCaixaDTO {
    private LocalDate periodoInicio;
    private LocalDate periodoFim;
    private BigDecimal totalEntradas;
    private BigDecimal totalSaidas;
    private BigDecimal saldo;

    public FluxoCaixaDTO(LocalDate periodoInicio, LocalDate periodoFim, BigDecimal totalEntradas, BigDecimal totalSaidas) {
        this.periodoInicio = periodoInicio;
        this.periodoFim = periodoFim;
        this.totalEntradas = totalEntradas;
        this.totalSaidas = totalSaidas;
        this.saldo = totalEntradas.subtract(totalSaidas);
    }

    public LocalDate getPeriodoInicio() { return periodoInicio; }
    public LocalDate getPeriodoFim() { return periodoFim; }
    public BigDecimal getTotalEntradas() { return totalEntradas; }
    public BigDecimal getTotalSaidas() { return totalSaidas; }
    public BigDecimal getSaldo() { return saldo; }
}
