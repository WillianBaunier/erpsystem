package br.com.erp.api.dto;

/** Operacoes concluidas em um modulo ou dia, separadas em consultas e alteracoes. */
public class UsoDTO {

    private final String chave;
    private final long consultas;
    private final long alteracoes;
    private final long usuarios;

    public UsoDTO(String chave, long consultas, long alteracoes, long usuarios) {
        this.chave = chave;
        this.consultas = consultas;
        this.alteracoes = alteracoes;
        this.usuarios = usuarios;
    }

    public String getChave() { return chave; }
    public long getConsultas() { return consultas; }
    public long getAlteracoes() { return alteracoes; }
    public long getTotal() { return consultas + alteracoes; }
    /** Usuarios distintos. */
    public long getUsuarios() { return usuarios; }
}
