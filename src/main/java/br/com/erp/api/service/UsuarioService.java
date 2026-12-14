package br.com.erp.api.service;

import br.com.erp.api.audit.ContextoAuditoria;
import br.com.erp.api.dto.PaginaRespostaDTO;
import br.com.erp.api.dto.UsuarioCadastroDTO;
import br.com.erp.api.dto.UsuarioDTO;
import br.com.erp.api.dto.UsuarioEdicaoDTO;
import br.com.erp.api.entity.Perfil;
import br.com.erp.api.entity.Permissao;
import br.com.erp.api.entity.Usuario;
import br.com.erp.api.exception.ConflitoException;
import br.com.erp.api.exception.RecursoNaoEncontradoException;
import br.com.erp.api.exception.RegraNegocioException;
import br.com.erp.api.exception.RequisicaoInvalidaException;
import br.com.erp.api.mapper.UsuarioMapper;
import br.com.erp.api.repository.AuditoriaRepository;
import br.com.erp.api.repository.PerfilRepository;
import br.com.erp.api.repository.UsuarioRepository;
import br.com.erp.api.security.Alcance;
import br.com.erp.api.security.UsuarioAutenticado;
import br.com.erp.api.util.PasswordUtil;
import br.com.erp.api.util.PoliticaSenha;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.transaction.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Gestao de usuarios. As alteracoes passam pelo {@link ControleAcessoService}, que as executa uma por
 * vez; assim as regras de {@link Alcance} e a garantia de haver sempre um administrador ativo valem
 * tambem com operacoes simultaneas.
 */
@ApplicationScoped
public class UsuarioService {

    private static final String FORA_DO_ALCANCE =
            "Você não pode alterar um usuário com mais permissões do que as suas";
    static final String CONCESSAO_NEGADA = "Você não pode conceder permissões que não possui";

    @Inject
    private UsuarioRepository usuarioRepository;

    @Inject
    private PerfilRepository perfilRepository;

    @Inject
    private AuditoriaRepository auditoriaRepository;

    @Inject
    private ControleAcessoService controleAcesso;

    @Inject
    private UsuarioMapper usuarioMapper;

    @Inject
    private ContextoAuditoria contextoAuditoria;

    @Transactional
    public PaginaRespostaDTO<UsuarioDTO> listar(String busca, Boolean ativo, Long perfilId, int pagina, int tamanho) {
        List<UsuarioDTO> conteudo = usuarioRepository.listarPaginado(busca, ativo, perfilId, pagina, tamanho).stream()
                .map(usuarioMapper::paraResumo)
                .toList();
        return new PaginaRespostaDTO<>(conteudo, pagina, tamanho,
                usuarioRepository.contarTodos(busca, ativo, perfilId));
    }

    @Transactional
    public UsuarioDTO buscarPorId(Long id, UsuarioAutenticado ator) {
        return detalhar(buscarOuFalhar(id), Alcance.de(ator));
    }

    @Transactional
    public UsuarioDTO cadastrar(UsuarioCadastroDTO dto, UsuarioAutenticado ator) {
        Set<String> alcance = controleAcesso.iniciarAlteracao(ator);
        String login = dto.getLogin().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.buscarPorLoginSemCaixa(login).isPresent()) {
            throw new ConflitoException("Já existe um usuário com este login");
        }
        PoliticaSenha.exigir(dto.getSenha(), login);

        Set<Perfil> perfis = carregarPerfis(dto.getPerfis());
        Set<Permissao> diretas = paraPermissoes(dto.getPermissoes());
        Alcance.exigir(alcance, Alcance.de(perfis, diretas), CONCESSAO_NEGADA);

        Usuario usuario = new Usuario();
        usuario.setNome(dto.getNome().trim());
        usuario.setLogin(login);
        usuario.setSenhaHash(PasswordUtil.gerarHash(dto.getSenha()));
        usuario.getPerfis().addAll(perfis);
        usuario.getPermissoesDiretas().addAll(diretas);
        usuario = usuarioRepository.salvar(usuario);
        usuarioRepository.sincronizar();

