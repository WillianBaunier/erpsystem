package br.com.erp.api.audit;

import br.com.erp.api.entity.RegistroAuditoria.OperacaoAuditada;

import java.lang.annotation.*;

/**
 * Descreve como o endpoint aparece na auditoria. Modulo e operacao vem de @RequerPermissao; endpoints
 * sem permissao especifica (login, logout...) ficam no modulo AUTENTICACAO e informam a operacao.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Auditar {

    /** Acao em linguagem do usuario. Ex.: "Finalizar pedido". */
    String value();

    /** Operacao registrada, quando difere da exigida em @RequerPermissao. No maximo uma. */
    OperacaoAuditada[] operacao() default {};

    /**
     * Nao registra o acesso bem-sucedido; falhas e negacoes continuam registradas. Usado nas consultas
     * dos proprios paineis (que inflariam os numeros exibidos) e nas de apoio a interface.
     */
    boolean ignorarSucesso() default false;
}
