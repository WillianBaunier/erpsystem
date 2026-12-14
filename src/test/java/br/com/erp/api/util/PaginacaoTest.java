package br.com.erp.api.util;

import br.com.erp.api.config.AppSettings;
import br.com.erp.api.exception.RequisicaoInvalidaException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaginacaoTest {

    private final AppSettings appSettings = new AppSettings();

    @Test
    void deveUsarPadraoELimitarAoMaximo() {
        assertEquals(appSettings.tamanhoPaginaPadrao(), Paginacao.tamanhoValido(0, null, appSettings));
        assertEquals(appSettings.tamanhoPaginaMaximo(), Paginacao.tamanhoValido(0, 1_000_000, appSettings));
    }

    @Test
    void deveRecusarValoresForaDoIntervalo() {
        assertThrows(RequisicaoInvalidaException.class, () -> Paginacao.tamanhoValido(-1, 10, appSettings));
        assertThrows(RequisicaoInvalidaException.class, () -> Paginacao.tamanhoValido(0, 0, appSettings));
        assertThrows(RequisicaoInvalidaException.class,
                () -> Paginacao.tamanhoValido(Integer.MAX_VALUE, 10, appSettings));
    }
}
