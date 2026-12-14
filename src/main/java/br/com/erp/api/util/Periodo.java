package br.com.erp.api.util;

import br.com.erp.api.exception.RequisicaoInvalidaException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Periodo de dias completos (inicio e fim inclusos) no fuso do servidor. */
public record Periodo(LocalDate inicio, LocalDate fim) {

    private static final int DIAS_PADRAO = 30;
    private static final int DIAS_MAXIMO = 366;

    /** Sem datas, os ultimos 30 dias; com apenas uma, completa os mesmos 30 dias a partir dela. */
    public static Periodo de(String dataInicio, String dataFim) {
        LocalDate inicio = vazio(dataInicio) ? null : Datas.converter(dataInicio, "dataInicio");
        LocalDate fim = vazio(dataFim) ? null : Datas.converter(dataFim, "dataFim");
        if (fim == null) {
            fim = inicio == null ? LocalDate.now() : inicio.plusDays(DIAS_PADRAO - 1);
        }
        if (inicio == null) {
            inicio = fim.minusDays(DIAS_PADRAO - 1);
        }
        if (fim.isBefore(inicio)) {
            throw new RequisicaoInvalidaException("dataFim nao pode ser anterior a dataInicio");
        }
        Periodo periodo = new Periodo(inicio, fim);
        if (periodo.totalDias() > DIAS_MAXIMO) {
            throw new RequisicaoInvalidaException("O período deve ter no máximo " + DIAS_MAXIMO + " dias");
        }
        return periodo;
    }

    /** Periodo de mesma duracao imediatamente anterior. */
    public Periodo anterior() {
        return new Periodo(inicio.minusDays(totalDias()), inicio.minusDays(1));
    }

    public long totalDias() {
        return ChronoUnit.DAYS.between(inicio, fim) + 1;
    }

    public List<LocalDate> dias() {
        return inicio.datesUntil(fim.plusDays(1)).toList();
    }

    public Instant primeiroInstante() {
        return inicio.atStartOfDay(ZoneId.systemDefault()).toInstant();
    }

    /** Limite superior exclusivo. */
    public Instant limite() {
        return fim.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant();
    }

    private static boolean vazio(String texto) {
        return texto == null || texto.isBlank();
    }
}
