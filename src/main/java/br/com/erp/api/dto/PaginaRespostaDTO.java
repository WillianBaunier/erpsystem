package br.com.erp.api.dto;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;

@Schema(name = "PaginaResposta", description = "Envelope padrao de resposta paginada")
public class PaginaRespostaDTO<T> {

    private List<T> conteudo;
    private int pagina;
    private int tamanho;
    private long totalElementos;
    private int totalPaginas;

    public PaginaRespostaDTO() {
    }

    public PaginaRespostaDTO(List<T> conteudo, int pagina, int tamanho, long totalElementos) {
        this.conteudo = conteudo;
        this.pagina = pagina;
        this.tamanho = tamanho;
        this.totalElementos = totalElementos;
        this.totalPaginas = tamanho == 0 ? 0 : (int) Math.ceil((double) totalElementos / tamanho);
    }

    public List<T> getConteudo() {
        return conteudo;
    }

    public int getPagina() {
        return pagina;
    }

    public int getTamanho() {
        return tamanho;
    }

    public long getTotalElementos() {
        return totalElementos;
    }

    public int getTotalPaginas() {
        return totalPaginas;
    }
}
