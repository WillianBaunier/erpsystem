package br.com.erp.api.audit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConsolidadorRegistrosTest {

    private final ConsolidadorRegistros consolidador = new ConsolidadorRegistros();

    @Test
    void registraUmaVezPorIntervaloParaCadaChave() {
        assertTrue(consolidador.registrarAgora("a", 1_000, 300));
        assertFalse(consolidador.registrarAgora("a", 1_299, 300));
        assertTrue(consolidador.registrarAgora("b", 1_299, 300));
        assertTrue(consolidador.registrarAgora("a", 1_300, 300));
    }

    @Test
    void intervaloZeroRegistraTudo() {
        assertTrue(consolidador.registrarAgora("a", 1, 0));
        assertTrue(consolidador.registrarAgora("a", 1, 0));
    }
}
