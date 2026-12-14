package br.com.erp.api.security;

/** Operacoes controladas em cada {@link Modulo}. */
public enum Operacao {

    VISUALIZAR("Visualizar"),
    INCLUIR("Incluir"),
    EDITAR("Editar"),
    EXCLUIR("Excluir");

    private final String rotulo;

    Operacao(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }
}
