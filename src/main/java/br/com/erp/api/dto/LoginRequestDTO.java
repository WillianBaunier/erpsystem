package br.com.erp.api.dto;

import javax.validation.constraints.NotBlank;

public class LoginRequestDTO {

    @NotBlank(message = "login e obrigatorio")
    private String login;

    @NotBlank(message = "senha e obrigatoria")
    private String senha;

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }
}
