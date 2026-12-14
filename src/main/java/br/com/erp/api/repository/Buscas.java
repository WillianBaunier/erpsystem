package br.com.erp.api.repository;

/** Apoio as buscas por trecho de texto (LIKE). */
final class Buscas {

    private Buscas() {
    }

    /** Padrao "contem o texto", para uso com ESCAPE '!': % e _ digitados pelo usuario sao texto comum. */
    static String contendo(String texto) {
        return "%" + texto.trim().replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }
}
