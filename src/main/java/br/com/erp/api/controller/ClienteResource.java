package br.com.erp.api.controller;

import br.com.erp.api.config.AppSettings;
import br.com.erp.api.dto.ClienteDTO;
import br.com.erp.api.dto.HistoricoClienteDTO;
import br.com.erp.api.dto.PaginaRespostaDTO;
import br.com.erp.api.entity.Cliente;
import br.com.erp.api.exception.RequisicaoInvalidaException;
import br.com.erp.api.service.ClienteService;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import javax.annotation.security.RolesAllowed;
import javax.inject.Inject;
import javax.validation.Valid;
import javax.ws.rs.*;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.SecurityContext;

import java.util.List;

@Path("/clientes")
@Tag(name = "Clientes", description = "Cadastro, alteracao, exclusao logica e consulta de clientes")
@SecurityRequirement(name = "bearerAuth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ClienteResource {

    @Inject
    private ClienteService clienteService;

    @Inject
    private AppSettings appSettings;

    @POST
    @RolesAllowed({"ADMINISTRADOR", "VENDEDOR"})
    @Operation(summary = "Cadastrar cliente")
    public Response cadastrar(@Valid ClienteDTO dto, @Context SecurityContext sc) {
        ClienteDTO criado = clienteService.cadastrar(dto, usuario(sc));
        return Response.status(Response.Status.CREATED).entity(criado).build();
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed({"ADMINISTRADOR", "VENDEDOR"})
    @Operation(summary = "Alterar cliente")
    public Response alterar(@PathParam("id") Long id, @Valid ClienteDTO dto, @Context SecurityContext sc) {
        return Response.ok(clienteService.alterar(id, dto, usuario(sc))).build();
    }

    @DELETE
    @Path("/{id}")
    @RolesAllowed("ADMINISTRADOR")
    @Operation(summary = "Excluir cliente (exclusao logica)")
    public Response excluir(@PathParam("id") Long id, @Context SecurityContext sc) {
        clienteService.excluirLogicamente(id, usuario(sc));
        return Response.noContent().build();
    }

    @GET
    @Path("/{id}")
    @RolesAllowed({"ADMINISTRADOR", "VENDEDOR", "FINANCEIRO"})
    @Operation(summary = "Consultar cliente por ID")
    public Response buscarPorId(@PathParam("id") Long id) {
        return Response.ok(clienteService.buscarPorId(id)).build();
    }

    @GET
    @Path("/buscar")
    @RolesAllowed({"ADMINISTRADOR", "VENDEDOR", "FINANCEIRO"})
    @Operation(summary = "Consultar clientes por nome (paginado)")
    public Response buscarPorNome(@QueryParam("nome") String nome,
                                   @QueryParam("pagina") @DefaultValue("0") int pagina,
                                   @QueryParam("tamanho") Integer tamanho) {
        if (nome == null || nome.isBlank()) {
            throw new RequisicaoInvalidaException("Parametro 'nome' e obrigatorio");
        }
        PaginaRespostaDTO<ClienteDTO> resultado = clienteService.buscarPorNome(nome, pagina, tamanhoValido(tamanho));
        return Response.ok(resultado).build();
    }

    @GET
    @RolesAllowed({"ADMINISTRADOR", "VENDEDOR", "FINANCEIRO"})
    @Operation(summary = "Listar clientes (paginado, com filtro opcional de status)")
    public Response listar(@QueryParam("status") String status,
                            @QueryParam("pagina") @DefaultValue("0") int pagina,
                            @QueryParam("tamanho") Integer tamanho) {
        Cliente.StatusCliente statusEnum = status != null && !status.isBlank()
                ? parseStatus(status) : null;
        PaginaRespostaDTO<ClienteDTO> resultado =
                clienteService.listarPaginado(statusEnum, pagina, tamanhoValido(tamanho));
        return Response.ok(resultado).build();
    }

    @GET
    @Path("/{id}/historico")
    @RolesAllowed("ADMINISTRADOR")
    @Operation(summary = "Historico de alteracoes do cliente (auditoria)")
    public Response historico(@PathParam("id") Long id) {
        List<HistoricoClienteDTO> historico = clienteService.buscarHistorico(id);
        return Response.ok(historico).build();
    }

    private Cliente.StatusCliente parseStatus(String valor) {
        try {
            return Cliente.StatusCliente.valueOf(valor.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RequisicaoInvalidaException("status deve ser ATIVO ou INATIVO");
        }
    }

    private int tamanhoValido(Integer tamanho) {
        if (tamanho == null) {
            return appSettings.tamanhoPaginaPadrao();
        }
        return Math.min(tamanho, appSettings.tamanhoPaginaMaximo());
    }

    private String usuario(SecurityContext sc) {
        return sc != null && sc.getUserPrincipal() != null ? sc.getUserPrincipal().getName() : "desconhecido";
    }
}
