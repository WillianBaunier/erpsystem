package br.com.erp.api.controller;

import br.com.erp.api.config.AppSettings;
import br.com.erp.api.dto.PaginaRespostaDTO;
import br.com.erp.api.dto.ProdutoDTO;
import br.com.erp.api.exception.RequisicaoInvalidaException;
import br.com.erp.api.service.ProdutoService;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import javax.annotation.security.RolesAllowed;
import javax.inject.Inject;
import javax.validation.Valid;
import javax.ws.rs.*;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.HttpHeaders;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import java.io.InputStream;

@Path("/produtos")
@Tag(name = "Produtos", description = "Cadastro, edicao, consulta e controle de estoque de produtos")
@SecurityRequirement(name = "bearerAuth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ProdutoResource {

    @Inject
    private ProdutoService produtoService;

    @Inject
    private AppSettings appSettings;

    @POST
    @RolesAllowed("ADMINISTRADOR")
    @Operation(summary = "Cadastrar produto")
    public Response cadastrar(@Valid ProdutoDTO dto) {
        ProdutoDTO criado = produtoService.cadastrar(dto);
        return Response.status(Response.Status.CREATED).entity(criado).build();
    }

    @PUT
    @Path("/{id}")
    @RolesAllowed("ADMINISTRADOR")
    @Operation(summary = "Editar produto")
    public Response editar(@PathParam("id") Long id, @Valid ProdutoDTO dto) {
        return Response.ok(produtoService.editar(id, dto)).build();
    }

    @GET
    @Path("/{id}")
    @RolesAllowed({"ADMINISTRADOR", "VENDEDOR", "FINANCEIRO"})
    @Operation(summary = "Consultar produto por ID")
    public Response consultar(@PathParam("id") Long id) {
        return Response.ok(produtoService.consultar(id)).build();
    }

    @GET
    @RolesAllowed({"ADMINISTRADOR", "VENDEDOR", "FINANCEIRO"})
    @Operation(summary = "Listar produtos (paginado, filtros de categoria/ativo)")
    public Response listar(@QueryParam("categoria") String categoria,
                            @QueryParam("ativo") Boolean ativo,
                            @QueryParam("pagina") @DefaultValue("0") int pagina,
                            @QueryParam("tamanho") Integer tamanho) {
        PaginaRespostaDTO<ProdutoDTO> resultado =
                produtoService.listarPaginado(categoria, ativo, pagina, tamanhoValido(tamanho));
        return Response.ok(resultado).build();
    }

    @POST
    @Path("/{id}/entrada")
    @RolesAllowed("ADMINISTRADOR")
    @Operation(summary = "Registrar entrada de estoque (compra/reposicao)")
    public Response entradaEstoque(@PathParam("id") Long id, @QueryParam("quantidade") Integer quantidade) {
        if (quantidade == null) {
            throw new RequisicaoInvalidaException("Parametro 'quantidade' e obrigatorio");
        }
        return Response.ok(produtoService.registrarEntradaEstoque(id, quantidade)).build();
    }

    @POST
    @Path("/{id}/saida")
    @RolesAllowed("ADMINISTRADOR")
    @Operation(summary = "Registrar saida manual de estoque (perda/ajuste)")
    public Response saidaEstoque(@PathParam("id") Long id, @QueryParam("quantidade") Integer quantidade) {
        if (quantidade == null) {
            throw new RequisicaoInvalidaException("Parametro 'quantidade' e obrigatorio");
        }
        return Response.ok(produtoService.registrarSaidaEstoque(id, quantidade)).build();
    }

    /**
     * Diferencial: upload de imagem do produto. Recebe o binario bruto da
     * imagem no corpo da requisicao (Content-Type: image/*), com o nome do
     * arquivo original informado via query param "nomeArquivo" - evita
     * depender de um parser multipart especifico de implementacao.
     *
     * Exemplo: curl -X POST -H "Content-Type: image/png" \
     *   --data-binary @foto.png \
     *   ".../api/produtos/1/imagem?nomeArquivo=foto.png"
     */
    @POST
    @Path("/{id}/imagem")
    @RolesAllowed("ADMINISTRADOR")
    @Consumes({"image/png", "image/jpeg", "image/webp", MediaType.APPLICATION_OCTET_STREAM})
    @Operation(summary = "Upload de imagem do produto (diferencial)")
    public Response enviarImagem(@PathParam("id") Long id,
                                  @Parameter(description = "Nome original do arquivo, usado para preservar a extensao")
                                  @QueryParam("nomeArquivo") String nomeArquivo,
                                  @Context HttpHeaders headers,
                                  InputStream corpo) {
        long tamanho = headers.getLength() > 0 ? headers.getLength() : -1;
        ProdutoDTO atualizado = produtoService.enviarImagem(id, corpo, nomeArquivo, tamanho);
        return Response.ok(atualizado).build();
    }

    private int tamanhoValido(Integer tamanho) {
        if (tamanho == null) {
            return appSettings.tamanhoPaginaPadrao();
        }
        return Math.min(tamanho, appSettings.tamanhoPaginaMaximo());
    }
}
