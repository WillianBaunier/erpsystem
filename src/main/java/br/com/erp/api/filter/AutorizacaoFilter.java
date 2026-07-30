package br.com.erp.api.filter;

import br.com.erp.api.exception.AcessoNegadoException;

import javax.annotation.Priority;
import javax.annotation.security.DenyAll;
import javax.annotation.security.PermitAll;
import javax.annotation.security.RolesAllowed;
import javax.ws.rs.Priorities;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.container.ResourceInfo;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.SecurityContext;
import javax.ws.rs.ext.Provider;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;

/**
 * Aplica as anotacoes @RolesAllowed / @PermitAll / @DenyAll
 * (javax.annotation.security) sobre os metodos de Resource, usando o
 * SecurityContext instalado pelo AutenticacaoFilter.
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

        if (temAnotacao(metodo, DenyAll.class)) {
            throw new AcessoNegadoException("Operacao nao permitida");
        }

        if (temAnotacao(metodo, PermitAll.class)) {
            return;
        }

        RolesAllowed rolesAllowed = obterAnotacao(metodo, RolesAllowed.class);
        if (rolesAllowed == null) {
            // Nenhuma restricao explicita de perfil: basta estar autenticado
            // (o AutenticacaoFilter ja garantiu isso ou o caminho e publico).
            return;
        }

        SecurityContext securityContext = requestContext.getSecurityContext();
        if (securityContext == null) {
            throw new AcessoNegadoException("Autenticacao necessaria para acessar este recurso");
        }

        for (String perfil : rolesAllowed.value()) {
            if (securityContext.isUserInRole(perfil)) {
                return;
            }
        }
        throw new AcessoNegadoException("Perfil de usuario nao autorizado para esta operacao");
    }

    private boolean temAnotacao(Method metodo, Class<? extends Annotation> tipo) {
        return metodo.isAnnotationPresent(tipo) || metodo.getDeclaringClass().isAnnotationPresent(tipo);
    }

    @SuppressWarnings("unchecked")
    private <A extends Annotation> A obterAnotacao(Method metodo, Class<A> tipo) {
        A anotacao = metodo.getAnnotation(tipo);
        return anotacao != null ? anotacao : metodo.getDeclaringClass().getAnnotation(tipo);
    }
}
