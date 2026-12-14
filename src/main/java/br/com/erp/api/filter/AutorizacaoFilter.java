package br.com.erp.api.filter;

import br.com.erp.api.exception.AcessoNegadoException;
import br.com.erp.api.security.JwtSecurityContext;
import br.com.erp.api.security.RequerPermissao;
import br.com.erp.api.security.SomenteAutenticado;
import br.com.erp.api.security.UsuarioAutenticado;

import javax.annotation.Priority;
import javax.annotation.security.PermitAll;
import javax.ws.rs.Priorities;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.container.ResourceInfo;
import javax.ws.rs.core.Context;
import javax.ws.rs.ext.Provider;

import java.lang.reflect.Method;
import java.util.Arrays;

/**
 * Aplica @RequerPermissao (modulo x operacao), @SomenteAutenticado e @PermitAll aos endpoints, usando
 * as permissoes atuais do usuario carregadas pelo AutenticacaoFilter.
 *
 * Nega por padrao: um endpoint sem nenhuma dessas anotacoes nao e acessivel por ninguem, para que o
 * esquecimento apareca como 403 e nao como brecha.
 *
 * Executa DEPOIS da autenticacao (prioridade AUTHORIZATION = 2000).
 */
@Provider
@Priority(Priorities.AUTHORIZATION)
public class AutorizacaoFilter implements ContainerRequestFilter {

    @Context
    private ResourceInfo resourceInfo;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        Method metodo = resourceInfo.getResourceMethod();
        if (metodo == null) {
            return;
        }
        if (!autorizado(metodo, JwtSecurityContext.usuarioDe(requestContext.getSecurityContext()))) {
            throw new AcessoNegadoException("Você não tem permissão para esta operação");
        }
    }

    static boolean autorizado(Method endpoint, UsuarioAutenticado usuario) {
        if (endpoint.isAnnotationPresent(PermitAll.class)) {
            return true;
        }
        if (usuario == null) {
            return false;
        }
        return endpoint.isAnnotationPresent(SomenteAutenticado.class)
                || Arrays.stream(endpoint.getAnnotationsByType(RequerPermissao.class))
                .anyMatch(p -> usuario.pode(p.modulo(), p.operacao()));
    }
}
