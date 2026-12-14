package br.com.erp.api.audit;

import javax.enterprise.context.RequestScoped;

import java.util.Objects;
import java.util.StringJoiner;

/**
 * Complementos da auditoria que so a regra de negocio conhece (o que mudou, de quem). Preenchido durante
 * a requisicao e lido pelo AuditoriaFilter, inclusive quando a operacao falha.
 */
@RequestScoped
public class ContextoAuditoria {

    private String loginInformado;
    private String recurso;
    private final StringJoiner detalhes = new StringJoiner("; ");

    /** Login digitado na tela de entrada, quando ainda nao ha usuario autenticado. */
    public void loginInformado(String login) {
        this.loginInformado = login;
    }

    /** Nome legivel do registro afetado. */
    public void recurso(String descricao) {
        this.recurso = descricao;
    }

    /** Registra a mudanca de um campo; nao faz nada se o valor continua o mesmo. Nunca usar com senhas. */
    public void alteracao(String campo, String antes, String depois) {
        if (!Objects.equals(antes, depois)) {
            detalhes.add(campo + ": " + vazio(antes) + " → " + vazio(depois));
        }
    }

    public String getLoginInformado() {
        return loginInformado;
    }

    public String getRecurso() {
        return recurso;
    }

    public String getDetalhes() {
        return detalhes.toString();
    }

    private static String vazio(String valor) {
        return valor == null || valor.isBlank() ? "(vazio)" : valor;
    }
}
