package br.com.erp.api.controller;

import br.com.erp.api.audit.Auditar;
import br.com.erp.api.security.Modulo;
import br.com.erp.api.security.Operacao;
import br.com.erp.api.security.RequerPermissao;
import br.com.erp.api.entity.RegistroAuditoria.OperacaoAuditada;
import br.com.erp.api.dto.*;
import br.com.erp.api.exception.RequisicaoInvalidaException;
import br.com.erp.api.service.RelatorioService;
import br.com.erp.api.util.ExportadorRelatorioUtil;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import javax.inject.Inject;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import java.time.LocalDate;
import java.util.List;

@Path("/relatorios")
@Tag(name = "Relatorios", description = "Relatorios gerenciais do ciclo de vendas, com exportacao em PDF/Excel")
@SecurityRequirement(name = "bearerAuth")
@Produces(MediaType.APPLICATION_JSON)
public class RelatorioResource {

    @Inject
    private RelatorioService relatorioService;

    @GET
    @Path("/produtos-vendidos")
    @RequerPermissao(modulo = Modulo.RELATORIO_VENDAS, operacao = Operacao.VISUALIZAR)
    @Auditar("Relatório de produtos vendidos")
    @Operation(summary = "Produtos vendidos no periodo")
    public Response produtosVendidos(@QueryParam("dataInicio") String dataInicio,
                                      @QueryParam("dataFim") String dataFim) {
        return Response.ok(relatorioService.produtosVendidos(parseData(dataInicio, "dataInicio"),
                parseData(dataFim, "dataFim"))).build();
    }

