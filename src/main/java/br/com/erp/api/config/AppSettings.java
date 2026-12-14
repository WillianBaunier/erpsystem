package br.com.erp.api.config;

import javax.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class AppSettings {

    /** Segredo HMAC usado para assinar/validar os tokens JWT. Nunca hardcoded. */
    public String jwtSecret() {
        return env("JWT_SECRET", "");
    }

    /** Tempo de vida do token JWT, em segundos. */
    public long jwtExpiracaoSegundos() {
        return Long.parseLong(env("JWT_EXPIRACAO_SEGUNDOS", "28800")); // 8h
    }

    /** Origens permitidas para CORS. */
    public String corsOrigensPermitidas() {
        return env("CORS_ALLOWED_ORIGINS", "*");
    }

    /** Tamanho de pagina padrao quando o cliente nao informar "tamanho". */
    public int tamanhoPaginaPadrao() {
        return Integer.parseInt(env("PAGINACAO_TAMANHO_PADRAO", "20"));
    }

    /** Tamanho maximo de pagina permitido (protecao contra consultas muito grandes). */
    public int tamanhoPaginaMaximo() {
        return Integer.parseInt(env("PAGINACAO_TAMANHO_MAXIMO", "100"));
    }

    /** Prazo padrao (em dias) para o vencimento da conta a receber gerada ao finalizar um pedido. */
    public int prazoVencimentoRecebimentoDias() {
        return Integer.parseInt(env("FINANCEIRO_PRAZO_RECEBIMENTO_DIAS", "30"));
    }

    /** Quantidade padrao de itens retornados no relatorio de "top clientes". */
    public int limiteTopClientes() {
        return Integer.parseInt(env("RELATORIO_TOP_CLIENTES_LIMITE", "10"));
    }

    /** Diretorio onde as imagens de produto enviadas por upload sao armazenadas. */
    public String diretorioUploadImagens() {
        return env("UPLOAD_IMAGENS_DIR", "/opt/erp/uploads/produtos");
    }

    /** Tamanho maximo (bytes) aceito para upload de imagem de produto. */
    public long tamanhoMaximoUploadBytes() {
        return Long.parseLong(env("UPLOAD_IMAGENS_TAMANHO_MAXIMO_BYTES", "2097152")); // 2MB
    }

    /**
     * Enderecos ou blocos CIDR dos proxies cujo cabecalho X-Real-IP e aceito, separados por virgula.
     * Vazio: nenhum, e o IP auditado e o da propria conexao.
     */
    public String proxiesConfiaveis() {
        return env("PROXIES_CONFIAVEIS", "");
    }

    /** Intervalo minimo entre dois registros de auditoria da mesma consulta pelo mesmo usuario (0 = todas). */
    public long auditoriaIntervaloConsultasSegundos() {
        return Long.parseLong(env("AUDITORIA_INTERVALO_CONSULTAS_SEGUNDOS", "300"));
    }

    private String env(String chave, String padrao) {
        String valor = System.getenv(chave);
        return (valor == null || valor.isBlank()) ? padrao : valor;
    }
}
