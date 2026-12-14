package br.com.erp.api.security;

import br.com.erp.api.config.AppSettings;
import br.com.erp.api.exception.TokenInvalidoException;

import javax.annotation.PostConstruct;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Implementacao minimalista de JWT (HS256), sem dependencia de bibliotecas
 * externas. Gera e valida tokens contendo os claims:
 *   sub  -> login do usuario
 *   nome -> nome de exibicao
 *   perfis -> perfis no momento da emissao, separados por virgula (informativo: a autorizacao
 *             usa os perfis e permissoes lidos do banco a cada requisicao)
 *   ver  -> versao dos tokens do usuario; muda quando a senha e trocada ou o usuario e desativado
 *   jti  -> identificador unico, para que dois logins no mesmo segundo gerem tokens diferentes
 *   iat  -> emitido em (epoch seconds)
 *   exp  -> expira em (epoch seconds)
 *
 * Para um ambiente de producao de maior porte, recomenda-se substituir por
 * uma biblioteca dedicada (ex: SmallRye JWT / MicroProfile JWT ou jjwt),
 * mantido assim aqui para reduzir dependencias externas no empacotamento WAR.
 */
@ApplicationScoped
public class JwtUtil {

    private static final String ALGORITMO = "HmacSHA256";

    /** Minimo recomendado para HS256 (RFC 7518, secao 3.2). */
    private static final int TAMANHO_MINIMO_SEGREDO_BYTES = 32;

    private static final Logger LOGGER = Logger.getLogger(JwtUtil.class.getName());

    /** Par "chave":"texto" ou "chave":numero, respeitando aspas e escapes. */
    private static final Pattern CLAIM = Pattern.compile(
            "\"((?:[^\"\\\\]|\\\\.)*+)\"\\s*:\\s*(?:\"((?:[^\"\\\\]|\\\\.)*+)\"|(-?\\d+))");

    @Inject
    private AppSettings appSettings;

    @PostConstruct
    void avisarSegredoFraco() {
        if (appSettings.jwtSecret().getBytes(StandardCharsets.UTF_8).length < TAMANHO_MINIMO_SEGREDO_BYTES) {
            LOGGER.warning("JWT_SECRET ausente ou com menos de " + TAMANHO_MINIMO_SEGREDO_BYTES
                    + " bytes: tokens podem ser forjados por forca bruta. Configure um segredo aleatorio longo.");
        }
    }

    public String gerarToken(String login, String nome, Set<String> perfis) {
        return gerarToken(login, nome, perfis, 0);
    }

    public String gerarToken(String login, String nome, Set<String> perfis, int versaoToken) {
        long agora = System.currentTimeMillis() / 1000;
        long expiracao = agora + appSettings.jwtExpiracaoSegundos();

        String cabecalho = base64Url("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");

        String perfisConcat = String.join(",", perfis);
        String payloadJson = "{"
                + "\"sub\":\"" + escaparJson(login) + "\","
                + "\"nome\":\"" + escaparJson(nome) + "\","
                + "\"perfis\":\"" + escaparJson(perfisConcat) + "\","
                + "\"jti\":\"" + UUID.randomUUID() + "\","
                + "\"ver\":" + versaoToken + ","
                + "\"iat\":" + agora + ","
                + "\"exp\":" + expiracao
                + "}";
        String payload = base64Url(payloadJson);

        String dados = cabecalho + "." + payload;
        String assinatura = assinar(dados, appSettings.jwtSecret());

        return dados + "." + assinatura;
    }

    /**
     * Valida assinatura e expiracao do token e retorna os claims extraidos.
     *
     * @throws TokenInvalidoException se o token for malformado, a assinatura invalida ou expirado
     */
    public ClaimsToken validarEExtrairClaims(String token) {
        String[] partes = token.split("\\.");
        if (partes.length != 3) {
            throw new TokenInvalidoException("Token JWT malformado");
        }

        String dados = partes[0] + "." + partes[1];
        String assinaturaEsperada = assinar(dados, appSettings.jwtSecret());
        if (!constantTimeEquals(assinaturaEsperada, partes[2])) {
            throw new TokenInvalidoException("Assinatura do token invalida");
        }

        String payloadJson = new String(Base64.getUrlDecoder().decode(partes[1]), StandardCharsets.UTF_8);
        Map<String, String> claims = parseJsonPlano(payloadJson);

        long exp = Long.parseLong(claims.getOrDefault("exp", "0"));
        if (exp < (System.currentTimeMillis() / 1000)) {
            throw new TokenInvalidoException("Token expirado");
        }

        String login = claims.get("sub");
        String nome = claims.get("nome");
        String perfisConcat = claims.getOrDefault("perfis", "");
        Set<String> perfis = perfisConcat.isBlank()
                ? Set.of()
                : Stream.of(perfisConcat.split(",")).collect(Collectors.toSet());

        // tokens emitidos antes da existencia deste claim equivalem a versao inicial
        int versaoToken = Integer.parseInt(claims.getOrDefault("ver", "0"));
        return new ClaimsToken(login, nome, perfis, versaoToken, Instant.ofEpochSecond(exp));
    }

    /** Resumo SHA-256 do token: permite registrar sua revogacao sem guardar o token. */
    public String hash(String token) {
        try {
            byte[] resumo = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumo);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponivel", e);
        }
    }

    private String assinar(String dados, String segredo) {
        try {
            Mac mac = Mac.getInstance(ALGORITMO);
            mac.init(new SecretKeySpec(segredo.getBytes(StandardCharsets.UTF_8), ALGORITMO));
            byte[] assinatura = mac.doFinal(dados.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(assinatura);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("Falha ao assinar token JWT", e);
        }
    }

    private String base64Url(String conteudo) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(conteudo.getBytes(StandardCharsets.UTF_8));
    }

    private String escaparJson(String valor) {
        return valor == null ? "" : valor.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /** Parser minimalista para um JSON "flat" (sem objetos/arrays aninhados), suficiente para os claims acima. */
    private Map<String, String> parseJsonPlano(String json) {
        Map<String, String> resultado = new LinkedHashMap<>();
        Matcher par = CLAIM.matcher(json);
        while (par.find()) {
            String valor = par.group(2) != null ? desescaparJson(par.group(2)) : par.group(3);
            resultado.put(desescaparJson(par.group(1)), valor);
        }
        return resultado;
    }

    private String desescaparJson(String valor) {
        return valor.replaceAll("\\\\(.)", "$1");
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) {
            return false;
        }
        int resultado = 0;
        for (int i = 0; i < a.length(); i++) {
            resultado |= a.charAt(i) ^ b.charAt(i);
        }
        return resultado == 0;
    }

    /** Claims extraidos e validados de um token JWT. */
    public static class ClaimsToken {
        private final String login;
        private final String nome;
        private final Set<String> perfis;
        private final int versaoToken;
        private final Instant expiraEm;

        public ClaimsToken(String login, String nome, Set<String> perfis, int versaoToken, Instant expiraEm) {
            this.login = login;
            this.nome = nome;
            this.perfis = perfis;
            this.versaoToken = versaoToken;
            this.expiraEm = expiraEm;
        }

        public int getVersaoToken() {
            return versaoToken;
        }

        public Instant getExpiraEm() {
            return expiraEm;
        }

        public String getLogin() {
            return login;
        }

        public String getNome() {
            return nome;
        }

        public Set<String> getPerfis() {
            return perfis;
        }
    }
}
