package br.com.erp.api.exception;

import br.com.erp.api.dto.ErroDTO;

import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import java.util.logging.Level;
import java.util.logging.Logger;

/** Ultima linha de defesa: nunca expoe stacktrace ao cliente. */
@Provider
public class GenericExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOGGER = Logger.getLogger(GenericExceptionMapper.class.getName());

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(Throwable exception) {
        if (exception instanceof WebApplicationException wae) {
            int status = wae.getResponse().getStatus();
            ErroDTO erro = new ErroDTO(status, "Erro", wae.getMessage(), caminho());
            return Response.status(status).entity(erro).type(MediaType.APPLICATION_JSON).build();
        }
        LOGGER.log(Level.SEVERE, "Erro interno nao tratado na API", exception);
        ErroDTO erro = new ErroDTO(500, "Erro interno",
                "Ocorreu um erro interno ao processar a requisicao.", caminho());
        return Response.status(500).entity(erro).type(MediaType.APPLICATION_JSON).build();
    }

    private String caminho() {
        return uriInfo != null ? uriInfo.getPath() : null;
    }
}
