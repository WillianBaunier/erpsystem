package br.com.erp.api.exception;

/**
 * Violacao de uma regra de negocio (ex: cliente inativo, estoque insuficiente,
 * pedido em status invalido para a operacao). Mapeada para HTTP 422.
 */
public class RegraNegocioException extends RuntimeException {
    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
