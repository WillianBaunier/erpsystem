package br.com.erp.api.controller;

import br.com.erp.api.audit.Auditar;
import br.com.erp.api.audit.ContextoAuditoria;
import br.com.erp.api.dto.LoginRequestDTO;
import br.com.erp.api.dto.LoginResponseDTO;
import br.com.erp.api.dto.SessaoDTO;
import br.com.erp.api.dto.TrocaSenhaDTO;
import br.com.erp.api.entity.RegistroAuditoria.OperacaoAuditada;
import br.com.erp.api.security.JwtSecurityContext;
import br.com.erp.api.security.SomenteAutenticado;
import br.com.erp.api.security.UsuarioAutenticado;
import br.com.erp.api.service.AuthService;
import br.com.erp.api.service.UsuarioService;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import javax.annotation.security.PermitAll;
import javax.inject.Inject;
import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.SecurityContext;

import java.time.Duration;
import java.time.Instant;

@Path("/auth")
@Tag(name = "Autenticacao", description = "Login e emissao de token JWT")
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {

    @Inject
    private AuthService authService;

    @Inject
    private UsuarioService usuarioService;

    @Inject
    private ContextoAuditoria contextoAuditoria;

    @POST
    @Path("/login")
    @PermitAll
    @Auditar(value = "Entrar no sistema", operacao = OperacaoAuditada.LOGIN)
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Login", description = "Autentica usuario e senha e retorna um token JWT (Bearer)")
    public Response login(@NotNull @Valid LoginRequestDTO request) {
        contextoAuditoria.loginInformado(request.getLogin());
        LoginResponseDTO resposta = authService.login(request);
        return Response.ok(resposta).build();
    }

    @GET
    @Path("/me")
    @SomenteAutenticado
    @Auditar(value = "Consultar a própria sessão", operacao = OperacaoAuditada.VISUALIZAR, ignorarSucesso = true)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Usuario autenticado, com perfis e permissoes atuais")
    public Response sessao(@Context SecurityContext sc) {
        UsuarioAutenticado usuario = JwtSecurityContext.usuarioDe(sc);
        return Response.ok(new SessaoDTO(usuario.getId(), usuario.getLogin(), usuario.getNome(), usuario.getPerfis(),
                usuario.getPermissoes(), Duration.between(Instant.now(), usuario.getExpiraEm()).toSeconds())).build();
    }

    @POST
    @Path("/logout")
    @SomenteAutenticado
    @Auditar(value = "Sair do sistema", operacao = OperacaoAuditada.LOGOUT)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Logout", description = "Invalida o token apresentado")
    public Response logout(@Context SecurityContext sc) {
        authService.logout(JwtSecurityContext.usuarioDe(sc));
        return Response.noContent().build();
    }

    @POST
    @Path("/senha")
    @SomenteAutenticado
    @Auditar(value = "Trocar a própria senha", operacao = OperacaoAuditada.EDITAR)
    @Consumes(MediaType.APPLICATION_JSON)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Trocar a propria senha",
            description = "Invalida todos os tokens do usuario e retorna um novo para a sessao atual")
    public Response trocarSenha(@NotNull @Valid TrocaSenhaDTO dto, @Context SecurityContext sc) {
        UsuarioAutenticado usuario = JwtSecurityContext.usuarioDe(sc);
        usuarioService.trocarPropriaSenha(dto.getSenhaAtual(), dto.getNovaSenha(), usuario);
        return Response.ok(authService.emitirToken(usuario.getLogin())).build();
    }
}
