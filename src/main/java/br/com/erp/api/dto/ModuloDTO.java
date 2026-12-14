package br.com.erp.api.dto;

import java.util.List;

/** Item do catalogo de permissoes: modulo e as operacoes que existem nele. */
public class ModuloDTO {

    private final String modulo;
    private final String rotulo;
    private final List<String> operacoes;

    public ModuloDTO(String modulo, String rotulo, List<String> operacoes) {
        this.modulo = modulo;
        this.rotulo = rotulo;
        this.operacoes = operacoes;
    }

    public String getModulo() {
        return modulo;
    }

    public String getRotulo() {
        return rotulo;
    }

    public List<String> getOperacoes() {
        return operacoes;
    }
}
