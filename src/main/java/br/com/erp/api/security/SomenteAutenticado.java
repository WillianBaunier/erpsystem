package br.com.erp.api.security;

import java.lang.annotation.*;

/**
 * Endpoint liberado a qualquer usuario autenticado. Precisa ser explicito: sem esta anotacao,
 * sem {@link RequerPermissao} e sem @PermitAll o AutorizacaoFilter nega o acesso.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface SomenteAutenticado {
}
