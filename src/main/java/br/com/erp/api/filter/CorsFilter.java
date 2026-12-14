package br.com.erp.api.filter;

import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.container.PreMatching;
import javax.ws.rs.core.Response;
import br.com.erp.api.config.AppSettings;

import javax.inject.Inject;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerResponseContext;
import javax.ws.rs.container.ContainerResponseFilter;
import javax.ws.rs.ext.Provider;

import java.io.IOException;

@Provider
@PreMatching
public class CorsFilter implements ContainerRequestFilter, ContainerResponseFilter {

    @Inject
    private AppSettings appSettings;

    /**
     * Responde o preflight antes do roteamento e da autenticacao (o navegador nao envia o token no
     * OPTIONS). Os cabecalhos CORS sao acrescentados pelo filtro de resposta.
     */
    @Override
    public void filter(ContainerRequestContext requestContext) {
        if ("OPTIONS".equals(requestContext.getMethod())) {
            requestContext.abortWith(Response.noContent().build());
        }
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext)
            throws IOException {
        responseContext.getHeaders().putSingle("Access-Control-Allow-Origin", appSettings.corsOrigensPermitidas());
        responseContext.getHeaders().putSingle("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        responseContext.getHeaders().putSingle("Access-Control-Allow-Headers", "Authorization, Content-Type");
        responseContext.getHeaders().putSingle("Access-Control-Max-Age", "3600");
    }
}
