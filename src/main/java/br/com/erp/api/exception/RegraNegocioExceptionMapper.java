package br.com.erp.api.exception;

import br.com.erp.api.dto.ErroDTO;

import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

@Provider
public class RegraNegocioExceptionMapper implements ExceptionMapper<RegraNegocioException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(RegraNegocioException exception) {
        // 422 Unprocessable Entity: requisicao bem formada, mas viola uma regra de negocio.
        ErroDTO erro = new ErroDTO(422, "Regra de negocio violada", exception.getMessage(), caminho());
        return Response.status(422).entity(erro).type(MediaType.APPLICATION_JSON).build();
    }

    private String caminho() {
        return uriInfo != null ? uriInfo.getPath() : null;
    }
}
