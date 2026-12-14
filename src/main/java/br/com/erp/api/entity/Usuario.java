package br.com.erp.api.entity;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "usuario", uniqueConstraints = @UniqueConstraint(name = "uk_usuario_login", columnNames = "login"))
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    /** Identifica o usuario nos tokens e nos historicos: nao muda depois do cadastro. */
    @Column(nullable = false, length = 150)
    private String login;

    /** Hash da senha (nunca a senha em texto puro). Ver PasswordUtil. */
    @Column(name = "senha_hash", nullable = false, length = 200)
    private String senhaHash;

    @Column(nullable = false)
    private Boolean ativo = true;

    /** Incluida nos tokens emitidos; ao mudar, todos os tokens anteriores deixam de valer. */
    @Column(name = "versao_token", nullable = false)
    private Integer versaoToken = 0;

    /** Nula nos usuarios anteriores ao controle desta data. */
    @Column(name = "data_cadastro", updatable = false)
    private LocalDateTime dataCadastro;

    @ManyToMany
    @JoinTable(
            name = "usuario_permissao",
            joinColumns = @JoinColumn(name = "usuario_id"),
            inverseJoinColumns = @JoinColumn(name = "permissao_id")
    )
    private Set<Perfil> perfis = new HashSet<>();

    /** Permissoes concedidas diretamente, alem das recebidas pelos perfis. */
    @ElementCollection
    @CollectionTable(name = "usuario_operacao", joinColumns = @JoinColumn(name = "usuario_id"))
    private Set<Permissao> permissoesDiretas = new HashSet<>();

    @Version
    @Column(name = "versao")
    private Long versao;

    @PrePersist
    void aoPersistir() {
        if (dataCadastro == null) {
            dataCadastro = LocalDateTime.now();
        }
    }

    public void invalidarTokens() {
        versaoToken = versaoToken + 1;
    }

    public boolean isAtivo() {
        return Boolean.TRUE.equals(ativo);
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

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public void setSenhaHash(String senhaHash) {
        this.senhaHash = senhaHash;
    }

    public Boolean getAtivo() {
        return ativo;
    }

    public void setAtivo(Boolean ativo) {
        this.ativo = ativo;
    }

    public Integer getVersaoToken() {
        return versaoToken;
    }

    public LocalDateTime getDataCadastro() {
        return dataCadastro;
    }

    public Set<Perfil> getPerfis() {
        return perfis;
    }

    public Set<Permissao> getPermissoesDiretas() {
        return permissoesDiretas;
    }

    public Long getVersao() {
        return versao;
    }
}
