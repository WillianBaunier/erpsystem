package br.com.erp.api.repository;

import br.com.erp.api.entity.RegistroAuditoria.OperacaoAuditada;
import br.com.erp.api.entity.RegistroAuditoria.Resultado;

import java.time.Instant;

/**
 * Criterios de consulta da auditoria; os nulos nao restringem.
 *
 * @param usuario trecho do login
 * @param inicio  a partir deste instante
 * @param fim     antes deste instante
 */
public record FiltroAuditoria(String usuario, Instant inicio, Instant fim, OperacaoAuditada operacao,
                              String modulo, Resultado resultado) {
}
