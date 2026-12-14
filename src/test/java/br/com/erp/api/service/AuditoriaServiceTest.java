package br.com.erp.api.service;

import br.com.erp.api.entity.RegistroAuditoria;
import br.com.erp.api.entity.RegistroAuditoria.OperacaoAuditada;
import br.com.erp.api.entity.RegistroAuditoria.Resultado;
import br.com.erp.api.entity.Usuario;
import br.com.erp.api.repository.AuditoriaRepository;
import br.com.erp.api.repository.UsuarioRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditoriaServiceTest {

    @Mock
    private AuditoriaRepository auditoriaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @InjectMocks
    private AuditoriaService auditoriaService;

    private static RegistroAuditoria login() {
        return new RegistroAuditoria(Instant.now(), OperacaoAuditada.LOGIN, AuditoriaService.MODULO_AUTENTICACAO,
                "Entrar no sistema", Resultado.FALHA, 401, "POST", "/api/auth/login", "127.0.0.1");
    }

    @Test
    void identificaOUsuarioDaTentativaDeLogin() {
        Usuario ana = new Usuario();
        ana.setId(7L);
        ana.setLogin("ana");
        when(usuarioRepository.buscarPorLoginSemCaixa("ANA")).thenReturn(Optional.of(ana));
        RegistroAuditoria registro = login();

        auditoriaService.registrar(registro, " ANA ");

        assertEquals(7L, registro.getUsuarioId());
        assertEquals("ana", registro.getUsuarioLogin());
        verify(auditoriaRepository).gravar(registro);
    }

    @Test
    void naoGuardaPorInteiroUmLoginInexistente() {
        when(usuarioRepository.buscarPorLoginSemCaixa("MinhaSenha1")).thenReturn(Optional.empty());
        RegistroAuditoria registro = login();

        auditoriaService.registrar(registro, "MinhaSenha1");

        assertNull(registro.getUsuarioLogin());
        assertEquals("Login inexistente: Mi***", registro.getDetalhes());
        assertEquals("***", AuditoriaService.mascarar("a"));
    }

    @Test
    void registroCortaExcessosERetiraByteNulo() {
        RegistroAuditoria registro = login().comRecurso("1", "a\0b" + "x".repeat(500)).comDetalhes(" ");

        assertEquals(200, registro.getRecurso().length());
        assertTrue(registro.getRecurso().startsWith("a?b"));
        assertNull(registro.getDetalhes());
    }
}
