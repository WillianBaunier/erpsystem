package br.com.erp.api.entity;

import javax.persistence.*;

/**
 * Perfis de acesso do sistema. O nome (ver {@link Perfil}) e usado como
 * "role" no token JWT e verificado pelo AutorizacaoFilter contra as
 * anotacoes @RolesAllowed dos endpoints.
 */
@Entity
@Table(name = "permissao", uniqueConstraints = @UniqueConstraint(name = "uk_permissao_nome", columnNames = "nome"))
public class Permissao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Perfil nome;

    public enum Perfil {
        ADMINISTRADOR, VENDEDOR, FINANCEIRO
    }

    public Permissao() {
    }

    public Permissao(Perfil nome) {
        this.nome = nome;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Perfil getNome() {
        return nome;
    }

    public void setNome(Perfil nome) {
        this.nome = nome;
    }
}
