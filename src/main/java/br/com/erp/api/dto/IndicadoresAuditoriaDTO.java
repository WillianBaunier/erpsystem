package br.com.erp.api.dto;

import java.time.LocalDate;
import java.util.List;

public class IndicadoresAuditoriaDTO {

    private final LocalDate periodoInicio;
    private final LocalDate periodoFim;
    private final ContagemAuditoriaDTO total;
    private final long usuarios;
    private final long enderecosIp;
    private final long loginsRecusados;
    private final List<ContagemAuditoriaDTO> porOperacao;
    private final List<ContagemAuditoriaDTO> porModulo;
    private final List<ContagemAuditoriaDTO> porUsuario;
    private final List<ContagemAuditoriaDTO> porDia;

    public IndicadoresAuditoriaDTO(LocalDate periodoInicio, LocalDate periodoFim, ContagemAuditoriaDTO total,
                                   long usuarios, long enderecosIp, long loginsRecusados,
                                   List<ContagemAuditoriaDTO> porOperacao, List<ContagemAuditoriaDTO> porModulo,
                                   List<ContagemAuditoriaDTO> porUsuario, List<ContagemAuditoriaDTO> porDia) {
        this.periodoInicio = periodoInicio;
        this.periodoFim = periodoFim;
        this.total = total;
        this.usuarios = usuarios;
        this.enderecosIp = enderecosIp;
        this.loginsRecusados = loginsRecusados;
        this.porOperacao = porOperacao;
        this.porModulo = porModulo;
        this.porUsuario = porUsuario;
        this.porDia = porDia;
    }

    public LocalDate getPeriodoInicio() { return periodoInicio; }
    public LocalDate getPeriodoFim() { return periodoFim; }
    public ContagemAuditoriaDTO getTotal() { return total; }
    public long getUsuarios() { return usuarios; }
    public long getEnderecosIp() { return enderecosIp; }
    public long getLoginsRecusados() { return loginsRecusados; }
    public List<ContagemAuditoriaDTO> getPorOperacao() { return porOperacao; }
    public List<ContagemAuditoriaDTO> getPorModulo() { return porModulo; }
    /** Os dez usuarios com mais registros; chave vazia reune os registros sem usuario identificado. */
    public List<ContagemAuditoriaDTO> getPorUsuario() { return porUsuario; }
    /** Todos os dias do periodo, inclusive os sem registros. */
    public List<ContagemAuditoriaDTO> getPorDia() { return porDia; }
}
