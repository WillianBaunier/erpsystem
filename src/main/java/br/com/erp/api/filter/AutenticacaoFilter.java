package br.com.erp.api.filter;

import br.com.erp.api.exception.TokenInvalidoException;
import br.com.erp.api.security.JwtSecurityContext;
import br.com.erp.api.security.JwtUtil;

import javax.annotation.Priority;
import javax.inject.Inject;
import javax.ws.rs.Priorities;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.ext.Provider;

/**
 * Valida o Bearer Token (JWT) em toda requisicao e instala o SecurityContext
 * correspondente, usado posteriormente pelo AutorizacaoFilter para checar
 * @RolesAllowed nos endpoints.
 *
 * Endpoints publicos (login, health, openapi) sao explicitamente ignorados.
 */
@Provider
@Priority(Priorities.AUTHENTICATION)
public class AutenticacaoFilter implements ContainerRequestFilter {

    private static final String[] CAMINHOS_PUBLICOS = {
            "/auth/login",
            "/openapi",
            "/health"
    };

    @Inject
    private JwtUtil jwtUtil;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String caminho = requestContext.getUriInfo().getPath();

        for (String publico : CAMINHOS_PUBLICOS) {
            if (caminho.startsWith(publico)) {
                return;
            }
        }

        String authorizationHeader = requestContext.getHeaderString(HttpHeaders.AUTHORIZATION);
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new TokenInvalidoException("Header Authorization ausente ou fora do esquema Bearer");
        }

        String token = authorizationHeader.substring("Bearer ".length()).trim();
        JwtUtil.ClaimsToken claims = jwtUtil.validarEExtrairClaims(token);

        boolean https = "https".equalsIgnoreCase(requestContext.getUriInfo().getRequestUri().getScheme());
        requestContext.setSecurityContext(new JwtSecurityContext(claims.getLogin(), claims.getPerfis(), https));
    }
}
