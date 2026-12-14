package br.com.erp.api.dto;

public class PerfilResumoDTO {

    private final Long id;
    private final String nome;

    public PerfilResumoDTO(Long id, String nome) {
        this.id = id;
        this.nome = nome;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }
}
