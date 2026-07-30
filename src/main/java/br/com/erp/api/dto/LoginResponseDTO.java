package br.com.erp.api.dto;

import java.util.Set;

public class LoginResponseDTO {

    private String token;
    private String tipo = "Bearer";
    private long expiraEmSegundos;
    private String nome;
    private Set<String> perfis;

    public LoginResponseDTO() {
    }

    public LoginResponseDTO(String token, long expiraEmSegundos, String nome, Set<String> perfis) {
        this.token = token;
        this.expiraEmSegundos = expiraEmSegundos;
        this.nome = nome;
        this.perfis = perfis;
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
}
