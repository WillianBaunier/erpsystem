package br.com.erp.api.filter;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AutenticacaoFilterTest {

    @Test
    void somenteOCaminhoExatoDeLoginEhPublico() {
        assertTrue(AutenticacaoFilter.caminhoPublico("/auth/login"));
        assertTrue(AutenticacaoFilter.caminhoPublico("auth/login/"));
        assertFalse(AutenticacaoFilter.caminhoPublico("/auth/login-admin"));
        assertFalse(AutenticacaoFilter.caminhoPublico("/health-relatorios"));
        assertFalse(AutenticacaoFilter.caminhoPublico("/clientes"));
    }
}
