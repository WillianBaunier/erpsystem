package br.com.erp.api.service;

import br.com.erp.api.audit.ContextoAuditoria;
import br.com.erp.api.dto.PerfilDTO;
import br.com.erp.api.entity.Perfil;
import br.com.erp.api.entity.Permissao;
import br.com.erp.api.exception.AcessoNegadoException;
import br.com.erp.api.exception.ConflitoException;
import br.com.erp.api.exception.RegraNegocioException;
import br.com.erp.api.mapper.PerfilMapper;
import br.com.erp.api.repository.PerfilRepository;
import br.com.erp.api.security.UsuarioAutenticado;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PerfilServiceTest {

    @Mock
    private PerfilRepository perfilRepository;
    @Mock
    private ControleAcessoService controleAcesso;
    @Spy
    private PerfilMapper perfilMapper;
    @Spy
    private ContextoAuditoria contextoAuditoria;

    @InjectMocks
    private PerfilService perfilService;

    private final UsuarioAutenticado ator =
            new UsuarioAutenticado(10L, "gerente", "Gerente", Set.of(), Set.of(), "h", Instant.now());

    @BeforeEach
    void alcance() {
        lenient().when(controleAcesso.iniciarAlteracao(ator))
                .thenReturn(Set.of("CLIENTES:VISUALIZAR", "CLIENTES:EDITAR"));
    }

    private Perfil perfil(String nome, boolean sistema, String... permissoes) {
        Perfil perfil = new Perfil();
        perfil.setId(5L);
        perfil.setNome(nome);
        perfil.setSistema(sistema);
        for (String p : permissoes) {
            perfil.getPermissoes().add(Permissao.deChave(p));
        }
        when(perfilRepository.buscarPorId(5L)).thenReturn(Optional.of(perfil));
        return perfil;
    }

    private static PerfilDTO dto(String nome, String... permissoes) {
        PerfilDTO dto = new PerfilDTO();
        dto.setNome(nome);
        dto.setPermissoes(List.of(permissoes));
        return dto;
    }

    @Test
    void editaPermissoesDentroDoAlcance() {
        Perfil perfil = perfil("Atendente", false, "CLIENTES:VISUALIZAR");

        perfilService.editar(5L, dto("  Atendente   Chefe ", "CLIENTES:EDITAR"), ator);

        assertEquals("Atendente Chefe", perfil.getNome());
        assertEquals(Set.of(Permissao.deChave("CLIENTES:EDITAR")), perfil.getPermissoes());
        assertTrue(contextoAuditoria.getDetalhes().contains("CLIENTES:VISUALIZAR → CLIENTES:EDITAR"));
    }

    @Test
    void naoConcedeNemAlteraOQueEstaForaDoAlcance() {
        assertThrows(AcessoNegadoException.class,
                () -> perfilService.cadastrar(dto("Novo", "AUDITORIA:VISUALIZAR"), ator));
        perfil("Auditor", false, "AUDITORIA:VISUALIZAR");
        assertThrows(AcessoNegadoException.class, () -> perfilService.editar(5L, dto("Auditor"), ator));
        assertThrows(AcessoNegadoException.class, () -> perfilService.excluir(5L, ator));
        verify(perfilRepository, never()).excluir(any());
    }

    @Test
    void perfilAdministradorNaoEhEditavel() {
        perfil(Perfil.ADMINISTRADOR, true);
        assertThrows(RegraNegocioException.class,
                () -> perfilService.editar(5L, dto(Perfil.ADMINISTRADOR), ator));
    }

    @Test
    void perfilDoSistemaNaoMudaDeNomeNemEhExcluido() {
        perfil("VENDEDOR", true, "CLIENTES:VISUALIZAR");
        assertThrows(RegraNegocioException.class, () -> perfilService.editar(5L, dto("Outro"), ator));
        assertThrows(RegraNegocioException.class, () -> perfilService.excluir(5L, ator));
    }

    @Test
    void perfilEmUsoNaoEhExcluido() {
        Perfil perfil = perfil("Atendente", false, "CLIENTES:VISUALIZAR");
        when(perfilRepository.contarUsuariosPorPerfil()).thenReturn(Map.of(5L, 2L));
        assertThrows(ConflitoException.class, () -> perfilService.excluir(5L, ator));

        when(perfilRepository.contarUsuariosPorPerfil()).thenReturn(Map.of());
        perfilService.excluir(5L, ator);
        verify(perfilRepository).excluir(perfil);
    }

    @Test
    void nomeRepetidoGeraConflito() {
        when(perfilRepository.buscarIdPorNome("Atendente")).thenReturn(Optional.of(9L));
        assertThrows(ConflitoException.class, () -> perfilService.cadastrar(dto("Atendente"), ator));
    }
}
