package br.com.erp.api.exception;

import br.com.erp.api.dto.ErroDTO;

import javax.validation.ConstraintViolationException;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import java.util.stream.Collectors;

@Provider
public class ValidacaoExceptionMapper implements ExceptionMapper<ConstraintViolationException> {

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(ConstraintViolationException exception) {
        String mensagem = exception.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.joining("; "));
        ErroDTO erro = new ErroDTO(400, "Erro de validacao",
                mensagem.isBlank() ? "Parametros invalidos" : mensagem,
                uriInfo != null ? uriInfo.getPath() : null);
        return Response.status(400).entity(erro).type(MediaType.APPLICATION_JSON).build();
    }
}