        contextoAuditoria.alteracao("Perfis", "", nomes(perfis));
        contextoAuditoria.alteracao("Permissões diretas", "", chaves(diretas));
        return detalhar(usuario, alcance);
    }

    @Transactional
    public UsuarioDTO editar(Long id, UsuarioEdicaoDTO dto, UsuarioAutenticado ator) {
        Set<String> alcance = controleAcesso.iniciarAlteracao(ator);
        Usuario usuario = buscarGerenciavel(id, alcance);
        exigirVersao(dto.getVersao(), usuario.getVersao());

        Set<Perfil> perfis = carregarPerfis(dto.getPerfis());
        Set<Permissao> diretas = paraPermissoes(dto.getPermissoes());
        boolean mudouAcesso = !perfis.equals(usuario.getPerfis()) || !diretas.equals(usuario.getPermissoesDiretas());
        if (mudouAcesso) {
            if (id.equals(ator.getId())) {
                throw new RegraNegocioException("Você não pode alterar os próprios perfis e permissões");
            }
            Alcance.exigir(alcance, Alcance.de(perfis, diretas), CONCESSAO_NEGADA);
            contextoAuditoria.alteracao("Perfis", nomes(usuario.getPerfis()), nomes(perfis));
            contextoAuditoria.alteracao("Permissões diretas",
                    chaves(usuario.getPermissoesDiretas()), chaves(diretas));
            substituir(usuario.getPerfis(), perfis);
            substituir(usuario.getPermissoesDiretas(), diretas);
        }

        String nome = dto.getNome().trim();
        contextoAuditoria.alteracao("Nome", usuario.getNome(), nome);
        usuario.setNome(nome);

        usuarioRepository.sincronizar();
        controleAcesso.exigirAdministradorAtivo();
        return detalhar(usuario, alcance);
    }

    /** Exclusao logica: o usuario deixa de entrar e seus tokens param de valer, mas o historico continua. */
    @Transactional
    public void desativar(Long id, UsuarioAutenticado ator) {
        if (id.equals(ator.getId())) {
            throw new RegraNegocioException("Você não pode desativar o próprio usuário");
        }
        Usuario usuario = buscarGerenciavel(id, controleAcesso.iniciarAlteracao(ator));
        if (usuario.isAtivo()) {
            usuario.setAtivo(false);
            usuario.invalidarTokens();
            usuarioRepository.sincronizar();
            controleAcesso.exigirAdministradorAtivo();
        }
    }

    @Transactional
    public UsuarioDTO reativar(Long id, UsuarioAutenticado ator) {
        Set<String> alcance = controleAcesso.iniciarAlteracao(ator);
        Usuario usuario = buscarGerenciavel(id, alcance);
        usuario.setAtivo(true);
        usuarioRepository.sincronizar();
        return detalhar(usuario, alcance);
    }

    /** Redefinicao por quem administra. Encerra as sessoes abertas do usuario. */
    @Transactional
    public void redefinirSenha(Long id, String novaSenha, UsuarioAutenticado ator) {
        if (id.equals(ator.getId())) {
            throw new RegraNegocioException("Para trocar a própria senha, use a opção Minha conta");
        }
        trocarSenha(buscarGerenciavel(id, controleAcesso.iniciarAlteracao(ator)), novaSenha);
    }

    /** Troca da propria senha. Encerra todas as sessoes do usuario, inclusive a atual. */
    @Transactional
    public void trocarPropriaSenha(String senhaAtual, String novaSenha, UsuarioAutenticado ator) {
        Usuario usuario = buscarOuFalhar(ator.getId());
        if (!PasswordUtil.verificar(senhaAtual, usuario.getSenhaHash())) {
            throw new RegraNegocioException("Senha atual incorreta");
        }
        if (novaSenha.equals(senhaAtual)) {
            throw new RegraNegocioException("A nova senha deve ser diferente da atual");
        }
        trocarSenha(usuario, novaSenha);
    }

    private void trocarSenha(Usuario usuario, String novaSenha) {
        PoliticaSenha.exigir(novaSenha, usuario.getLogin());
        usuario.setSenhaHash(PasswordUtil.gerarHash(novaSenha));
        usuario.invalidarTokens();
        usuarioRepository.sincronizar();
    }

    static void exigirVersao(Long informada, Long atual) {
        if (informada != null && !informada.equals(atual)) {
            throw new ConflitoException("O registro foi alterado por outra pessoa. Atualize a página e tente de novo.");
        }
    }

    private UsuarioDTO detalhar(Usuario usuario, Set<String> alcance) {
        return usuarioMapper.paraDetalhe(usuario, auditoriaRepository.ultimoAcesso(usuario.getId()).orElse(null),
                alcance.containsAll(Alcance.de(usuario)));
    }

    private Set<Perfil> carregarPerfis(List<Long> ids) {
        Set<Long> distintos = new HashSet<>(ids);
        Set<Perfil> perfis = new HashSet<>(perfilRepository.buscarPorIds(distintos));
        if (perfis.size() != distintos.size()) {
            throw new RequisicaoInvalidaException("Perfil inexistente na lista informada");
        }
        return perfis;
    }

    static Set<Permissao> paraPermissoes(List<String> chaves) {
        return chaves.stream().map(Permissao::deChave).collect(Collectors.toSet());
    }

    /** Ajusta a colecao gerenciada pelo JPA sem recriar o que nao mudou. */
    static <T> void substituir(Set<T> atual, Set<T> novo) {
        atual.retainAll(novo);
        atual.addAll(novo);
    }

    static String chaves(Collection<Permissao> permissoes) {
        return permissoes.stream().map(Permissao::chave).sorted().collect(Collectors.joining(", "));
    }

    private static String nomes(Collection<Perfil> perfis) {
        return perfis.stream().map(Perfil::getNome).sorted().collect(Collectors.joining(", "));
    }

    private Usuario buscarGerenciavel(Long id, Set<String> alcance) {
        Usuario usuario = buscarOuFalhar(id);
        Alcance.exigir(alcance, Alcance.de(usuario), FORA_DO_ALCANCE);
        return usuario;
    }

    private Usuario buscarOuFalhar(Long id) {
        Usuario usuario = usuarioRepository.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado: id " + id));
        contextoAuditoria.recurso(usuario.getLogin());
        return usuario;
    }
}
