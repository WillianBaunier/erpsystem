package br.com.erp.api.filter;

import javax.annotation.Priority;
import javax.ws.rs.Priorities;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.container.ContainerResponseContext;
import javax.ws.rs.container.ContainerResponseFilter;
import javax.ws.rs.core.SecurityContext;
import javax.ws.rs.ext.Provider;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Log de acesso simples (diferencial "Logs"): registra metodo, caminho,
 * usuario autenticado, status HTTP e tempo de resposta de toda requisicao.
 * Para auditoria de DADOS (quem alterou o que), ver HistoricoAlteracaoCliente
 * e o padrao equivalente aplicavel a outros modulos.
 */
@Provider
@Priority(Priorities.USER)
public class LogFilter implements ContainerRequestFilter, ContainerResponseFilter {

    private static final Logger LOGGER = Logger.getLogger("br.com.erp.api.access");
    private static final String PROP_INICIO = "log.inicioNanos";

    @Override
    public void filter(ContainerRequestContext requestContext) {
        requestContext.setProperty(PROP_INICIO, System.nanoTime());
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) {
        long tempoMs = -1;
        Object inicio = requestContext.getProperty(PROP_INICIO);
        if (inicio instanceof Long inicioNanos) {
            tempoMs = (System.nanoTime() - inicioNanos) / 1_000_000;
        }

        SecurityContext sc = requestContext.getSecurityContext();
        String usuario = (sc != null && sc.getUserPrincipal() != null) ? sc.getUserPrincipal().getName() : "anonimo";

        LOGGER.log(Level.INFO, () -> String.format(
                "%s %s usuario=%s status=%d tempoMs=%d",
                requestContext.getMethod(),
                requestContext.getUriInfo().getPath(),
                usuario,
                responseContext.getStatus(),
                tempoMs
        ));
    }
}
