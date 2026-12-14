package br.com.erp.api.service;

import br.com.erp.api.audit.ContextoAuditoria;
import br.com.erp.api.dto.UsuarioCadastroDTO;
import br.com.erp.api.dto.UsuarioEdicaoDTO;
import br.com.erp.api.entity.Perfil;
import br.com.erp.api.entity.Permissao;
import br.com.erp.api.entity.Usuario;
import br.com.erp.api.exception.AcessoNegadoException;
import br.com.erp.api.exception.ConflitoException;
import br.com.erp.api.exception.RegraNegocioException;
import br.com.erp.api.mapper.UsuarioMapper;
import br.com.erp.api.repository.AuditoriaRepository;
import br.com.erp.api.repository.PerfilRepository;
import br.com.erp.api.repository.UsuarioRepository;
import br.com.erp.api.security.Alcance;
import br.com.erp.api.security.UsuarioAutenticado;
import br.com.erp.api.util.PasswordUtil;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    private static final String SENHA = "Forte#2026x";

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private PerfilRepository perfilRepository;
    @Mock
    private AuditoriaRepository auditoriaRepository;
    @Mock
    private ControleAcessoService controleAcesso;
    @Spy
    private UsuarioMapper usuarioMapper;
    @Spy
    private ContextoAuditoria contextoAuditoria;

    @InjectMocks
    private UsuarioService usuarioService;

    private final Perfil administrador = perfil(1L, Perfil.ADMINISTRADOR, "USUARIOS:EDITAR", "CLIENTES:VISUALIZAR");
    private final Perfil atendente = perfil(2L, "Atendente", "CLIENTES:VISUALIZAR");
    private final Perfil auditor = perfil(3L, "Auditor", "AUDITORIA:VISUALIZAR");
    private final UsuarioAutenticado ator =
            new UsuarioAutenticado(10L, "gerente", "Gerente", Set.of(), Set.of(), "h", Instant.now());

    private static Perfil perfil(Long id, String nome, String... permissoes) {
        Perfil perfil = new Perfil();
        perfil.setId(id);
        perfil.setNome(nome);
        for (String p : permissoes) {
            perfil.getPermissoes().add(Permissao.deChave(p));
        }
        return perfil;
    }

    private Usuario usuario(Long id, Perfil... perfis) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setNome("Nome");
        usuario.setLogin("login" + id);
        usuario.setSenhaHash(PasswordUtil.gerarHash(SENHA));
        usuario.getPerfis().addAll(List.of(perfis));
        lenient().when(usuarioRepository.buscarPorId(id)).thenReturn(Optional.of(usuario));
        return usuario;
    }

    private static <T extends UsuarioEdicaoDTO> T preencher(T dto, List<Long> perfis, String... permissoes) {
        dto.setNome("Novo nome");
        dto.setPerfis(perfis);
        dto.setPermissoes(List.of(permissoes));
        return dto;
    }

    @BeforeEach
    void gerenteQueSoAlcancaClientes() {
        lenient().when(controleAcesso.iniciarAlteracao(ator))
                .thenReturn(Set.of("USUARIOS:EDITAR", "CLIENTES:VISUALIZAR"));
        lenient().when(perfilRepository.buscarPorIds(Set.of(1L))).thenReturn(List.of(administrador));
        lenient().when(perfilRepository.buscarPorIds(Set.of(2L))).thenReturn(List.of(atendente));
        lenient().when(perfilRepository.buscarPorIds(Set.of(3L))).thenReturn(List.of(auditor));
        lenient().when(usuarioRepository.salvar(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void naoConcedePerfilNemPermissaoQueNaoPossui() {
        usuario(20L, atendente);

        assertThrows(AcessoNegadoException.class,
                () -> usuarioService.editar(20L, preencher(new UsuarioEdicaoDTO(), List.of(3L)), ator));
        assertThrows(AcessoNegadoException.class, () -> usuarioService.editar(20L,
                preencher(new UsuarioEdicaoDTO(), List.of(2L), "AUDITORIA:VISUALIZAR"), ator));
    }

    @Test
    void perfilAdministradorSoEhConcedidoPorAdministradorMesmoComPermissoesIguais() {
        usuario(20L, atendente);

        // todas as permissoes do perfil estao no alcance do ator, mas ele nao e administrador
        assertThrows(AcessoNegadoException.class,
                () -> usuarioService.editar(20L, preencher(new UsuarioEdicaoDTO(), List.of(1L)), ator));
    }

    @Test
    void naoAlteraDesativaNemRedefineSenhaDeQuemTemMaisPoder() {
        usuario(1L, administrador);

        assertThrows(AcessoNegadoException.class,
                () -> usuarioService.editar(1L, preencher(new UsuarioEdicaoDTO(), List.of(2L)), ator));
        assertThrows(AcessoNegadoException.class, () -> usuarioService.desativar(1L, ator));
        assertThrows(AcessoNegadoException.class, () -> usuarioService.reativar(1L, ator));
        assertThrows(AcessoNegadoException.class, () -> usuarioService.redefinirSenha(1L, SENHA + "1", ator));
    }

    @Test
    void naoAlteraOProprioAcessoNemSeDesativa() {
        Usuario proprio = usuario(10L, atendente);

        assertThrows(RegraNegocioException.class,
                () -> usuarioService.editar(10L, preencher(new UsuarioEdicaoDTO(), List.of()), ator));
        assertThrows(RegraNegocioException.class, () -> usuarioService.desativar(10L, ator));
        assertThrows(RegraNegocioException.class, () -> usuarioService.redefinirSenha(10L, SENHA + "1", ator));

        usuarioService.editar(10L, preencher(new UsuarioEdicaoDTO(), List.of(2L)), ator);
        assertEquals("Novo nome", proprio.getNome());
    }

    @Test
    void alteracaoSemAdministradorRestanteEhRecusada() {
        usuario(20L, atendente);
        doThrow(new RegraNegocioException("sem administrador")).when(controleAcesso).exigirAdministradorAtivo();

        assertThrows(RegraNegocioException.class, () -> usuarioService.desativar(20L, ator));
    }

    @Test
    void desativarETrocarSenhaInvalidamOsTokens() {
        Usuario alvo = usuario(20L, atendente);

        usuarioService.redefinirSenha(20L, "Outra#2026y", ator);
        assertEquals(1, alvo.getVersaoToken());
        assertTrue(PasswordUtil.verificar("Outra#2026y", alvo.getSenhaHash()));

        usuarioService.desativar(20L, ator);
        assertEquals(2, alvo.getVersaoToken());
        assertFalse(alvo.isAtivo());
    }

    @Test
    void trocaDaPropriaSenhaExigeAAtual() {
        Usuario proprio = usuario(10L, atendente);

        assertThrows(RegraNegocioException.class, () -> usuarioService.trocarPropriaSenha("errada", "Outra#2026y", ator));
        assertThrows(RegraNegocioException.class, () -> usuarioService.trocarPropriaSenha(SENHA, SENHA, ator));
        usuarioService.trocarPropriaSenha(SENHA, "Outra#2026y", ator);
        assertEquals(1, proprio.getVersaoToken());
    }

    @Test
    void cadastroNormalizaOLoginERecusaRepetido() {
        UsuarioCadastroDTO dto = preencher(new UsuarioCadastroDTO(), List.of(2L), "CLIENTES:VISUALIZAR");
        dto.setLogin(" Ana.Silva ");
        dto.setSenha(SENHA);
        when(usuarioRepository.buscarPorLoginSemCaixa("ana.silva")).thenReturn(Optional.empty());

        assertEquals("ana.silva", usuarioService.cadastrar(dto, ator).getLogin());

        when(usuarioRepository.buscarPorLoginSemCaixa("ana.silva")).thenReturn(Optional.of(new Usuario()));
        assertThrows(ConflitoException.class, () -> usuarioService.cadastrar(dto, ator));
    }

    @Test
    void versaoDesatualizadaGeraConflito() {
        assertThrows(ConflitoException.class, () -> UsuarioService.exigirVersao(1L, 2L));
        assertDoesNotThrow(() -> UsuarioService.exigirVersao(null, 2L));
        assertDoesNotThrow(() -> UsuarioService.exigirVersao(2L, 2L));
    }

    @Test
    void alcanceSomaPerfisEPermissoesDiretas() {
        Usuario usuario = usuario(20L, atendente, auditor);
        usuario.getPermissoesDiretas().add(Permissao.deChave("PEDIDOS:INCLUIR"));

        assertEquals(Set.of("CLIENTES:VISUALIZAR", "AUDITORIA:VISUALIZAR", "PEDIDOS:INCLUIR"), Alcance.de(usuario));
    }
}
