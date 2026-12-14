package br.com.erp.api.service;

import br.com.erp.api.dto.LoginRequestDTO;
import br.com.erp.api.entity.Usuario;
import br.com.erp.api.exception.RegraNegocioException;
import br.com.erp.api.exception.TokenInvalidoException;
import br.com.erp.api.repository.IdentidadeUsuario;
import br.com.erp.api.repository.UsuarioRepository;
import br.com.erp.api.security.JwtUtil;
import br.com.erp.api.security.UsuarioAutenticado;
import br.com.erp.api.util.PasswordUtil;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthService authService;

    private LoginRequestDTO requisicao(String senha) {
        LoginRequestDTO dto = new LoginRequestDTO();
        dto.setLogin("ana");
        dto.setSenha(senha);
        return dto;
    }

    private void usuarioInativo() {
        Usuario usuario = new Usuario();
        usuario.setLogin("ana");
        usuario.setSenhaHash(PasswordUtil.gerarHash("certa"));
        usuario.setAtivo(false);
        when(usuarioRepository.buscarPorLogin("ana")).thenReturn(Optional.of(usuario));
    }

    @Test
    void naoDeveRevelarUsuarioInativoSemASenhaCorreta() {
        usuarioInativo();
        assertThrows(TokenInvalidoException.class, () -> authService.login(requisicao("errada")));
    }

    @Test
    void deveInformarUsuarioInativoQuandoASenhaEstaCorreta() {
        usuarioInativo();
        assertThrows(RegraNegocioException.class, () -> authService.login(requisicao("certa")));
    }

    @Test
    void deveRecusarLoginInexistente() {
        when(usuarioRepository.buscarPorLogin("ana")).thenReturn(Optional.empty());
        assertThrows(TokenInvalidoException.class, () -> authService.login(requisicao("usuario-inexistente")));
    }

    private void identidade(boolean ativo, int versaoToken, boolean revogado) {
        when(jwtUtil.validarEExtrairClaims("t")).thenReturn(
                new JwtUtil.ClaimsToken("ana", "Ana", Set.of("ADMINISTRADOR"), 2, Instant.now()));
        when(jwtUtil.hash("t")).thenReturn("h");
        when(usuarioRepository.buscarIdentidade("ana", "h")).thenReturn(Optional.of(new IdentidadeUsuario(
                1L, "ana", "Ana", ativo, versaoToken, Set.of("VENDEDOR"), Set.of("CLIENTES:VISUALIZAR"), revogado)));
    }

    @Test
    void perfisEPermissoesVemDoBancoENaoDoToken() {
        identidade(true, 2, false);

        UsuarioAutenticado usuario = authService.autenticar("t");

        assertEquals(Set.of("VENDEDOR"), usuario.getPerfis());
        assertEquals(Set.of("CLIENTES:VISUALIZAR"), usuario.getPermissoes());
        assertFalse(usuario.isAdministrador());
    }

    @Test
    void deveRecusarTokenAnteriorATrocaDeSenha() {
        identidade(true, 3, false);
        assertThrows(TokenInvalidoException.class, () -> authService.autenticar("t"));
    }

    @Test
    void deveRecusarTokenEncerradoPorLogout() {
        identidade(true, 2, true);
        assertThrows(TokenInvalidoException.class, () -> authService.autenticar("t"));
    }

    @Test
    void deveRecusarTokenDeUsuarioDesativado() {
        identidade(false, 2, false);
        assertThrows(TokenInvalidoException.class, () -> authService.autenticar("t"));
    }
}
