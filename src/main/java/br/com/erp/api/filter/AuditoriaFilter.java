package br.com.erp.api.filter;

import br.com.erp.api.audit.*;
import br.com.erp.api.config.AppSettings;
import br.com.erp.api.entity.RegistroAuditoria;
import br.com.erp.api.entity.RegistroAuditoria.OperacaoAuditada;
import br.com.erp.api.entity.RegistroAuditoria.Resultado;
import br.com.erp.api.security.JwtSecurityContext;
import br.com.erp.api.security.RequerPermissao;
import br.com.erp.api.security.UsuarioAutenticado;
import br.com.erp.api.service.AuditoriaService;

import javax.inject.Inject;
import javax.servlet.http.HttpServletRequest;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerResponseContext;
import javax.ws.rs.container.ContainerResponseFilter;
import javax.ws.rs.container.ResourceInfo;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MultivaluedMap;
import javax.ws.rs.ext.Provider;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.List;
import java.util.StringJoiner;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Registra automaticamente na auditoria o que cada endpoint fez. Atua na resposta, depois de encerrada a
 * transacao da operacao; por isso o registro reflete o resultado real (inclusive rollback no commit) e e
 * gravado em transacao propria. Nenhum erro daqui chega a quem fez a requisicao.
 *
 * Alteracoes, entradas, saidas, exportacoes e negacoes sao registradas uma a uma. Consultas sao
 * consolidadas: o mesmo usuario no mesmo endereco gera um registro por intervalo configurado.
 */
@Provider
public class AuditoriaFilter implements ContainerResponseFilter {

    private static final Logger LOGGER = Logger.getLogger(AuditoriaFilter.class.getName());

    /** Parametros de consulta uteis e sem dados pessoais (buscas por nome ou documento ficam de fora). */
    private static final List<String> PARAMETROS_REGISTRADOS =
            List.of("quantidade", "dataInicio", "dataFim", "status", "limite");

    @Context
    private ResourceInfo resourceInfo;

    @Context
    private HttpServletRequest requisicaoHttp;

    @Inject
    private AuditoriaService auditoriaService;

    @Inject
    private ContextoAuditoria contexto;

    @Inject
    private ConsolidadorRegistros consolidador;

    @Inject
    private EnderecoCliente enderecoCliente;

    @Inject
    private AppSettings appSettings;

    @Override
    public void filter(ContainerRequestContext requisicao, ContainerResponseContext resposta) {
        try {
            Method endpoint = resourceInfo.getResourceMethod();
            Auditar auditar = endpoint != null ? endpoint.getAnnotation(Auditar.class) : null;
            if (auditar != null && !"OPTIONS".equals(requisicao.getMethod())) {
                auditar(requisicao, resposta, endpoint, auditar);
            }
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Falha ao registrar auditoria de " + requisicao.getMethod() + " "
                    + requisicao.getUriInfo().getPath(), e);
        }
    }

    private void auditar(ContainerRequestContext requisicao, ContainerResponseContext resposta, Method endpoint,
                         Auditar auditar) {
        RequerPermissao[] exigidas = endpoint.getAnnotationsByType(RequerPermissao.class);
        String modulo = exigidas.length > 0 ? exigidas[0].modulo().name() : AuditoriaService.MODULO_AUTENTICACAO;
        OperacaoAuditada operacao = auditar.operacao().length > 0
                ? auditar.operacao()[0]
                : OperacaoAuditada.valueOf(exigidas[0].operacao().name());

        int status = resposta.getStatus();
        Resultado resultado = resultado(status, operacao);
        if (resultado == Resultado.SUCESSO && auditar.ignorarSucesso()) {
            return;
        }

        UsuarioAutenticado usuario = JwtSecurityContext.usuarioDe(requisicao.getSecurityContext());
        String caminho = "/api" + requisicao.getUriInfo().getPath();
        String ip = enderecoCliente.identificar(requisicaoHttp.getRemoteAddr(), requisicao.getHeaderString("X-Real-IP"));
        if (!registrarAgora(operacao, resultado, usuario, caminho, ip)) {
            return;
        }

        DescricaoRecurso recurso = DescricaoRecurso.de(resposta.getEntity());
        RegistroAuditoria registro = new RegistroAuditoria(Instant.now(), operacao, modulo, auditar.value(),
                resultado, status, requisicao.getMethod(), caminho, ip)
                .comRecurso(recurso.id() != null ? recurso.id() : idDaRota(requisicao),
                        contexto.getRecurso() != null ? contexto.getRecurso() : recurso.nome())
                .comDetalhes(detalhes(requisicao, resultado, recurso));
        if (usuario != null) {
            registro.comUsuario(usuario.getId(), usuario.getLogin());
        }
        auditoriaService.registrar(registro, contexto.getLoginInformado());
    }

    private static Resultado resultado(int status, OperacaoAuditada operacao) {
        if (status < 400) {
            return Resultado.SUCESSO;
        }
        boolean negado = status == 403 || (status == 401 && operacao != OperacaoAuditada.LOGIN);
        return negado ? Resultado.NEGADO : Resultado.FALHA;
    }

    private boolean registrarAgora(OperacaoAuditada operacao, Resultado resultado, UsuarioAutenticado usuario,
                                   String caminho, String ip) {
        long intervaloMs = appSettings.auditoriaIntervaloConsultasSegundos() * 1000;
        if (usuario == null && resultado == Resultado.NEGADO) {
            // sem autenticacao qualquer um poderia gerar registros a vontade: um por IP em cada intervalo
            return consolidador.registrarAgora("anonimo|" + ip, System.currentTimeMillis(), intervaloMs);
        }
        if (usuario != null && operacao == OperacaoAuditada.VISUALIZAR && resultado != Resultado.NEGADO) {
            return consolidador.registrarAgora(usuario.getId() + "|" + resultado + "|" + caminho,
                    System.currentTimeMillis(), intervaloMs);
        }
        return true;
    }

    private static String idDaRota(ContainerRequestContext requisicao) {
        MultivaluedMap<String, String> rota = requisicao.getUriInfo().getPathParameters();
        return rota.containsKey("id") ? rota.getFirst("id") : rota.getFirst("numero");
    }

    /** Alteracoes informadas pela regra de negocio, parametros e situacao final (ou motivo da recusa). */
    private String detalhes(ContainerRequestContext requisicao, Resultado resultado, DescricaoRecurso recurso) {
        StringJoiner texto = new StringJoiner("; ");
        MultivaluedMap<String, String> parametros = requisicao.getUriInfo().getQueryParameters();
        for (String nome : PARAMETROS_REGISTRADOS) {
            String valor = parametros.getFirst(nome);
            if (valor != null && !valor.isBlank()) {
                texto.add(nome + ": " + valor);
            }
        }
        if (resultado == Resultado.SUCESSO && !contexto.getDetalhes().isEmpty()) {
            texto.add(contexto.getDetalhes());
        }
        if (recurso.detalhes() != null) {
            texto.add(resultado == Resultado.SUCESSO ? recurso.detalhes() : "Motivo: " + recurso.detalhes());
        }
        return texto.toString();
    }
}
