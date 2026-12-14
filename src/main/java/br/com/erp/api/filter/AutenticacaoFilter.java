package br.com.erp.api.filter;

import br.com.erp.api.service.AuthService;
import br.com.erp.api.exception.TokenInvalidoException;
import br.com.erp.api.security.JwtSecurityContext;
import br.com.erp.api.security.UsuarioAutenticado;

import javax.annotation.Priority;
import javax.inject.Inject;
import javax.ws.rs.Priorities;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.ext.Provider;

import java.util.Set;

/**
 * Valida o Bearer Token (JWT) em toda requisicao e instala o SecurityContext
 * correspondente, com as permissoes atuais do usuario, usado posteriormente pelo
 * AutorizacaoFilter para checar @RequerPermissao nos endpoints.
 *
 * Endpoints publicos (login, health, openapi) sao explicitamente ignorados.
 */
@Provider
@Priority(Priorities.AUTHENTICATION)
public class AutenticacaoFilter implements ContainerRequestFilter {

    private static final Set<String> CAMINHOS_PUBLICOS = Set.of("auth/login", "openapi", "health");

    @Inject
    private AuthService authService;

    /** Comparacao exata (ignorando barras nas pontas): um prefixo liberaria caminhos nao previstos. */
    static boolean caminhoPublico(String caminho) {
        return CAMINHOS_PUBLICOS.contains(caminho.replaceAll("^/+|/+$", ""));
    }

    @Override
    public void filter(ContainerRequestContext requestContext) {
        if (caminhoPublico(requestContext.getUriInfo().getPath())) {
            return;
        }

        String authorizationHeader = requestContext.getHeaderString(HttpHeaders.AUTHORIZATION);
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new TokenInvalidoException("Header Authorization ausente ou fora do esquema Bearer");
        }

        String token = authorizationHeader.substring("Bearer ".length()).trim();
        UsuarioAutenticado usuario = authService.autenticar(token);

        boolean https = "https".equalsIgnoreCase(requestContext.getUriInfo().getRequestUri().getScheme());
        requestContext.setSecurityContext(new JwtSecurityContext(usuario, https));
    }
}
