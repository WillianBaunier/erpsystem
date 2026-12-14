package br.com.erp.api.util;

import br.com.erp.api.config.AppSettings;
import br.com.erp.api.exception.RequisicaoInvalidaException;

/** Validacao unica dos parametros "pagina" e "tamanho" das listagens. */
public final class Paginacao {

    private Paginacao() {
    }

    /**
     * Retorna o tamanho efetivo da pagina (padrao quando ausente, limitado ao maximo configurado).
     *
     * @throws RequisicaoInvalidaException se pagina ou tamanho estiverem fora do intervalo aceito
     */
    public static int tamanhoValido(int pagina, Integer tamanho, AppSettings appSettings) {
        if (pagina < 0) {
            throw new RequisicaoInvalidaException("Parametro 'pagina' nao pode ser negativo");
        }
        if (tamanho != null && tamanho < 1) {
            throw new RequisicaoInvalidaException("Parametro 'tamanho' deve ser maior que zero");
        }
        int efetivo = tamanho == null
                ? appSettings.tamanhoPaginaPadrao()
                : Math.min(tamanho, appSettings.tamanhoPaginaMaximo());
        if ((long) pagina * efetivo > Integer.MAX_VALUE) {
            throw new RequisicaoInvalidaException("Parametro 'pagina' fora do intervalo");
        }
        return efetivo;
    }
}
