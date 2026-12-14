package br.com.erp.api.security;

import br.com.erp.api.entity.Permissao;
import br.com.erp.api.exception.RequisicaoInvalidaException;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** O catalogo de permissoes existe no codigo (Modulo) e na carga inicial do banco: os dois precisam coincidir. */
class MigracaoPermissoesTest {

    private static final Path SCRIPT = Path.of("sql", "02_controle_acesso_auditoria.sql");

    private static Set<String> catalogo() {
        return Arrays.stream(Modulo.values())
                .flatMap(m -> m.getOperacoes().stream().map(o -> Permissao.chave(m, o)))
                .collect(Collectors.toSet());
    }

    private static Set<String> extrair(String regex) throws IOException {
        return Pattern.compile(regex).matcher(Files.readString(SCRIPT)).results()
                .map(r -> r.group(1) + ":" + r.group(2))
                .collect(Collectors.toSet());
    }

    @Test
    void administradorRecebeOCatalogoCompleto() throws IOException {
        assertEquals(catalogo(), extrair("\\('(\\w+)', '(\\w+)'\\)"));
    }

    @Test
    void vendedorEFinanceiroSoRecebemPermissoesExistentes() throws IOException {
        for (String perfil : new String[]{"VENDEDOR", "FINANCEIRO"}) {
            Set<String> permissoes = extrair("\\('" + perfil + "',\\s+'(\\w+)',\\s+'(\\w+)'\\)");
            assertFalse(permissoes.isEmpty());
            assertTrue(catalogo().containsAll(permissoes), perfil + ": " + permissoes);
        }
    }

    @Test
    void recusaPermissaoForaDoCatalogo() {
        assertEquals("PRODUTOS:EDITAR", Permissao.deChave("PRODUTOS:EDITAR").chave());
        for (String invalida : new String[]{"PRODUTOS:EXCLUIR", "PRODUTOS", "X:EDITAR", "", null}) {
            assertThrows(RequisicaoInvalidaException.class, () -> Permissao.deChave(invalida));
        }
    }
}
