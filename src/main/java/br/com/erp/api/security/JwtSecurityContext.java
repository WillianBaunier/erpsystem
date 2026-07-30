package br.com.erp.api.security;

import javax.ws.rs.core.SecurityContext;
import java.security.Principal;
import java.util.Set;

/**
 * Implementacao de SecurityContext baseada nos claims extraidos do JWT.
 * Usada pelo AutenticacaoFilter e consultada pelo AutorizacaoFilter
 * (isUserInRole) para aplicar as restricoes de @RolesAllowed.
 */
public class JwtSecurityContext implements SecurityContext {

    private final String login;
    private final Set<String> perfis;
    private final boolean https;

    public JwtSecurityContext(String login, Set<String> perfis, boolean https) {
        this.login = login;
        this.perfis = perfis;
        this.https = https;
    }

    @Override
    public Principal getUserPrincipal() {
        return () -> login;
    }

    @Override
    public boolean isUserInRole(String role) {
        return perfis.contains(role);
    }

    @Override
    public boolean isSecure() {
        return https;
    }

    @Override
    public String getAuthenticationScheme() {
        return "Bearer";
    }
}
