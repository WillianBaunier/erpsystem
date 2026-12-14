package br.com.erp.api.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

/** Dados alteraveis de um usuario. Login, senha e situacao tem operacoes proprias. */
public class UsuarioEdicaoDTO {

    @NotBlank(message = "nome é obrigatório")
    @Size(max = 150, message = "nome deve ter no máximo 150 caracteres")
    private String nome;

    /** Ids dos perfis do usuario (substitui a lista atual). */
    @NotNull(message = "perfis é obrigatório (use uma lista vazia para nenhum)")
    private List<@NotNull(message = "perfil inválido") Long> perfis;

    /** Permissoes diretas, alem das dos perfis, no formato MODULO:OPERACAO (substitui a lista atual). */
    @NotNull(message = "permissoes é obrigatório (use uma lista vazia para nenhuma)")
    private List<@NotNull(message = "permissão inválida") String> permissoes;

    /** Versao recebida na consulta. Se informada e o registro ja tiver mudado, a resposta e 409. */
    private Long versao;

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public List<Long> getPerfis() {
        return perfis;
    }

    public void setPerfis(List<Long> perfis) {
        this.perfis = perfis;
    }

    public List<String> getPermissoes() {
        return permissoes;
    }

    public void setPermissoes(List<String> permissoes) {
        this.permissoes = permissoes;
    }

    public Long getVersao() {
        return versao;
    }

    public void setVersao(Long versao) {
        this.versao = versao;
    }
}
