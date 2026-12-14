package br.com.erp.api.dto;

import javax.validation.constraints.NotBlank;

/** Troca da propria senha. */
public class TrocaSenhaDTO extends NovaSenhaDTO {

    @NotBlank(message = "senhaAtual é obrigatória")
    private String senhaAtual;

    public String getSenhaAtual() {
        return senhaAtual;
    }

    public void setSenhaAtual(String senhaAtual) {
        this.senhaAtual = senhaAtual;
    }
}
