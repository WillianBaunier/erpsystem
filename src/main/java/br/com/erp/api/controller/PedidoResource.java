package br.com.erp.api.controller;

import br.com.erp.api.config.AppSettings;
import br.com.erp.api.dto.ItemPedidoDTO;
import br.com.erp.api.dto.PaginaRespostaDTO;
import br.com.erp.api.dto.PedidoDTO;
import br.com.erp.api.entity.Pedido;
import br.com.erp.api.exception.RequisicaoInvalidaException;
import br.com.erp.api.service.PedidoService;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import javax.annotation.security.RolesAllowed;
import javax.inject.Inject;
import javax.validation.Valid;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

@Path("/pedidos")
@Tag(name = "Pedidos", description = "Criacao, itens, finalizacao e cancelamento de pedidos")
@SecurityRequirement(name = "bearerAuth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class PedidoResource {

    @Inject
    private PedidoService pedidoService;

    @Inject
    private AppSettings appSettings;

    @POST
    @RolesAllowed({"ADMINISTRADOR", "VENDEDOR"})
    @Operation(summary = "Criar pedido", description = "Cria um pedido em status ABERTO para um cliente ativo, opcionalmente ja com itens")
    public Response criar(@Valid PedidoDTO dto) {
        PedidoDTO criado = pedidoService.criar(dto);
        return Response.status(Response.Status.CREATED).entity(criado).build();
    }

    @POST
    @Path("/{numero}/itens")
    @RolesAllowed({"ADMINISTRADOR", "VENDEDOR"})
    @Operation(summary = "Adicionar item ao pedido")
    public Response adicionarItem(@PathParam("numero") Long numero, @Valid ItemPedidoDTO item) {
        return Response.ok(pedidoService.adicionarItem(numero, item)).build();
    }

    @DELETE
    @Path("/{numero}/itens/{itemId}")
    @RolesAllowed({"ADMINISTRADOR", "VENDEDOR"})
    @Operation(summary = "Remover item do pedido")
    public Response removerItem(@PathParam("numero") Long numero, @PathParam("itemId") Long itemId) {
        return Response.ok(pedidoService.removerItem(numero, itemId)).build();
    }

    @POST
    @Path("/{numero}/finalizar")
    @RolesAllowed({"ADMINISTRADOR", "VENDEDOR"})
    @Operation(summary = "Finalizar pedido",
            description = "Da baixa no estoque, gera o lancamento financeiro (conta a receber) e atualiza o status para FINALIZADO")
    public Response finalizar(@PathParam("numero") Long numero) {
        return Response.ok(pedidoService.finalizar(numero)).build();
    }

    @POST
    @Path("/{numero}/cancelar")
    @RolesAllowed({"ADMINISTRADOR", "VENDEDOR"})
    @Operation(summary = "Cancelar pedido (somente enquanto ABERTO)")
    public Response cancelar(@PathParam("numero") Long numero) {
        return Response.ok(pedidoService.cancelar(numero)).build();
    }

    @GET
    @Path("/{numero}")
    @RolesAllowed({"ADMINISTRADOR", "VENDEDOR", "FINANCEIRO"})
    @Operation(summary = "Consultar pedido por numero")
    public Response consultar(@PathParam("numero") Long numero) {
        return Response.ok(pedidoService.consultar(numero)).build();
    }

    @GET
    @RolesAllowed({"ADMINISTRADOR", "VENDEDOR", "FINANCEIRO"})
    @Operation(summary = "Listar pedidos (paginado, filtros de cliente/status)")
    public Response listar(@QueryParam("clienteId") Long clienteId,
                            @QueryParam("status") String status,
                            @QueryParam("pagina") @DefaultValue("0") int pagina,
                            @QueryParam("tamanho") Integer tamanho) {
        Pedido.StatusPedido statusEnum = status != null && !status.isBlank() ? parseStatus(status) : null;
        PaginaRespostaDTO<PedidoDTO> resultado =
                pedidoService.listarPaginado(clienteId, statusEnum, pagina, tamanhoValido(tamanho));
        return Response.ok(resultado).build();
    }

    private Pedido.StatusPedido parseStatus(String valor) {
        try {
            return Pedido.StatusPedido.valueOf(valor.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RequisicaoInvalidaException("status deve ser ABERTO, FINALIZADO ou CANCELADO");
        }
    }

    private int tamanhoValido(Integer tamanho) {
        if (tamanho == null) {
            return appSettings.tamanhoPaginaPadrao();
        }
        return Math.min(tamanho, appSettings.tamanhoPaginaMaximo());
    }
}
