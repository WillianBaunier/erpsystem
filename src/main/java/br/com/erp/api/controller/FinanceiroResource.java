package br.com.erp.api.controller;

import br.com.erp.api.audit.Auditar;
import br.com.erp.api.security.Modulo;
import br.com.erp.api.security.Operacao;
import br.com.erp.api.security.RequerPermissao;
import br.com.erp.api.config.AppSettings;
import br.com.erp.api.dto.FinanceiroDTO;
import br.com.erp.api.dto.PaginaRespostaDTO;
import br.com.erp.api.entity.Financeiro;
import br.com.erp.api.exception.RequisicaoInvalidaException;
import br.com.erp.api.util.Paginacao;
import br.com.erp.api.service.FinanceiroService;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import javax.inject.Inject;
import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

@Path("/financeiro")
@Tag(name = "Financeiro", description = "Contas a receber, contas a pagar e baixa de pagamentos")
@SecurityRequirement(name = "bearerAuth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class FinanceiroResource {

    @Inject
    private FinanceiroService financeiroService;

    @Inject
    private AppSettings appSettings;

    @GET
    @Path("/contas-receber")
    @RequerPermissao(modulo = Modulo.FINANCEIRO, operacao = Operacao.VISUALIZAR)
    @Auditar("Listar contas a receber")
    @Operation(summary = "Listar contas a receber (paginado, filtro opcional de status)")
    public Response listarContasReceber(@QueryParam("status") String status,
                                         @QueryParam("pagina") @DefaultValue("0") int pagina,
                                         @QueryParam("tamanho") Integer tamanho) {
        PaginaRespostaDTO<FinanceiroDTO> resultado = financeiroService.listarContasReceber(
                parseStatus(status), pagina, Paginacao.tamanhoValido(pagina, tamanho, appSettings));
        return Response.ok(resultado).build();
    }

    @GET
    @Path("/contas-pagar")
    @RequerPermissao(modulo = Modulo.FINANCEIRO, operacao = Operacao.VISUALIZAR)
    @Auditar("Listar contas a pagar")
    @Operation(summary = "Listar contas a pagar (paginado, filtro opcional de status)")
    public Response listarContasPagar(@QueryParam("status") String status,
                                       @QueryParam("pagina") @DefaultValue("0") int pagina,
                                       @QueryParam("tamanho") Integer tamanho) {
        PaginaRespostaDTO<FinanceiroDTO> resultado = financeiroService.listarContasPagar(
                parseStatus(status), pagina, Paginacao.tamanhoValido(pagina, tamanho, appSettings));
        return Response.ok(resultado).build();
    }

    @POST
    @Path("/contas-pagar")
    @RequerPermissao(modulo = Modulo.FINANCEIRO, operacao = Operacao.INCLUIR)
    @Auditar("Cadastrar conta a pagar")
    @Operation(summary = "Cadastrar conta a pagar (fornecedor)")
    public Response cadastrarContaPagar(@NotNull @Valid FinanceiroDTO dto) {
        FinanceiroDTO criado = financeiroService.cadastrarContaPagar(dto);
        return Response.status(Response.Status.CREATED).entity(criado).build();
    }

    @GET
    @Path("/{id}")
    @RequerPermissao(modulo = Modulo.FINANCEIRO, operacao = Operacao.VISUALIZAR)
    @Auditar("Consultar lançamento financeiro")
    @Operation(summary = "Consultar lancamento financeiro por ID")
    public Response consultar(@PathParam("id") Long id) {
        return Response.ok(financeiroService.buscarPorId(id)).build();
    }

    @POST
    @Path("/{id}/pagar")
    @RequerPermissao(modulo = Modulo.FINANCEIRO, operacao = Operacao.EDITAR)
    @Auditar("Registrar pagamento ou recebimento")
    @Operation(summary = "Dar baixa (registrar pagamento/recebimento) em um lancamento financeiro")
    public Response pagar(@PathParam("id") Long id) {
        return Response.ok(financeiroService.darBaixa(id)).build();
    }

    private Financeiro.StatusFinanceiro parseStatus(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            return Financeiro.StatusFinanceiro.valueOf(valor.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new RequisicaoInvalidaException("status deve ser PENDENTE, PAGO, ATRASADO ou CANCELADO");
        }
    }
}
