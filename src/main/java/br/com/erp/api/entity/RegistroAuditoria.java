package br.com.erp.api.entity;

import javax.persistence.*;
import java.time.Instant;

/**
 * Registro da trilha de auditoria. Nao tem setters e a tabela recusa UPDATE, DELETE e TRUNCATE
 * (trigger em sql/02): depois de gravado, so pode ser consultado.
 */
@Entity
@Table(name = "auditoria")
public class RegistroAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Instante absoluto (TIMESTAMPTZ): nao depende do fuso do servidor. */
    @Column(name = "data_hora", nullable = false, updatable = false)
    private Instant dataHora;

    @Column(name = "usuario_id", updatable = false)
    private Long usuarioId;

    @Column(name = "usuario_login", length = 150, updatable = false)
    private String usuarioLogin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private OperacaoAuditada operacao;

    /** Nome do Modulo, ou AUTENTICACAO para entrada, saida e troca de senha. */
    @Column(nullable = false, length = 40, updatable = false)
    private String modulo;

    @Column(nullable = false, length = 120, updatable = false)
    private String acao;

    @Column(name = "recurso_id", length = 40, updatable = false)
    private String recursoId;

    @Column(length = 200, updatable = false)
    private String recurso;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private Resultado resultado;

    @Column(name = "status_http", nullable = false, updatable = false)
    private Integer statusHttp;

    @Column(nullable = false, length = 10, updatable = false)
    private String metodo;

    @Column(nullable = false, length = 300, updatable = false)
    private String caminho;

    @Column(length = 45, updatable = false)
    private String ip;

    @Column(columnDefinition = "text", updatable = false)
    private String detalhes;

    public enum OperacaoAuditada {
        LOGIN, LOGOUT, VISUALIZAR, EXPORTAR, INCLUIR, EDITAR, EXCLUIR
    }

    public enum Resultado {
        /** Concluida. */
        SUCESSO,
        /** Recusada por validacao, regra de negocio, conflito ou erro: nada foi alterado. */
        FALHA,
        /** Barrada por falta de autenticacao ou de permissao. */
        NEGADO
    }

    protected RegistroAuditoria() {
    }

    public RegistroAuditoria(Instant dataHora, OperacaoAuditada operacao, String modulo, String acao,
                             Resultado resultado, int statusHttp, String metodo, String caminho, String ip) {
        this.dataHora = dataHora;
        this.operacao = operacao;
        this.modulo = modulo;
        this.acao = limitar(acao, 120);
        this.resultado = resultado;
        this.statusHttp = statusHttp;
        this.metodo = limitar(metodo, 10);
        this.caminho = limitar(caminho, 300);
        this.ip = ip;
    }

    public RegistroAuditoria comUsuario(Long id, String login) {
        this.usuarioId = id;
        this.usuarioLogin = limitar(login, 150);
        return this;
    }

    public RegistroAuditoria comRecurso(String id, String descricao) {
        this.recursoId = limitar(id, 40);
        this.recurso = limitar(descricao, 200);
        return this;
    }

    public RegistroAuditoria comDetalhes(String texto) {
        this.detalhes = limitar(texto, 4000);
        return this;
    }

    /** O registro nao pode falhar por causa do conteudo: corta o excesso e tira o byte nulo, que o banco recusa. */
    private static String limitar(String texto, int tamanho) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String limpo = texto.replace('\0', '?');
        return limpo.length() <= tamanho ? limpo : limpo.substring(0, tamanho - 1) + "…";
    }

    public Long getId() {
        return id;
    }

    public Instant getDataHora() {
        return dataHora;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public String getUsuarioLogin() {
        return usuarioLogin;
    }

    public OperacaoAuditada getOperacao() {
        return operacao;
    }

    public String getModulo() {
        return modulo;
    }

    public String getAcao() {
        return acao;
    }

    public String getRecursoId() {
        return recursoId;
    }

    public String getRecurso() {
        return recurso;
    }

    public Resultado getResultado() {
        return resultado;
    }

    public Integer getStatusHttp() {
        return statusHttp;
    }

    public String getMetodo() {
        return metodo;
    }

    public String getCaminho() {
        return caminho;
    }

    public String getIp() {
        return ip;
    }

    public String getDetalhes() {
        return detalhes;
    }
}
