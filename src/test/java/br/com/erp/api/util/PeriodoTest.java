package br.com.erp.api.util;

import br.com.erp.api.exception.RequisicaoInvalidaException;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class PeriodoTest {

    @Test
    void semDatasUsaOsUltimosTrintaDias() {
        Periodo periodo = Periodo.de(null, " ");
        assertEquals(LocalDate.now(), periodo.fim());
        assertEquals(30, periodo.totalDias());
        assertEquals(30, periodo.dias().size());
    }

    @Test
    void incluiODiaFinalInteiroNoFusoDoServidor() {
        Periodo periodo = Periodo.de("2026-02-27", "2026-02-28");
        assertEquals(LocalDate.of(2026, 3, 1).atStartOfDay(ZoneId.systemDefault()).toInstant(), periodo.limite());
        assertEquals(new Periodo(LocalDate.of(2026, 2, 25), LocalDate.of(2026, 2, 26)), periodo.anterior());
    }

    @Test
    void recusaPeriodoInvalido() {
        assertThrows(RequisicaoInvalidaException.class, () -> Periodo.de("2026-02-02", "2026-02-01"));
        assertThrows(RequisicaoInvalidaException.class, () -> Periodo.de("2020-01-01", "2026-02-01"));
        assertThrows(RequisicaoInvalidaException.class, () -> Periodo.de("01/02/2026", null));
    }
}
