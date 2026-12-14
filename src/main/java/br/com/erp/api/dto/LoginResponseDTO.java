package br.com.erp.api.dto;

import java.util.Set;

public class LoginResponseDTO {

    private String token;
    private String tipo = "Bearer";
    private long expiraEmSegundos;
    private String nome;
    private Set<String> perfis;
    private Long id;
    private String login;

    /** Permissoes efetivas, no formato MODULO:OPERACAO. */
    private Set<String> permissoes;

    public LoginResponseDTO() {
    }

    public LoginResponseDTO(String token, long expiraEmSegundos, String nome, Set<String> perfis,
                            Long id, String login, Set<String> permissoes) {
        this.token = token;
        this.expiraEmSegundos = expiraEmSegundos;
        this.nome = nome;
        this.perfis = perfis;
        this.id = id;
        this.login = login;
        this.permissoes = permissoes;
    }

    public String getToken() {
        return token;
    }

    public String getTipo() {
        return tipo;
    }

    public long getExpiraEmSegundos() {
        return expiraEmSegundos;
    }

    public String getNome() {
        return nome;
    }

    public Set<String> getPerfis() {
        return perfis;
    }

    public Long getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    public Set<String> getPermissoes() {
        return permissoes;
    }
}
