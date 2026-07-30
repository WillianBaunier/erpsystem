package br.com.erp.api.exception;

/** Usada para violacoes de unicidade (ex: CPF/CNPJ ja cadastrado). Mapeada para HTTP 409. */
public class ConflitoException extends RuntimeException {
    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
