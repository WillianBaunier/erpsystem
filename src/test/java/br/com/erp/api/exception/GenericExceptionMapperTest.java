package br.com.erp.api.exception;

import org.junit.jupiter.api.Test;

import javax.json.bind.JsonbException;
import javax.persistence.OptimisticLockException;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class GenericExceptionMapperTest {

    @Test
    void jsonMalformadoViraRequisicaoInvalida() {
        assertEquals(400, GenericExceptionMapper.statusPara(new RuntimeException(new JsonbException("x"))));
    }

    @Test
    void conflitoDeVersaoOuUnicidadeViraConflito() {
        Exception commit = new Exception("rollback");
        commit.addSuppressed(new OptimisticLockException());

        assertEquals(409, GenericExceptionMapper.statusPara(commit));
        assertEquals(409, GenericExceptionMapper.statusPara(
                new RuntimeException(new SQLException("duplicado", "23505"))));
    }

    @Test
    void dadoRecusadoPeloBancoViraRequisicaoInvalida() {
        assertEquals(400, GenericExceptionMapper.statusPara(
                new RuntimeException(new SQLException("byte nulo", "22021"))));
    }

    @Test
    void parametroQueNaoConverteViraRequisicaoInvalida() {
        assertEquals(400, GenericExceptionMapper.statusWeb(404, new NumberFormatException()));
        assertEquals(404, GenericExceptionMapper.statusWeb(404, null));
    }

    @Test
    void demaisErrosContinuamInternos() {
        assertEquals(500, GenericExceptionMapper.statusPara(new IllegalStateException()));
        assertEquals(500, GenericExceptionMapper.statusPara(new SQLException("fk", "23503")));
    }
}
