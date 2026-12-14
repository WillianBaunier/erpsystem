package br.com.erp.api.entity;

import javax.persistence.*;
import java.util.HashSet;
import java.util.Set;

/**
 * Perfil de acesso: conjunto nomeado de permissoes, atribuido a usuarios. Persistido na tabela
 * "permissao", que ja guardava os perfis ADMINISTRADOR, VENDEDOR e FINANCEIRO (nome preservado
 * para nao quebrar os vinculos de bancos existentes).
 */
@Entity
@Table(name = "permissao", uniqueConstraints = @UniqueConstraint(name = "uk_permissao_nome", columnNames = "nome"))
public class Perfil {

    /** Perfil com o catalogo completo de permissoes. Nao e editavel nem excluivel. */
    public static final String ADMINISTRADOR = "ADMINISTRADOR";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String nome;

    @Column(length = 200)
    private String descricao;

    /** Perfil que acompanha o sistema: nao pode ser renomeado nem excluido. */
    @Column(nullable = false)
    private boolean sistema;

    @ElementCollection
    @CollectionTable(name = "perfil_operacao", joinColumns = @JoinColumn(name = "permissao_id"))
    private Set<Permissao> permissoes = new HashSet<>();

    @Version
    @Column(name = "versao")
    private Long versao;

    public boolean isAdministrador() {
        return ADMINISTRADOR.equals(nome);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public boolean isSistema() {
        return sistema;
    }

    public void setSistema(boolean sistema) {
        this.sistema = sistema;
    }

    public Set<Permissao> getPermissoes() {
        return permissoes;
    }

    public Long getVersao() {
        return versao;
    }
}
