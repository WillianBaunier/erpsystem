package br.com.erp.api.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

public class UsuarioCadastroDTO extends UsuarioEdicaoDTO {

    @NotBlank(message = "login é obrigatório")
    @Pattern(regexp = "\\s*[A-Za-z0-9][A-Za-z0-9._@-]{2,59}\\s*",
            message = "login deve ter de 3 a 60 caracteres: letras sem acento, números, ponto, hífen, sublinhado ou @")
    private String login;

    @NotBlank(message = "senha é obrigatória")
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
