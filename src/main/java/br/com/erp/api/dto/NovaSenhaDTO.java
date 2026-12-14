package br.com.erp.api.dto;

import javax.validation.constraints.NotBlank;

/** Redefinicao da senha de um usuario por quem o administra. */
public class NovaSenhaDTO {

    @NotBlank(message = "novaSenha é obrigatória")
    private String novaSenha;

    public String getNovaSenha() {
        return novaSenha;
    }

    public void setNovaSenha(String novaSenha) {
        this.novaSenha = novaSenha;
    }
}
