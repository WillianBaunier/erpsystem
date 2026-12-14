package br.com.erp.api.security;

import java.lang.annotation.*;

/**
 * Permissao (modulo x operacao) exigida pelo endpoint, conferida pelo AutorizacaoFilter.
 * Quando repetida, basta ter UMA das permissoes indicadas.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Repeatable(RequerPermissao.Alternativas.class)
public @interface RequerPermissao {

    Modulo modulo();

    Operacao operacao();

    @Documented
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @interface Alternativas {
        RequerPermissao[] value();
    }
}
