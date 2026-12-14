package br.com.erp.api.util;

import br.com.erp.api.exception.RequisicaoInvalidaException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

/** Faixa de datas aceita na API: datas fora dela estouram os tipos do banco ou o calculo de periodos. */
public final class Datas {

    private static final int ANO_MINIMO = 1900;
    private static final int ANO_MAXIMO = 9999;

    private Datas() {
    }

    public static void exigirPlausivel(LocalDate data, String campo) {
        if (data.getYear() < ANO_MINIMO || data.getYear() > ANO_MAXIMO) {
            throw new RequisicaoInvalidaException(
                    campo + " deve estar entre os anos " + ANO_MINIMO + " e " + ANO_MAXIMO);
        }
    }

    /**
     * Instante com a data e a hora do fuso do servidor (variavel TZ), o mesmo usado nos demais campos
     * de data da API e nos agrupamentos por dia.
     */
    public static OffsetDateTime noFusoDoServidor(Instant instante) {
        return instante == null ? null : instante.atZone(ZoneId.systemDefault()).toOffsetDateTime();
    }

    /** Converte um parametro de consulta yyyy-MM-dd. */
    public static LocalDate converter(String valor, String campo) {
        try {
            LocalDate data = LocalDate.parse(valor);
            exigirPlausivel(data, campo);
            return data;
        } catch (DateTimeParseException e) {
            throw new RequisicaoInvalidaException("Parametro " + campo + " deve estar no formato yyyy-MM-dd");
        }
    }
}
