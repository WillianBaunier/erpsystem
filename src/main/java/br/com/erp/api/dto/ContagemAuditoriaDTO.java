package br.com.erp.api.dto;

/** Quantidade de registros de auditoria de um grupo (operacao, modulo, usuario ou dia), por resultado. */
public class ContagemAuditoriaDTO {

    private final String chave;
    private final long total;
    private final long sucesso;
    private final long falha;
    private final long negado;

    public ContagemAuditoriaDTO(String chave, long total, long sucesso, long falha, long negado) {
        this.chave = chave;
        this.total = total;
        this.sucesso = sucesso;
        this.falha = falha;
        this.negado = negado;
    }

    public String getChave() { return chave; }
    public long getTotal() { return total; }
    public long getSucesso() { return sucesso; }
    public long getFalha() { return falha; }
    public long getNegado() { return negado; }
}
