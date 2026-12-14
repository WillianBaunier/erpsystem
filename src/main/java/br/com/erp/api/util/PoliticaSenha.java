package br.com.erp.api.util;

import br.com.erp.api.exception.RegraNegocioException;

import java.util.Locale;
import java.util.Set;

/** Requisitos minimos para novas senhas (as ja cadastradas continuam validas). */
public final class PoliticaSenha {

    public static final int TAMANHO_MINIMO = 8;
    public static final int TAMANHO_MAXIMO = 128;

    private static final Set<String> COMUNS = Set.of(
            "admin123", "vendedor123", "financeiro123", "senha123", "senha1234", "senha12345", "mudar123", "teste123",
            "abc12345", "abcd1234", "a1234567", "12345678a", "qwerty123", "password1", "password123", "brasil123");

    private PoliticaSenha() {
    }

    /** @throws RegraNegocioException com o requisito nao atendido */
    public static void exigir(String senha, String login) {
        if (senha == null || senha.length() < TAMANHO_MINIMO || senha.length() > TAMANHO_MAXIMO) {
            throw new RegraNegocioException("A senha deve ter entre " + TAMANHO_MINIMO + " e " + TAMANHO_MAXIMO
                    + " caracteres");
        }
        if (senha.chars().noneMatch(Character::isLetter) || senha.chars().noneMatch(Character::isDigit)) {
            throw new RegraNegocioException("A senha deve ter ao menos uma letra e um número");
        }
        String minuscula = senha.toLowerCase(Locale.ROOT);
        if (minuscula.contains(login.toLowerCase(Locale.ROOT))) {
            throw new RegraNegocioException("A senha não pode conter o login");
        }
        if (COMUNS.contains(minuscula)) {
            throw new RegraNegocioException("Esta senha é muito comum. Escolha outra.");
        }
    }
}
