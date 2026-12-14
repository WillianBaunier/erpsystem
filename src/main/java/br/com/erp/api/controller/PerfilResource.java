package br.com.erp.api.controller;

import br.com.erp.api.audit.Auditar;
import br.com.erp.api.dto.PerfilDTO;
import br.com.erp.api.security.JwtSecurityContext;
import br.com.erp.api.security.Modulo;
import br.com.erp.api.security.Operacao;
import br.com.erp.api.security.RequerPermissao;
import br.com.erp.api.service.PerfilService;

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

/** A lista e o catalogo tambem servem ao cadastro de usuarios, e por isso aceitam as permissoes dele. */
@Path("/perfis")
@Tag(name = "Perfis", description = "Perfis de acesso e suas permissoes por modulo e operacao")
@SecurityRequirement(name = "bearerAuth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PerfilResource {

    @Inject
    private PerfilService perfilService;

    @GET
    @RequerPermissao(modulo = Modulo.PERFIS, operacao = Operacao.VISUALIZAR)
    @RequerPermissao(modulo = Modulo.USUARIOS, operacao = Operacao.VISUALIZAR)
    @RequerPermissao(modulo = Modulo.USUARIOS, operacao = Operacao.INCLUIR)
    @RequerPermissao(modulo = Modulo.USUARIOS, operacao = Operacao.EDITAR)
    @Auditar("Listar perfis")
    @Operation(summary = "Listar perfis com suas permissoes")
    public Response listar(@Context SecurityContext sc) {
        return Response.ok(perfilService.listar(JwtSecurityContext.usuarioDe(sc))).build();
    }

    @GET
    @Path("/catalogo")
    @RequerPermissao(modulo = Modulo.PERFIS, operacao = Operacao.VISUALIZAR)
    @RequerPermissao(modulo = Modulo.USUARIOS, operacao = Operacao.VISUALIZAR)
    @RequerPermissao(modulo = Modulo.USUARIOS, operacao = Operacao.INCLUIR)
    @RequerPermissao(modulo = Modulo.USUARIOS, operacao = Operacao.EDITAR)
    @Auditar(value = "Consultar catálogo de permissões", ignorarSucesso = true)
    @Operation(summary = "Modulos existentes e as operacoes controladas em cada um")
    public Response catalogo() {
        return Response.ok(perfilService.catalogo()).build();
    }

    @GET
    @Path("/{id}")
    @RequerPermissao(modulo = Modulo.PERFIS, operacao = Operacao.VISUALIZAR)
    @Auditar("Consultar perfil")
    @Operation(summary = "Consultar perfil por ID")
    public Response consultar(@PathParam("id") Long id, @Context SecurityContext sc) {
        return Response.ok(perfilService.buscarPorId(id, JwtSecurityContext.usuarioDe(sc))).build();
    }

    @POST
    @RequerPermissao(modulo = Modulo.PERFIS, operacao = Operacao.INCLUIR)
    @Auditar("Cadastrar perfil")
    @Operation(summary = "Cadastrar perfil", description = "So e possivel conceder permissoes que quem cadastra possui")
    public Response cadastrar(@NotNull @Valid PerfilDTO dto, @Context SecurityContext sc) {
        return Response.status(Response.Status.CREATED)
                .entity(perfilService.cadastrar(dto, JwtSecurityContext.usuarioDe(sc))).build();
    }

    @PUT
    @Path("/{id}")
    @RequerPermissao(modulo = Modulo.PERFIS, operacao = Operacao.EDITAR)
    @Auditar("Editar perfil")
    @Operation(summary = "Alterar perfil", description = "Vale imediatamente para os usuarios do perfil")
    public Response editar(@PathParam("id") Long id, @NotNull @Valid PerfilDTO dto, @Context SecurityContext sc) {
        return Response.ok(perfilService.editar(id, dto, JwtSecurityContext.usuarioDe(sc))).build();
    }

    @DELETE
    @Path("/{id}")
    @RequerPermissao(modulo = Modulo.PERFIS, operacao = Operacao.EXCLUIR)
    @Auditar("Excluir perfil")
    @Operation(summary = "Excluir perfil sem usuarios associados")
    public Response excluir(@PathParam("id") Long id, @Context SecurityContext sc) {
        perfilService.excluir(id, JwtSecurityContext.usuarioDe(sc));
        return Response.noContent().build();
    }
}
