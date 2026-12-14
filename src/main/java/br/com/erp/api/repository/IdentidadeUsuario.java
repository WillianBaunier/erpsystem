package br.com.erp.api.repository;

import java.util.Set;

/** Situacao atual de um usuario, lida do banco em uma unica consulta a cada requisicao autenticada. */
public record IdentidadeUsuario(Long id, String login, String nome, boolean ativo, int versaoToken,
                                Set<String> perfis, Set<String> permissoes, boolean tokenRevogado) {
}
