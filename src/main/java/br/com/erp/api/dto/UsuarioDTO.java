package br.com.erp.api.dto;

import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;

/** Usuario retornado pela API. Nunca inclui a senha nem o seu hash. */
public class UsuarioDTO {

    private Long id;
    private String nome;
    private String login;
    private boolean ativo;
    private LocalDateTime dataCadastro;
    private Long versao;
    private List<PerfilResumoDTO> perfis;

    @Schema(description = "Permissoes concedidas diretamente (somente na consulta por id)")
    private List<String> permissoesDiretas;

    @Schema(description = "Permissoes dos perfis somadas as diretas (somente na consulta por id)")
    private List<String> permissoesEfetivas;

    @Schema(description = "Ultimo login com sucesso (somente na consulta por id)")
    private OffsetDateTime ultimoAcesso;

    @Schema(description = "Indica se quem consultou pode alterar este usuario (somente na consulta por id)")
    private Boolean gerenciavel;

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

    public String getLogin() {
        return login;
    }

    public void setLogin(String login) {
        this.login = login;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    public LocalDateTime getDataCadastro() {
        return dataCadastro;
    }

    public void setDataCadastro(LocalDateTime dataCadastro) {
        this.dataCadastro = dataCadastro;
    }

    public Long getVersao() {
        return versao;
    }

    public void setVersao(Long versao) {
        this.versao = versao;
    }

    public List<PerfilResumoDTO> getPerfis() {
        return perfis;
    }

    public void setPerfis(List<PerfilResumoDTO> perfis) {
        this.perfis = perfis;
    }

    public List<String> getPermissoesDiretas() {
        return permissoesDiretas;
    }

    public void setPermissoesDiretas(List<String> permissoesDiretas) {
        this.permissoesDiretas = permissoesDiretas;
    }

    public List<String> getPermissoesEfetivas() {
        return permissoesEfetivas;
    }

    public void setPermissoesEfetivas(List<String> permissoesEfetivas) {
        this.permissoesEfetivas = permissoesEfetivas;
    }

    public OffsetDateTime getUltimoAcesso() {
        return ultimoAcesso;
    }

    public void setUltimoAcesso(OffsetDateTime ultimoAcesso) {
        this.ultimoAcesso = ultimoAcesso;
    }

    public Boolean getGerenciavel() {
        return gerenciavel;
    }

    public void setGerenciavel(Boolean gerenciavel) {
        this.gerenciavel = gerenciavel;
    }
}
