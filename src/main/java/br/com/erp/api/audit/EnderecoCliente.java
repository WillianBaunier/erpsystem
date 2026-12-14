package br.com.erp.api.audit;

import br.com.erp.api.config.AppSettings;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * Descobre o IP de quem fez a requisicao. O cabecalho X-Real-IP so e aceito quando a conexao vem de um
 * proxy confiavel (PROXIES_CONFIAVEIS), que o sobrescreve com o endereco real; de qualquer outra origem
 * ele poderia ser forjado e e ignorado. X-Forwarded-For nunca e usado: o cliente pode acrescentar a ele.
 */
@ApplicationScoped
public class EnderecoCliente {

    private static final Pattern IPV4 = Pattern.compile("\\d{1,3}(\\.\\d{1,3}){3}");
    private static final Pattern IPV6 = Pattern.compile("[0-9a-fA-F:.]*:[0-9a-fA-F:.]*");

    @Inject
    private AppSettings appSettings;

    public String identificar(String enderecoConexao, String xRealIp) {
        InetAddress conexao = converter(enderecoConexao);
        InetAddress informado = converter(xRealIp);
        boolean peloProxy = conexao != null && informado != null
                && Arrays.stream(appSettings.proxiesConfiaveis().split(","))
                .map(String::trim).filter(f -> !f.isEmpty())
                .anyMatch(faixa -> pertence(conexao, faixa));
        InetAddress escolhido = peloProxy ? informado : conexao;
        return escolhido == null ? null : escolhido.getHostAddress();
    }

    /** @param faixa endereco unico ou bloco CIDR (ex.: 172.16.0.0/12) */
    static boolean pertence(InetAddress endereco, String faixa) {
        String[] partes = faixa.split("/", 2);
        InetAddress base = converter(partes[0]);
        if (base == null) {
            return false;
        }
        byte[] a = endereco.getAddress();
        byte[] b = base.getAddress();
        if (a.length != b.length) {
            return false;
        }
        int bits = partes.length == 2 ? Integer.parseInt(partes[1]) : a.length * 8;
        for (int i = 0; i < a.length && bits > 0; i++, bits -= 8) {
            int mascara = bits >= 8 ? 0xFF : (0xFF << (8 - bits)) & 0xFF;
            if ((a[i] & mascara) != (b[i] & mascara)) {
                return false;
            }
        }
        return true;
    }

    /** Aceita somente enderecos numericos: um nome provocaria consulta de DNS. */
    private static InetAddress converter(String texto) {
        if (texto == null) {
            return null;
        }
        String limpo = texto.trim().replaceFirst("%.*$", "");
        if (limpo.length() > 45 || !(IPV4.matcher(limpo).matches() || IPV6.matcher(limpo).matches())) {
            return null;
        }
        try {
            return InetAddress.getByName(limpo);
        } catch (UnknownHostException e) {
            return null;
        }
    }
}
