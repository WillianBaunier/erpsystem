package br.com.erp.api.util;

import br.com.erp.api.exception.RegraNegocioException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class PoliticaSenhaTest {

    @ParameterizedTest
    @ValueSource(strings = {"", "curta1", "somenteletras", "1234567890", "ana.silva2026", "ANA.SILVA2026", "Admin123"})
    void recusaSenhaFraca(String senha) {
        assertThrows(RegraNegocioException.class, () -> PoliticaSenha.exigir(senha, "ana.silva"));
    }

    @Test
    void recusaNulaOuLongaDemais() {
        assertThrows(RegraNegocioException.class, () -> PoliticaSenha.exigir(null, "ana"));
        assertThrows(RegraNegocioException.class, () -> PoliticaSenha.exigir("a1".repeat(65), "ana"));
    }

    @Test
    void aceitaLetrasComNumeros() {
        assertDoesNotThrow(() -> PoliticaSenha.exigir("café com leite 7", "ana"));
    }
}
