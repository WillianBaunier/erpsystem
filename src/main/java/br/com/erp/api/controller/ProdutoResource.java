package br.com.erp.api.controller;

import br.com.erp.api.audit.Auditar;
import br.com.erp.api.security.Modulo;
import br.com.erp.api.security.Operacao;
import br.com.erp.api.security.RequerPermissao;
import br.com.erp.api.config.AppSettings;
import br.com.erp.api.dto.PaginaRespostaDTO;
import br.com.erp.api.dto.ProdutoDTO;
import br.com.erp.api.exception.RequisicaoInvalidaException;
import br.com.erp.api.util.Paginacao;
import br.com.erp.api.service.ProdutoService;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import javax.inject.Inject;
import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.validation.groups.ConvertGroup;
import javax.validation.groups.Default;
import javax.ws.rs.*;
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
    @RequerPermissao(modulo = Modulo.PRODUTOS, operacao = Operacao.INCLUIR)
    @Auditar("Cadastrar produto")
    @Operation(summary = "Cadastrar produto")
    public Response cadastrar(@NotNull @Valid
                              @ConvertGroup(from = Default.class, to = ProdutoDTO.Cadastro.class) ProdutoDTO dto) {
        ProdutoDTO criado = produtoService.cadastrar(dto);
        return Response.status(Response.Status.CREATED).entity(criado).build();
    }

    @PUT
    @Path("/{id}")
    @RequerPermissao(modulo = Modulo.PRODUTOS, operacao = Operacao.EDITAR)
    @Auditar("Editar produto")
    @Operation(summary = "Editar produto")
    public Response editar(@PathParam("id") Long id, @NotNull @Valid ProdutoDTO dto) {
        return Response.ok(produtoService.editar(id, dto)).build();
    }

    @GET
    @Path("/{id}")
    @RequerPermissao(modulo = Modulo.PRODUTOS, operacao = Operacao.VISUALIZAR)
    @Auditar("Consultar produto")
    @Operation(summary = "Consultar produto por ID")
    public Response consultar(@PathParam("id") Long id) {
        return Response.ok(produtoService.consultar(id)).build();
    }

    @GET
    @RequerPermissao(modulo = Modulo.PRODUTOS, operacao = Operacao.VISUALIZAR)
    @Auditar("Listar produtos")
    @Operation(summary = "Listar produtos (paginado, filtros de categoria/ativo e busca por codigo ou descricao)")
    public Response listar(@QueryParam("categoria") String categoria,
                            @QueryParam("ativo") Boolean ativo,
                            @QueryParam("busca") String busca,
                            @QueryParam("pagina") @DefaultValue("0") int pagina,
                            @QueryParam("tamanho") Integer tamanho) {
        PaginaRespostaDTO<ProdutoDTO> resultado =
                produtoService.listarPaginado(categoria, ativo, busca, pagina, Paginacao.tamanhoValido(pagina, tamanho, appSettings));
        return Response.ok(resultado).build();
    }

    @POST
    @Path("/{id}/entrada")
    @RequerPermissao(modulo = Modulo.PRODUTOS, operacao = Operacao.EDITAR)
    @Auditar("Registrar entrada de estoque")
    @Operation(summary = "Registrar entrada de estoque (compra/reposicao)")
    public Response entradaEstoque(@PathParam("id") Long id, @QueryParam("quantidade") Integer quantidade) {
        if (quantidade == null) {
            throw new RequisicaoInvalidaException("Parametro 'quantidade' e obrigatorio");
        }
        return Response.ok(produtoService.registrarEntradaEstoque(id, quantidade)).build();
    }

    @POST
    @Path("/{id}/saida")
    @RequerPermissao(modulo = Modulo.PRODUTOS, operacao = Operacao.EDITAR)
    @Auditar("Registrar saída de estoque")
    @Operation(summary = "Registrar saida manual de estoque (perda/ajuste)")
    public Response saidaEstoque(@PathParam("id") Long id, @QueryParam("quantidade") Integer quantidade) {
        if (quantidade == null) {
            throw new RequisicaoInvalidaException("Parametro 'quantidade' e obrigatorio");
        }
        return Response.ok(produtoService.registrarSaidaEstoque(id, quantidade)).build();
    }

    @GET
    @Path("/{id}/imagem")
    @Produces({"image/png", "image/jpeg", "image/webp", MediaType.APPLICATION_JSON})
    @RequerPermissao(modulo = Modulo.PRODUTOS, operacao = Operacao.VISUALIZAR)
    @Auditar(value = "Baixar imagem do produto", ignorarSucesso = true)
    @Operation(summary = "Baixar imagem do produto")
    public Response baixarImagem(@PathParam("id") Long id) {
        java.nio.file.Path arquivo = produtoService.localizarImagem(id);
        String nome = arquivo.getFileName().toString();
        String tipo = nome.endsWith(".png") ? "image/png" : nome.endsWith(".webp") ? "image/webp" : "image/jpeg";
        return Response.ok(arquivo.toFile(), tipo).build();
    }

    /**
     * Diferencial: upload de imagem do produto. Recebe o binario bruto da
     * imagem no corpo da requisicao (Content-Type: image/*) - evita depender
     * de um parser multipart especifico de implementacao. O tipo do arquivo e
     * identificado pelo conteudo.
     *
     * Exemplo: curl -X POST -H "Content-Type: image/png" \
     *   --data-binary @foto.png \
     *   ".../api/produtos/1/imagem"
     */
    @POST
    @Path("/{id}/imagem")
    @Consumes({"image/png", "image/jpeg", "image/webp", MediaType.APPLICATION_OCTET_STREAM})
    @RequerPermissao(modulo = Modulo.PRODUTOS, operacao = Operacao.EDITAR)
    @Auditar("Enviar imagem do produto")
    @Operation(summary = "Upload de imagem do produto (diferencial)")
    public Response enviarImagem(@PathParam("id") Long id, InputStream corpo) {
        return Response.ok(produtoService.enviarImagem(id, corpo)).build();
    }
}
