package br.com.erp.api.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordUtilTest {

    @Test
    void deveVerificarSenhaCorretaComoValida() {
        String hash = PasswordUtil.gerarHash("minhaSenha123");
        assertTrue(PasswordUtil.verificar("minhaSenha123", hash));
    }

    @Test
    void deveRecusarSenhaIncorreta() {
        String hash = PasswordUtil.gerarHash("minhaSenha123");
        assertFalse(PasswordUtil.verificar("senhaErrada", hash));
    }

    @Test
    void doisHashesDaMesmaSenhaDevemSerDiferentes() {
        String hash1 = PasswordUtil.gerarHash("mesmaSenha");
        String hash2 = PasswordUtil.gerarHash("mesmaSenha");
        assertNotEquals(hash1, hash2, "Salts diferentes devem gerar hashes diferentes");
        assertTrue(PasswordUtil.verificar("mesmaSenha", hash1));
        assertTrue(PasswordUtil.verificar("mesmaSenha", hash2));
    }
}
