package br.com.erp.api.dto;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Indicadores do dashboard geral, calculados no servidor a partir dos dados reais do periodo. */
public class DashboardDTO {

    private LocalDate periodoInicio;
    private LocalDate periodoFim;
    private Usuarios usuarios;
    private Operacoes operacoes;
    private List<UsoDTO> porModulo;
    private List<UsoDTO> porDia;
    private Negocio negocio;

    public LocalDate getPeriodoInicio() { return periodoInicio; }
    public void setPeriodoInicio(LocalDate periodoInicio) { this.periodoInicio = periodoInicio; }
    public LocalDate getPeriodoFim() { return periodoFim; }
    public void setPeriodoFim(LocalDate periodoFim) { this.periodoFim = periodoFim; }
    public Usuarios getUsuarios() { return usuarios; }
    public void setUsuarios(Usuarios usuarios) { this.usuarios = usuarios; }
    public Operacoes getOperacoes() { return operacoes; }
    public void setOperacoes(Operacoes operacoes) { this.operacoes = operacoes; }
    public List<UsoDTO> getPorModulo() { return porModulo; }
    public void setPorModulo(List<UsoDTO> porModulo) { this.porModulo = porModulo; }
    /** Todos os dias do periodo, inclusive os sem operacoes. */
    public List<UsoDTO> getPorDia() { return porDia; }
    public void setPorDia(List<UsoDTO> porDia) { this.porDia = porDia; }
    public Negocio getNegocio() { return negocio; }
    public void setNegocio(Negocio negocio) { this.negocio = negocio; }

    public static class Usuarios {

        private final long ativos;
        private final long inativos;
        private final long comAtividade;

        public Usuarios(long ativos, long inativos, long comAtividade) {
            this.ativos = ativos;
            this.inativos = inativos;
            this.comAtividade = comAtividade;
        }

        public long getAtivos() { return ativos; }
        public long getInativos() { return inativos; }
        /** Usuarios distintos que realizaram operacoes no periodo. */
        public long getComAtividade() { return comAtividade; }
    }

    public static class Operacoes {

        private final long consultas;
        private final long alteracoes;
        private final long totalPeriodoAnterior;
        private final long logins;
        private final long falhas;
        private final long negados;

        public Operacoes(long consultas, long alteracoes, long totalPeriodoAnterior, long logins, long falhas,
                         long negados) {
            this.consultas = consultas;
            this.alteracoes = alteracoes;
            this.totalPeriodoAnterior = totalPeriodoAnterior;
            this.logins = logins;
            this.falhas = falhas;
            this.negados = negados;
        }

        public long getTotal() { return consultas + alteracoes; }
        public long getConsultas() { return consultas; }
        public long getAlteracoes() { return alteracoes; }
        /** Total do periodo de mesma duracao imediatamente anterior. */
        public long getTotalPeriodoAnterior() { return totalPeriodoAnterior; }
        public long getLogins() { return logins; }
        public long getFalhas() { return falhas; }
        public long getNegados() { return negados; }
    }

    @Schema(description = "Cada grupo so e preenchido se o usuario tiver permissao no modulo correspondente")
    public static class Negocio {

        private Long clientesAtivos;
        private Long produtosAtivos;
        private Long produtosEstoqueBaixo;
        private Long pedidosFinalizados;
        private BigDecimal totalFaturado;
        private BigDecimal entradasCaixa;
        private BigDecimal saidasCaixa;

        public Long getClientesAtivos() { return clientesAtivos; }
        public void setClientesAtivos(Long clientesAtivos) { this.clientesAtivos = clientesAtivos; }
        public Long getProdutosAtivos() { return produtosAtivos; }
        public void setProdutosAtivos(Long produtosAtivos) { this.produtosAtivos = produtosAtivos; }
        public Long getProdutosEstoqueBaixo() { return produtosEstoqueBaixo; }
        public void setProdutosEstoqueBaixo(Long produtosEstoqueBaixo) { this.produtosEstoqueBaixo = produtosEstoqueBaixo; }
        public Long getPedidosFinalizados() { return pedidosFinalizados; }
        public void setPedidosFinalizados(Long pedidosFinalizados) { this.pedidosFinalizados = pedidosFinalizados; }
        public BigDecimal getTotalFaturado() { return totalFaturado; }
        public void setTotalFaturado(BigDecimal totalFaturado) { this.totalFaturado = totalFaturado; }
        public BigDecimal getEntradasCaixa() { return entradasCaixa; }
        public void setEntradasCaixa(BigDecimal entradasCaixa) { this.entradasCaixa = entradasCaixa; }
        public BigDecimal getSaidasCaixa() { return saidasCaixa; }
        public void setSaidasCaixa(BigDecimal saidasCaixa) { this.saidasCaixa = saidasCaixa; }
    }
}
