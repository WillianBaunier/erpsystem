package br.com.erp.api.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

/**
 * Hash de senhas com PBKDF2WithHmacSHA256 (disponivel nativamente na JVM,
 * sem necessidade de biblioteca externa como BCrypt). Formato armazenado:
 * "iteracoes:saltBase64:hashBase64".
 */
public final class PasswordUtil {

    private static final int ITERACOES = 120_000;
    private static final int TAMANHO_CHAVE_BITS = 256;
    private static final int TAMANHO_SALT_BYTES = 16;

    private PasswordUtil() {
    }

    public static String gerarHash(String senhaPlana) {
        try {
            byte[] salt = new byte[TAMANHO_SALT_BYTES];
            new SecureRandom().nextBytes(salt);
            byte[] hash = pbkdf2(senhaPlana.toCharArray(), salt, ITERACOES, TAMANHO_CHAVE_BITS);
            return ITERACOES + ":" + Base64.getEncoder().encodeToString(salt) + ":"
                    + Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("Falha ao gerar hash de senha", e);
        }
    }

    public static boolean verificar(String senhaPlana, String hashArmazenado) {
        try {
            String[] partes = hashArmazenado.split(":");
            int iteracoes = Integer.parseInt(partes[0]);
            byte[] salt = Base64.getDecoder().decode(partes[1]);
            byte[] hashEsperado = Base64.getDecoder().decode(partes[2]);

            byte[] hashCalculado = pbkdf2(senhaPlana.toCharArray(), salt, iteracoes, hashEsperado.length * 8);
            return constantTimeEquals(hashEsperado, hashCalculado);
        } catch (Exception e) {
            return false;
        }
    }

    private static byte[] pbkdf2(char[] senha, byte[] salt, int iteracoes, int tamanhoChaveBits)
            throws NoSuchAlgorithmException, InvalidKeySpecException {
        PBEKeySpec spec = new PBEKeySpec(senha, salt, iteracoes, tamanhoChaveBits);
        SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        return skf.generateSecret(spec).getEncoded();
    }

    private static boolean constantTimeEquals(byte[] a, byte[] b) {
        if (a.length != b.length) {
            return false;
        }
        int resultado = 0;
        for (int i = 0; i < a.length; i++) {
            resultado |= a[i] ^ b[i];
        }
        return resultado == 0;
    }
}