    @GET
    @Path("/produtos-vendidos/excel")
    @Produces("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    @RequerPermissao(modulo = Modulo.RELATORIO_VENDAS, operacao = Operacao.VISUALIZAR)
    @Auditar(value = "Exportar produtos vendidos em Excel", operacao = OperacaoAuditada.EXPORTAR)
    @Operation(summary = "Exportar produtos vendidos em Excel (diferencial)")
    public Response produtosVendidosExcel(@QueryParam("dataInicio") String dataInicio,
                                           @QueryParam("dataFim") String dataFim) {
        List<ProdutoVendidoDTO> dados = relatorioService.produtosVendidos(
                parseData(dataInicio, "dataInicio"), parseData(dataFim, "dataFim"));
        List<String> colunas = List.of("Codigo", "Descricao", "Quantidade Vendida", "Total Vendido");
        List<List<String>> linhas = dados.stream()
                .map(d -> List.of(d.getCodigo(), d.getDescricao(),
                        String.valueOf(d.getQuantidadeVendida()), d.getTotalVendido().toString()))
                .toList();
        byte[] arquivo = ExportadorRelatorioUtil.gerarExcel("Produtos Vendidos", colunas, linhas);
        return Response.ok(arquivo)
                .header("Content-Disposition", "attachment; filename=produtos-vendidos.xlsx")
                .build();
    }

    @GET
    @Path("/produtos-vendidos/pdf")
    @Produces("application/pdf")
    @RequerPermissao(modulo = Modulo.RELATORIO_VENDAS, operacao = Operacao.VISUALIZAR)
    @Auditar(value = "Exportar produtos vendidos em PDF", operacao = OperacaoAuditada.EXPORTAR)
    @Operation(summary = "Exportar produtos vendidos em PDF (diferencial)")
    public Response produtosVendidosPdf(@QueryParam("dataInicio") String dataInicio,
                                         @QueryParam("dataFim") String dataFim) {
        List<ProdutoVendidoDTO> dados = relatorioService.produtosVendidos(
                parseData(dataInicio, "dataInicio"), parseData(dataFim, "dataFim"));
        List<String> colunas = List.of("Codigo", "Descricao", "Qtd Vendida", "Total Vendido");
        List<List<String>> linhas = dados.stream()
                .map(d -> List.of(d.getCodigo(), d.getDescricao(),
                        String.valueOf(d.getQuantidadeVendida()), d.getTotalVendido().toString()))
                .toList();
        byte[] arquivo = ExportadorRelatorioUtil.gerarPdf("Relatorio de Produtos Vendidos", colunas, linhas);
        return Response.ok(arquivo)
                .header("Content-Disposition", "attachment; filename=produtos-vendidos.pdf")
                .build();
    }

    @GET
    @Path("/clientes")
    @RequerPermissao(modulo = Modulo.RELATORIO_VENDAS, operacao = Operacao.VISUALIZAR)
    @Auditar("Relatório de top clientes")
    @Operation(summary = "Top clientes por valor comprado no periodo")
    public Response topClientes(@QueryParam("dataInicio") String dataInicio,
                                 @QueryParam("dataFim") String dataFim,
                                 @QueryParam("limite") Integer limite) {
        return Response.ok(relatorioService.topClientes(
                parseData(dataInicio, "dataInicio"), parseData(dataFim, "dataFim"), limite)).build();
    }

    @GET
    @Path("/top-clientes")
    @RequerPermissao(modulo = Modulo.RELATORIO_VENDAS, operacao = Operacao.VISUALIZAR)
    @Auditar("Relatório de top clientes")
    @Operation(summary = "Alias de /relatorios/clientes")
    public Response topClientesAlias(@QueryParam("dataInicio") String dataInicio,
                                      @QueryParam("dataFim") String dataFim,
                                      @QueryParam("limite") Integer limite) {
        return topClientes(dataInicio, dataFim, limite);
    }

    @GET
    @Path("/faturamento")
    @RequerPermissao(modulo = Modulo.RELATORIO_FINANCEIRO, operacao = Operacao.VISUALIZAR)
    @Auditar("Relatório de faturamento")
    @Operation(summary = "Faturamento total no periodo")
    public Response faturamento(@QueryParam("dataInicio") String dataInicio,
                                 @QueryParam("dataFim") String dataFim) {
        return Response.ok(relatorioService.faturamento(
                parseData(dataInicio, "dataInicio"), parseData(dataFim, "dataFim"))).build();
    }

    @GET
    @Path("/fluxo-caixa")
    @RequerPermissao(modulo = Modulo.RELATORIO_FINANCEIRO, operacao = Operacao.VISUALIZAR)
    @Auditar("Relatório de fluxo de caixa")
    @Operation(summary = "Fluxo de caixa (entradas, saidas e saldo) no periodo")
    public Response fluxoCaixa(@QueryParam("dataInicio") String dataInicio,
                                @QueryParam("dataFim") String dataFim) {
        return Response.ok(relatorioService.fluxoCaixa(
                parseData(dataInicio, "dataInicio"), parseData(dataFim, "dataFim"))).build();
    }

    @GET
    @Path("/fluxo-caixa/pdf")
    @Produces("application/pdf")
    @RequerPermissao(modulo = Modulo.RELATORIO_FINANCEIRO, operacao = Operacao.VISUALIZAR)
    @Auditar(value = "Exportar fluxo de caixa em PDF", operacao = OperacaoAuditada.EXPORTAR)
    @Operation(summary = "Exportar fluxo de caixa em PDF (diferencial)")
    public Response fluxoCaixaPdf(@QueryParam("dataInicio") String dataInicio,
                                   @QueryParam("dataFim") String dataFim) {
        FluxoCaixaDTO dados = relatorioService.fluxoCaixa(
                parseData(dataInicio, "dataInicio"), parseData(dataFim, "dataFim"));
        List<String> colunas = List.of("Periodo Inicio", "Periodo Fim", "Entradas", "Saidas", "Saldo");
        List<List<String>> linhas = List.of(List.of(
                dados.getPeriodoInicio().toString(), dados.getPeriodoFim().toString(),
                dados.getTotalEntradas().toString(), dados.getTotalSaidas().toString(), dados.getSaldo().toString()));
        byte[] arquivo = ExportadorRelatorioUtil.gerarPdf("Fluxo de Caixa", colunas, linhas);
        return Response.ok(arquivo)
                .header("Content-Disposition", "attachment; filename=fluxo-caixa.pdf")
                .build();
    }

    @GET
    @Path("/produtos-sem-estoque")
    @RequerPermissao(modulo = Modulo.RELATORIO_ESTOQUE, operacao = Operacao.VISUALIZAR)
    @Auditar("Relatório de produtos sem estoque")
    @Operation(summary = "Produtos sem estoque ou no/abaixo do estoque minimo")
    public Response produtosSemEstoque() {
        return Response.ok(relatorioService.produtosSemEstoque()).build();
    }

    private LocalDate parseData(String valor, String nomeCampo) {
        if (valor == null || valor.isBlank()) {
            throw new RequisicaoInvalidaException("Parametro " + nomeCampo + " e obrigatorio (formato yyyy-MM-dd)");
        }
        try {
            return LocalDate.parse(valor);
        } catch (Exception e) {
            throw new RequisicaoInvalidaException("Parametro " + nomeCampo + " deve estar no formato yyyy-MM-dd");
        }
    }
}
