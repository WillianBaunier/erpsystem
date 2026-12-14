package br.com.erp.api.dto;

import br.com.erp.api.entity.RegistroAuditoria;
import br.com.erp.api.util.Datas;

import java.time.OffsetDateTime;

public class RegistroAuditoriaDTO {

    private final RegistroAuditoria registro;

    public RegistroAuditoriaDTO(RegistroAuditoria registro) {
        this.registro = registro;
    }

    public Long getId() { return registro.getId(); }
    public OffsetDateTime getDataHora() { return Datas.noFusoDoServidor(registro.getDataHora()); }
    public Long getUsuarioId() { return registro.getUsuarioId(); }
    public String getUsuarioLogin() { return registro.getUsuarioLogin(); }
    public String getOperacao() { return registro.getOperacao().name(); }
    public String getModulo() { return registro.getModulo(); }
    public String getAcao() { return registro.getAcao(); }
    public String getRecursoId() { return registro.getRecursoId(); }
    public String getRecurso() { return registro.getRecurso(); }
    public String getResultado() { return registro.getResultado().name(); }
    public Integer getStatusHttp() { return registro.getStatusHttp(); }
    public String getMetodo() { return registro.getMetodo(); }
    public String getCaminho() { return registro.getCaminho(); }
    public String getIp() { return registro.getIp(); }
    public String getDetalhes() { return registro.getDetalhes(); }
}
