package br.com.erp.api.dto;

import java.util.Set;

/** Usuario autenticado e o que ele pode fazer agora. */
public class SessaoDTO {

    private final Long id;
    private final String login;
    private final String nome;
    private final Set<String> perfis;
    private final Set<String> permissoes;
    private final long expiraEmSegundos;

    public SessaoDTO(Long id, String login, String nome, Set<String> perfis, Set<String> permissoes,
                     long expiraEmSegundos) {
        this.id = id;
        this.login = login;
        this.nome = nome;
        this.perfis = perfis;
        this.permissoes = permissoes;
        this.expiraEmSegundos = expiraEmSegundos;
    }

    public Long getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    public String getNome() {
        return nome;
    }

    public Set<String> getPerfis() {
        return perfis;
    }

    public Set<String> getPermissoes() {
        return permissoes;
    }

    /** Tempo restante do token apresentado. */
    public long getExpiraEmSegundos() {
        return expiraEmSegundos;
    }
}
