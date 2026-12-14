package br.com.erp.api.controller;

import br.com.erp.api.audit.Auditar;
import br.com.erp.api.security.JwtSecurityContext;
import br.com.erp.api.security.Modulo;
import br.com.erp.api.security.Operacao;
import br.com.erp.api.security.RequerPermissao;
import br.com.erp.api.service.DashboardService;
import br.com.erp.api.util.Periodo;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.SecurityContext;

@Path("/dashboard")
@Tag(name = "Dashboard", description = "Indicadores gerais de utilizacao do sistema")
@SecurityRequirement(name = "bearerAuth")
@Produces(MediaType.APPLICATION_JSON)
public class DashboardResource {

    @Inject
    private DashboardService dashboardService;

    @GET
    @RequerPermissao(modulo = Modulo.DASHBOARD, operacao = Operacao.VISUALIZAR)
    @Auditar(value = "Consultar dashboard", ignorarSucesso = true)
    @Operation(summary = "Usuarios, operacoes, uso por modulo e por dia e numeros do negocio",
            description = "Sem datas, considera os ultimos 30 dias (maximo 366)")
    public Response resumo(@QueryParam("dataInicio") String dataInicio, @QueryParam("dataFim") String dataFim,
                           @Context SecurityContext sc) {
        return Response.ok(dashboardService.resumir(Periodo.de(dataInicio, dataFim),
                JwtSecurityContext.usuarioDe(sc))).build();
    }
}
