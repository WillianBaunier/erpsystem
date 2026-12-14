package br.com.erp.api.dto;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.util.List;

public class PerfilDTO {

    @Schema(readOnly = true)
    private Long id;

    // sem virgula: os nomes viajam separados por virgula no token
    @NotBlank(message = "nome é obrigatório")
    @Pattern(regexp = "\\s*[\\p{L}\\p{N}][\\p{L}\\p{N} ._-]{1,58}[\\p{L}\\p{N}.]\\s*",
            message = "nome deve ter de 3 a 60 caracteres: letras, números, espaço, ponto, hífen ou sublinhado")
    private String nome;

    @Size(max = 200, message = "descricao deve ter no máximo 200 caracteres")
    private String descricao;

    @Schema(description = "Permissoes no formato MODULO:OPERACAO (ver GET /perfis/catalogo)")
    @NotNull(message = "permissoes é obrigatório (use uma lista vazia para nenhuma)")
    private List<@NotNull(message = "permissão inválida") String> permissoes;

    @Schema(readOnly = true, description = "Perfil do sistema: nao pode ser renomeado nem excluido")
    private Boolean sistema;

    @Schema(readOnly = true)
    private Long totalUsuarios;

    @Schema(readOnly = true, description = "Indica se quem consultou pode alterar e atribuir este perfil")
    private Boolean gerenciavel;

    /** Versao recebida na consulta. Se informada e o registro ja tiver mudado, a resposta e 409. */
    private Long versao;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public List<String> getPermissoes() {
        return permissoes;
    }

    public void setPermissoes(List<String> permissoes) {
        this.permissoes = permissoes;
    }

    public Boolean getSistema() {
        return sistema;
    }

    public void setSistema(Boolean sistema) {
        this.sistema = sistema;
    }

    public Long getTotalUsuarios() {
        return totalUsuarios;
    }

    public void setTotalUsuarios(Long totalUsuarios) {
        this.totalUsuarios = totalUsuarios;
    }

    public Boolean getGerenciavel() {
        return gerenciavel;
    }

    public void setGerenciavel(Boolean gerenciavel) {
        this.gerenciavel = gerenciavel;
    }

    public Long getVersao() {
        return versao;
    }

    public void setVersao(Long versao) {
        this.versao = versao;
    }
}
