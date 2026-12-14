package br.com.erp.api.controller;

import br.com.erp.api.audit.Auditar;
import br.com.erp.api.config.AppSettings;
import br.com.erp.api.entity.RegistroAuditoria.OperacaoAuditada;
import br.com.erp.api.entity.RegistroAuditoria.Resultado;
import br.com.erp.api.exception.RequisicaoInvalidaException;
import br.com.erp.api.repository.FiltroAuditoria;
import br.com.erp.api.security.Modulo;
import br.com.erp.api.security.Operacao;
import br.com.erp.api.security.RequerPermissao;
import br.com.erp.api.service.AuditoriaService;
import br.com.erp.api.util.Datas;
import br.com.erp.api.util.Paginacao;
import br.com.erp.api.util.Periodo;

import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import javax.inject.Inject;
import javax.ws.rs.DefaultValue;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

import java.time.LocalDate;
import java.time.ZoneId;

/** Somente consulta: os registros sao gerados pelo servidor e nao podem ser alterados. */
@Path("/auditoria")
@Tag(name = "Auditoria", description = "Consulta da trilha de auditoria (somente leitura)")
@SecurityRequirement(name = "bearerAuth")
@Produces(MediaType.APPLICATION_JSON)
public class AuditoriaResource {

    @Inject
    private AuditoriaService auditoriaService;

    @Inject
    private AppSettings appSettings;

    @GET
    @RequerPermissao(modulo = Modulo.AUDITORIA, operacao = Operacao.VISUALIZAR)
    @Auditar(value = "Listar registros de auditoria", ignorarSucesso = true)
    @Operation(summary = "Listar registros (paginado, mais recentes primeiro)",
            description = "Filtros opcionais: usuario (trecho do login), dataInicio, dataFim, operacao, modulo, resultado")
    public Response listar(@QueryParam("usuario") String usuario,
                           @QueryParam("dataInicio") String dataInicio,
                           @QueryParam("dataFim") String dataFim,
                           @QueryParam("operacao") String operacao,
                           @QueryParam("modulo") String modulo,
                           @QueryParam("resultado") String resultado,
                           @QueryParam("pagina") @DefaultValue("0") int pagina,
                           @QueryParam("tamanho") Integer tamanho) {
        LocalDate inicio = vazio(dataInicio) ? null : Datas.converter(dataInicio, "dataInicio");
        LocalDate fim = vazio(dataFim) ? null : Datas.converter(dataFim, "dataFim");
        if (inicio != null && fim != null && fim.isBefore(inicio)) {
            throw new RequisicaoInvalidaException("dataFim nao pode ser anterior a dataInicio");
        }
        ZoneId fuso = ZoneId.systemDefault();
        FiltroAuditoria filtro = new FiltroAuditoria(usuario,
                inicio == null ? null : inicio.atStartOfDay(fuso).toInstant(),
                fim == null ? null : fim.plusDays(1).atStartOfDay(fuso).toInstant(),
                converter(OperacaoAuditada.class, operacao, "operacao"), moduloValido(modulo),
                converter(Resultado.class, resultado, "resultado"));
        return Response.ok(auditoriaService.listar(filtro, pagina,
                Paginacao.tamanhoValido(pagina, tamanho, appSettings))).build();
    }

    @GET
    @Path("/indicadores")
    @RequerPermissao(modulo = Modulo.AUDITORIA, operacao = Operacao.VISUALIZAR)
    @Auditar(value = "Consultar indicadores de auditoria", ignorarSucesso = true)
    @Operation(summary = "Totais por resultado, operacao, modulo, usuario e dia",
            description = "Aceita os mesmos filtros da listagem. Sem datas, considera os ultimos 30 dias (maximo 366).")
    public Response indicadores(@QueryParam("usuario") String usuario,
                                @QueryParam("dataInicio") String dataInicio,
                                @QueryParam("dataFim") String dataFim,
                                @QueryParam("operacao") String operacao,
                                @QueryParam("modulo") String modulo,
                                @QueryParam("resultado") String resultado) {
        FiltroAuditoria filtro = new FiltroAuditoria(usuario, null, null,
                converter(OperacaoAuditada.class, operacao, "operacao"), moduloValido(modulo),
                converter(Resultado.class, resultado, "resultado"));
        return Response.ok(auditoriaService.indicadores(Periodo.de(dataInicio, dataFim), filtro)).build();
    }

    @GET
    @Path("/{id}")
    @RequerPermissao(modulo = Modulo.AUDITORIA, operacao = Operacao.VISUALIZAR)
    @Auditar(value = "Consultar registro de auditoria", ignorarSucesso = true)
    @Operation(summary = "Consultar registro por ID")
    public Response consultar(@PathParam("id") Long id) {
        return Response.ok(auditoriaService.buscarPorId(id)).build();
    }

    private static String moduloValido(String valor) {
        if (vazio(valor)) {
            return null;
        }
        return AuditoriaService.MODULO_AUTENTICACAO.equals(valor)
                ? valor
                : converter(Modulo.class, valor, "modulo").name();
    }

    private static <E extends Enum<E>> E converter(Class<E> tipo, String valor, String campo) {
        if (vazio(valor)) {
            return null;
        }
        try {
            return Enum.valueOf(tipo, valor);
        } catch (IllegalArgumentException e) {
            throw new RequisicaoInvalidaException("Parametro " + campo + " invalido");
        }
    }

    private static boolean vazio(String valor) {
        return valor == null || valor.isBlank();
    }
}
