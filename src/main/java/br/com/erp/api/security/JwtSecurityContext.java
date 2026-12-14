package br.com.erp.api.security;

import javax.ws.rs.core.SecurityContext;
import java.security.Principal;

/**
 * SecurityContext da requisicao autenticada por JWT. Instalado pelo AutenticacaoFilter; o principal
 * e o {@link UsuarioAutenticado}, de onde o AutorizacaoFilter e os endpoints leem as permissoes.
 */
public class JwtSecurityContext implements SecurityContext {

    private final UsuarioAutenticado usuario;
    private final boolean https;

    public JwtSecurityContext(UsuarioAutenticado usuario, boolean https) {
        this.usuario = usuario;
        this.https = https;
    }

    /** Usuario da requisicao, ou null quando ela nao foi autenticada. */
    public static UsuarioAutenticado usuarioDe(SecurityContext contexto) {
        Principal principal = contexto != null ? contexto.getUserPrincipal() : null;
        return principal instanceof UsuarioAutenticado usuario ? usuario : null;
    }

    @Override
    public Principal getUserPrincipal() {
        return usuario;
    }

    @Override
    public boolean isUserInRole(String role) {
        return usuario.getPerfis().contains(role);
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
