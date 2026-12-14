package br.com.erp.api.dto;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(name = "Erro", description = "Estrutura padronizada de erro da API")
public class ErroDTO {

    private LocalDateTime timestamp = LocalDateTime.now();
    private int status;
    private String titulo;
    private String mensagem;
    private String caminho;

    public ErroDTO() {
    }

    public ErroDTO(int status, String titulo, String mensagem, String caminho) {
        this.status = status;
        this.titulo = titulo;
        this.mensagem = mensagem;
        this.caminho = caminho;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public int getStatus() {
        return status;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getMensagem() {
        return mensagem;
    }

    public String getCaminho() {
        return caminho;
    }
}
