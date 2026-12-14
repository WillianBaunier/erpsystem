package br.com.erp.api.security;

import br.com.erp.api.entity.Perfil;
import br.com.erp.api.entity.Permissao;

import java.security.Principal;
import java.time.Instant;
import java.util.Set;

/**
 * Usuario da requisicao, com perfis e permissoes lidos do banco (e nao do token), para que
 * qualquer mudanca de acesso valha imediatamente.
 */
public class UsuarioAutenticado implements Principal {

    private final Long id;
    private final String login;
    private final String nome;
    private final Set<String> perfis;
    private final Set<String> permissoes;
    private final String hashToken;
    private final Instant expiraEm;

    public UsuarioAutenticado(Long id, String login, String nome, Set<String> perfis, Set<String> permissoes,
                              String hashToken, Instant expiraEm) {
        this.id = id;
        this.login = login;
        this.nome = nome;
        this.perfis = Set.copyOf(perfis);
        this.permissoes = Set.copyOf(permissoes);
        this.hashToken = hashToken;
        this.expiraEm = expiraEm;
    }

    public boolean pode(Modulo modulo, Operacao operacao) {
        return permissoes.contains(Permissao.chave(modulo, operacao));
    }

    public boolean isAdministrador() {
        return perfis.contains(Perfil.ADMINISTRADOR);
    }

    /** Login: valor usado como usuario responsavel nos historicos. */
    @Override
    public String getName() {
        return login;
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

    /** Permissoes efetivas (perfis + diretas) no formato MODULO:OPERACAO. */
    public Set<String> getPermissoes() {
        return permissoes;
    }

    /** SHA-256 do token apresentado, usado para revoga-lo no logout. */
    public String getHashToken() {
        return hashToken;
    }

    public Instant getExpiraEm() {
        return expiraEm;
    }
}
