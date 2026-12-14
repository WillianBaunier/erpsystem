package br.com.erp.api.filter;

import br.com.erp.api.audit.Auditar;
import br.com.erp.api.controller.*;
import br.com.erp.api.security.Modulo;
import br.com.erp.api.security.Operacao;
import br.com.erp.api.security.RequerPermissao;
import br.com.erp.api.security.SomenteAutenticado;
import br.com.erp.api.security.UsuarioAutenticado;

import org.junit.jupiter.api.Test;

import javax.annotation.security.PermitAll;
import javax.ws.rs.HttpMethod;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class AutorizacaoFilterTest {

    private static final List<Class<?>> RECURSOS = List.of(AuditoriaResource.class, AuthResource.class,
            ClienteResource.class, DashboardResource.class, FinanceiroResource.class, PedidoResource.class,
            PerfilResource.class, ProdutoResource.class, RelatorioResource.class, UsuarioResource.class);

    /** Endpoints ficticios para exercitar cada anotacao. */
    @SuppressWarnings("unused")
    static class Exemplo {
        public void semAnotacao() {
        }

        @PermitAll
        public void publico() {
        }

        @SomenteAutenticado
        public void autenticado() {
        }

        @RequerPermissao(modulo = Modulo.CLIENTES, operacao = Operacao.EDITAR)
        public void editarCliente() {
        }

        @RequerPermissao(modulo = Modulo.PERFIS, operacao = Operacao.VISUALIZAR)
        @RequerPermissao(modulo = Modulo.USUARIOS, operacao = Operacao.EDITAR)
        public void qualquerUma() {
        }
    }

    private static boolean autorizado(String endpoint, UsuarioAutenticado usuario) throws NoSuchMethodException {
        return AutorizacaoFilter.autorizado(Exemplo.class.getDeclaredMethod(endpoint), usuario);
    }

    private static UsuarioAutenticado usuario(String... permissoes) {
        return new UsuarioAutenticado(1L, "ana", "Ana", Set.of("QUALQUER"), Set.of(permissoes), "hash", Instant.now());
    }

    private static Stream<Method> endpoints() {
        return RECURSOS.stream().flatMap(r -> Arrays.stream(r.getDeclaredMethods()))
                .filter(m -> Arrays.stream(m.getAnnotations())
                        .anyMatch(a -> a.annotationType().isAnnotationPresent(HttpMethod.class)));
    }

    @Test
    void endpointSemAnotacaoEhNegadoParaTodos() throws Exception {
        assertFalse(autorizado("semAnotacao", usuario("CLIENTES:EDITAR")));
        assertFalse(autorizado("semAnotacao", null));
    }

    @Test
    void exigeAPermissaoDoModuloEDaOperacao() throws Exception {
        assertTrue(autorizado("editarCliente", usuario("CLIENTES:EDITAR")));
        assertFalse(autorizado("editarCliente", usuario("CLIENTES:VISUALIZAR", "PRODUTOS:EDITAR")));
        assertFalse(autorizado("editarCliente", null));
    }

    @Test
    void anotacaoRepetidaAceitaQualquerUmaDasPermissoes() throws Exception {
        assertTrue(autorizado("qualquerUma", usuario("USUARIOS:EDITAR")));
        assertTrue(autorizado("qualquerUma", usuario("PERFIS:VISUALIZAR")));
        assertFalse(autorizado("qualquerUma", usuario("PERFIS:EDITAR")));
    }

    @Test
    void somenteAutenticadoNaoExigePermissaoMasExigeUsuario() throws Exception {
        assertTrue(autorizado("autenticado", usuario()));
        assertFalse(autorizado("autenticado", null));
        assertTrue(autorizado("publico", null));
    }

    @Test
    void todoEndpointDeclaraAcessoPermissaoExistenteEAuditoria() {
        assertTrue(endpoints().count() > 40);
        endpoints().forEach(m -> {
            String nome = m.getDeclaringClass().getSimpleName() + "." + m.getName();
            RequerPermissao[] permissoes = m.getAnnotationsByType(RequerPermissao.class);
            assertTrue(permissoes.length > 0 || m.isAnnotationPresent(SomenteAutenticado.class)
                    || m.isAnnotationPresent(PermitAll.class), nome + " nao declara quem pode acessar");
            for (RequerPermissao p : permissoes) {
                assertTrue(p.modulo().permite(p.operacao()), nome + " exige permissao fora do catalogo");
            }
            Auditar auditar = m.getAnnotation(Auditar.class);
            assertNotNull(auditar, nome + " nao e auditado");
            assertTrue(permissoes.length > 0 || auditar.operacao().length == 1, nome + " precisa informar a operacao");
        });
    }

    @Test
    void somenteOLoginEhPublico() {
        assertEquals(List.of("login"), endpoints().filter(m -> m.isAnnotationPresent(PermitAll.class))
                .map(Method::getName).toList());
    }
}
