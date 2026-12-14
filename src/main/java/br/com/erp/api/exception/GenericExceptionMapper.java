package br.com.erp.api.exception;

import br.com.erp.api.dto.ErroDTO;

import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import javax.json.JsonException;
import javax.json.bind.JsonbException;
import javax.persistence.OptimisticLockException;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import java.util.logging.Level;
import java.util.logging.Logger;

/** Ultima linha de defesa: nunca expoe stacktrace ao cliente. */
@Provider
public class GenericExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOGGER = Logger.getLogger(GenericExceptionMapper.class.getName());

    /** SQLState do PostgreSQL para unique_violation. */
    private static final String VIOLACAO_UNICIDADE = "23505";

    @Context
    private UriInfo uriInfo;

    @Override
    public Response toResponse(Throwable exception) {
        if (exception instanceof WebApplicationException wae) {
            // a mensagem original cita classes e detalhes do RESTEasy: nao vai para o cliente
            int status = statusWeb(wae.getResponse().getStatus(), wae.getCause());
            ErroDTO erro = new ErroDTO(status, "Erro", mensagemWeb(status), caminho());
            return Response.status(status).entity(erro).type(MediaType.APPLICATION_JSON).build();
        }
        int statusConhecido = statusPara(exception);
        if (statusConhecido != 500) {
            LOGGER.log(Level.FINE, "Requisicao rejeitada", exception);
            ErroDTO erro = statusConhecido == 400
                    ? new ErroDTO(400, "Requisicao invalida",
                            "Corpo ou valor da requisicao invalido (formato, faixa ou caracteres)", caminho())
                    : new ErroDTO(409, "Conflito",
                            "O registro ja existe ou foi alterado por outra operacao. Consulte e tente novamente.",
                            caminho());
            return Response.status(statusConhecido).entity(erro).type(MediaType.APPLICATION_JSON).build();
        }
        LOGGER.log(Level.SEVERE, "Erro interno nao tratado na API", exception);
        ErroDTO erro = new ErroDTO(500, "Erro interno",
                "Ocorreu um erro interno ao processar a requisicao.", caminho());
        return Response.status(500).entity(erro).type(MediaType.APPLICATION_JSON).build();
    }

    /** O JAX-RS responde 404 quando um parametro de rota ou de consulta nao converte: aqui vira 400. */
    static int statusWeb(int status, Throwable causa) {
        return status == 404 && causa instanceof IllegalArgumentException ? 400 : status;
    }

    private static String mensagemWeb(int status) {
        return switch (status) {
            case 400 -> "Parametro ou corpo da requisicao invalido";
            case 404 -> "Recurso nao encontrado";
            case 405 -> "Metodo nao permitido para este recurso";
            case 406 -> "Formato de resposta nao suportado";
            case 415 -> "Content-Type nao suportado";
            default -> "Nao foi possivel processar a requisicao";
        };
    }

    /**
     * Classifica excecoes de infraestrutura que chegam embrulhadas (pelo provedor JSON ou pelo
     * commit da transacao): JSON malformado ou dado que o banco nao aceita (400) e conflito de concorrencia ou unicidade (409).
     */
    static int statusPara(Throwable exception) {
        Deque<Throwable> pendentes = new ArrayDeque<>();
        Set<Throwable> vistas = new HashSet<>();
        pendentes.add(exception);
        while (!pendentes.isEmpty()) {
            Throwable atual = pendentes.poll();
            if (!vistas.add(atual)) {
                continue;
            }
            // classe 22 do SQLState: "data exception" (estouro numerico, data fora da faixa, byte nulo...)
            if (atual instanceof JsonbException || atual instanceof JsonException
                    || (atual instanceof SQLException dado && dado.getSQLState() != null
                            && dado.getSQLState().startsWith("22"))) {
                return 400;
            }
            if (atual instanceof OptimisticLockException
                    || (atual instanceof SQLException sql && VIOLACAO_UNICIDADE.equals(sql.getSQLState()))) {
                return 409;
            }
            if (atual.getCause() != null) {
                pendentes.add(atual.getCause());
            }
            Collections.addAll(pendentes, atual.getSuppressed());
        }
        return 500;
    }

    private String caminho() {
        return uriInfo != null ? uriInfo.getPath() : null;
    }
}
