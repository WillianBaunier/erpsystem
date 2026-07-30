package br.com.erp.api.controller;

import br.com.erp.api.dto.LoginRequestDTO;
import br.com.erp.api.dto.LoginResponseDTO;
import br.com.erp.api.service.AuthService;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import javax.annotation.security.PermitAll;
import javax.inject.Inject;
import javax.validation.Valid;
import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

@Path("/auth")
@Tag(name = "Autenticacao", description = "Login e emissao de token JWT")
public class AuthResource {

    @Inject
    private AuthService authService;

    @POST
    @Path("/login")
    @PermitAll
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "Login", description = "Autentica usuario e senha e retorna um token JWT (Bearer)")
    public Response login(@Valid LoginRequestDTO request) {
        LoginResponseDTO resposta = authService.login(request);
        return Response.ok(resposta).build();
    }
}
