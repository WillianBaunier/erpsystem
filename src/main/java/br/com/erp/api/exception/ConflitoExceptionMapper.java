package br.com.erp.api.exception;

import br.com.erp.api.dto.ErroDTO;

import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

@Provider
public class ConflitoExceptionMapper implements ExceptionMapper<ConflitoException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(ConflitoException exception) {
        ErroDTO erro = new ErroDTO(409, "Conflito", exception.getMessage(), caminho());
        return Response.status(409).entity(erro).type(MediaType.APPLICATION_JSON).build();
    }

    private String caminho() {
        return uriInfo != null ? uriInfo.getPath() : null;
    }
}
