package br.com.erp.api.controller;

import br.com.erp.api.audit.Auditar;
import br.com.erp.api.config.AppSettings;
import br.com.erp.api.dto.NovaSenhaDTO;
import br.com.erp.api.dto.UsuarioCadastroDTO;
import br.com.erp.api.dto.UsuarioEdicaoDTO;
import br.com.erp.api.exception.RequisicaoInvalidaException;
import br.com.erp.api.security.JwtSecurityContext;
import br.com.erp.api.security.Modulo;
import br.com.erp.api.security.Operacao;
import br.com.erp.api.security.RequerPermissao;
import br.com.erp.api.service.UsuarioService;
import br.com.erp.api.util.Paginacao;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import javax.inject.Inject;
import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.ws.rs.*;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.SecurityContext;

@Path("/usuarios")
@Tag(name = "Usuarios", description = "Cadastro, situacao, perfis e permissoes dos usuarios")
@SecurityRequirement(name = "bearerAuth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UsuarioResource {

    @Inject
    private UsuarioService usuarioService;

    @Inject
    private AppSettings appSettings;

    @GET
    @RequerPermissao(modulo = Modulo.USUARIOS, operacao = Operacao.VISUALIZAR)
    @Auditar("Listar usuários")
    @Operation(summary = "Listar usuarios (paginado, filtros de nome/login, situacao e perfil)")
    public Response listar(@QueryParam("busca") String busca,
                           @QueryParam("ativo") String ativo,
                           @QueryParam("perfilId") Long perfilId,
                           @QueryParam("pagina") @DefaultValue("0") int pagina,
                           @QueryParam("tamanho") Integer tamanho) {
        return Response.ok(usuarioService.listar(busca, parseAtivo(ativo), perfilId, pagina,
                Paginacao.tamanhoValido(pagina, tamanho, appSettings))).build();
    }

    @GET
    @Path("/{id}")
    @RequerPermissao(modulo = Modulo.USUARIOS, operacao = Operacao.VISUALIZAR)
    @Auditar("Consultar usuário")
    @Operation(summary = "Consultar usuario por ID, com permissoes diretas e efetivas")
    public Response consultar(@PathParam("id") Long id, @Context SecurityContext sc) {
        return Response.ok(usuarioService.buscarPorId(id, JwtSecurityContext.usuarioDe(sc))).build();
    }

    @POST
    @RequerPermissao(modulo = Modulo.USUARIOS, operacao = Operacao.INCLUIR)
    @Auditar("Cadastrar usuário")
    @Operation(summary = "Cadastrar usuario", description = "So e possivel conceder permissoes que quem cadastra possui")
    public Response cadastrar(@NotNull @Valid UsuarioCadastroDTO dto, @Context SecurityContext sc) {
        return Response.status(Response.Status.CREATED)
                .entity(usuarioService.cadastrar(dto, JwtSecurityContext.usuarioDe(sc))).build();
    }

    @PUT
    @Path("/{id}")
    @RequerPermissao(modulo = Modulo.USUARIOS, operacao = Operacao.EDITAR)
    @Auditar("Editar usuário")
    @Operation(summary = "Alterar nome, perfis e permissoes diretas do usuario")
    public Response editar(@PathParam("id") Long id, @NotNull @Valid UsuarioEdicaoDTO dto, @Context SecurityContext sc) {
        return Response.ok(usuarioService.editar(id, dto, JwtSecurityContext.usuarioDe(sc))).build();
    }

    @DELETE
    @Path("/{id}")
    @RequerPermissao(modulo = Modulo.USUARIOS, operacao = Operacao.EXCLUIR)
    @Auditar("Desativar usuário")
    @Operation(summary = "Desativar usuario (exclusao logica)", description = "Encerra as sessoes abertas do usuario")
    public Response desativar(@PathParam("id") Long id, @Context SecurityContext sc) {
        usuarioService.desativar(id, JwtSecurityContext.usuarioDe(sc));
        return Response.noContent().build();
    }

    @POST
    @Path("/{id}/reativar")
    @RequerPermissao(modulo = Modulo.USUARIOS, operacao = Operacao.EDITAR)
    @Auditar("Reativar usuário")
    @Operation(summary = "Reativar usuario")
    public Response reativar(@PathParam("id") Long id, @Context SecurityContext sc) {
        return Response.ok(usuarioService.reativar(id, JwtSecurityContext.usuarioDe(sc))).build();
    }

    @POST
    @Path("/{id}/senha")
    @RequerPermissao(modulo = Modulo.USUARIOS, operacao = Operacao.EDITAR)
    @Auditar("Redefinir senha de usuário")
    @Operation(summary = "Redefinir a senha de outro usuario", description = "Encerra as sessoes abertas do usuario")
    public Response redefinirSenha(@PathParam("id") Long id, @NotNull @Valid NovaSenhaDTO dto,
                                   @Context SecurityContext sc) {
        usuarioService.redefinirSenha(id, dto.getNovaSenha(), JwtSecurityContext.usuarioDe(sc));
        return Response.noContent().build();
    }

    private static Boolean parseAtivo(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        if (!valor.equals("true") && !valor.equals("false")) {
            throw new RequisicaoInvalidaException("ativo deve ser true ou false");
        }
        return Boolean.valueOf(valor);
    }
}
