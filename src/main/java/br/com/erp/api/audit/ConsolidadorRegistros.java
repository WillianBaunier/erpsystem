package br.com.erp.api.audit;

import javax.enterprise.context.ApplicationScoped;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Evita que eventos repetitivos (reler a mesma tela, insistir sem token) encham a auditoria: cada chave e
 * registrada no maximo uma vez por intervalo. O controle fica em memoria; apos reiniciar o servidor,
 * o primeiro evento de cada chave volta a ser registrado.
 */
@ApplicationScoped
public class ConsolidadorRegistros {

    private static final int LIMITE_CHAVES = 20_000;

    private final Map<String, Long> ultimoRegistro = new ConcurrentHashMap<>();

    /** @return true se o evento deve ser registrado agora */
    public boolean registrarAgora(String chave, long agoraMs, long intervaloMs) {
        if (intervaloMs <= 0) {
            return true;
        }
        if (ultimoRegistro.size() >= LIMITE_CHAVES) {
            ultimoRegistro.values().removeIf(momento -> agoraMs - momento >= intervaloMs);
            if (ultimoRegistro.size() >= LIMITE_CHAVES) {
                // na pior hipotese registra de novo antes do prazo, mas nao consome memoria sem limite
                ultimoRegistro.clear();
            }
        }
        boolean[] registrar = {false};
        ultimoRegistro.compute(chave, (c, anterior) -> {
            if (anterior != null && agoraMs - anterior < intervaloMs) {
                return anterior;
            }
            registrar[0] = true;
            return agoraMs;
        });
        return registrar[0];
    }
}
