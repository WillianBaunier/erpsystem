package br.com.erp.api.entity;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * Registra o historico de alteracoes de um cliente (auditoria).
 * Uma linha e criada a cada CADASTRO, ALTERACAO ou EXCLUSAO (logica).
 */
@Entity
@Table(name = "cliente_historico")
public class HistoricoAlteracaoCliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cliente_id", nullable = false)
    private Long clienteId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoOperacao operacao;

    @Column(name = "usuario_responsavel", length = 150)
    private String usuarioResponsavel;

    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    @Column(name = "detalhes", columnDefinition = "text")
    private String detalhes;

    public HistoricoAlteracaoCliente() {
    }

    public HistoricoAlteracaoCliente(Long clienteId, TipoOperacao operacao, String usuarioResponsavel, String detalhes) {
        this.clienteId = clienteId;
        this.operacao = operacao;
        this.usuarioResponsavel = usuarioResponsavel;
        this.detalhes = detalhes;
        this.dataHora = LocalDateTime.now();
    }

    public enum TipoOperacao {
        CADASTRO, ALTERACAO, EXCLUSAO_LOGICA, REATIVACAO
    }

    public Long getId() {
        return id;
    }

    public Long getClienteId() {
        return clienteId;
    }

    public TipoOperacao getOperacao() {
        return operacao;
    }

    public String getUsuarioResponsavel() {
        return usuarioResponsavel;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public String getDetalhes() {
        return detalhes;
    }
}
