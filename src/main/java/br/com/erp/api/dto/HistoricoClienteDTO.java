package br.com.erp.api.dto;

import java.time.LocalDateTime;

public class HistoricoClienteDTO {

    private Long id;
    private String operacao;
    private String usuarioResponsavel;
    private LocalDateTime dataHora;
    private String detalhes;

    public HistoricoClienteDTO() {
    }

    public HistoricoClienteDTO(Long id, String operacao, String usuarioResponsavel, LocalDateTime dataHora, String detalhes) {
        this.id = id;
        this.operacao = operacao;
        this.usuarioResponsavel = usuarioResponsavel;
        this.dataHora = dataHora;
        this.detalhes = detalhes;
    }

    public Long getId() {
        return id;
    }

    public String getOperacao() {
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
