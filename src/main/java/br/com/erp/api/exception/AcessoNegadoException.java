package br.com.erp.api.exception;

/** Usuario autenticado, porem sem o perfil necessario para a operacao. Mapeada para HTTP 403. */
public class AcessoNegadoException extends RuntimeException {
    public AcessoNegadoException(String mensagem) {
        super(mensagem);
    }
}
