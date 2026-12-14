package br.com.erp.api.service;

import br.com.erp.api.audit.ContextoAuditoria;
import br.com.erp.api.dto.ModuloDTO;
import br.com.erp.api.dto.PerfilDTO;
import br.com.erp.api.entity.Perfil;
import br.com.erp.api.entity.Permissao;
import br.com.erp.api.exception.ConflitoException;
import br.com.erp.api.exception.RecursoNaoEncontradoException;
import br.com.erp.api.exception.RegraNegocioException;
import br.com.erp.api.mapper.PerfilMapper;
import br.com.erp.api.repository.PerfilRepository;
import br.com.erp.api.security.Alcance;
import br.com.erp.api.security.Modulo;
import br.com.erp.api.security.UsuarioAutenticado;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.transaction.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Gestao de perfis, com as mesmas regras de {@link Alcance} e a mesma serializacao do UsuarioService. */
@ApplicationScoped
public class PerfilService {

    private static final String FORA_DO_ALCANCE =
            "Você não pode alterar um perfil com mais permissões do que as suas";

    @Inject
    private PerfilRepository perfilRepository;

    @Inject
    private ControleAcessoService controleAcesso;

    @Inject
    private PerfilMapper perfilMapper;

    @Inject
    private ContextoAuditoria contextoAuditoria;

    public List<ModuloDTO> catalogo() {
        return Arrays.stream(Modulo.values())
                .map(m -> new ModuloDTO(m.name(), m.getRotulo(),
                        m.getOperacoes().stream().sorted().map(Enum::name).toList()))
                .toList();
    }

    @Transactional
    public List<PerfilDTO> listar(UsuarioAutenticado ator) {
        Map<Long, Long> usuarios = perfilRepository.contarUsuariosPorPerfil();
        Set<String> alcance = Alcance.de(ator);
        return perfilRepository.listarComPermissoes().stream()
                .map(p -> paraDTO(p, usuarios, alcance))
                .toList();
    }

    @Transactional
    public PerfilDTO buscarPorId(Long id, UsuarioAutenticado ator) {
        return paraDTO(buscarOuFalhar(id), perfilRepository.contarUsuariosPorPerfil(), Alcance.de(ator));
    }

    @Transactional
    public PerfilDTO cadastrar(PerfilDTO dto, UsuarioAutenticado ator) {
        Set<String> alcance = controleAcesso.iniciarAlteracao(ator);
        Perfil perfil = new Perfil();
        perfil.setNome(nomeDisponivel(dto.getNome(), null));
        perfil.setDescricao(textoOuNulo(dto.getDescricao()));
        perfil.getPermissoes().addAll(UsuarioService.paraPermissoes(dto.getPermissoes()));
        Alcance.exigir(alcance, Alcance.de(perfil), UsuarioService.CONCESSAO_NEGADA);

        perfil = perfilRepository.salvar(perfil);
        perfilRepository.sincronizar();
        contextoAuditoria.alteracao("Permissões", "", UsuarioService.chaves(perfil.getPermissoes()));
        return paraDTO(perfil, Map.of(), alcance);
    }

    @Transactional
    public PerfilDTO editar(Long id, PerfilDTO dto, UsuarioAutenticado ator) {
        Set<String> alcance = controleAcesso.iniciarAlteracao(ator);
        Perfil perfil = buscarOuFalhar(id);
        if (perfil.isAdministrador()) {
            throw new RegraNegocioException("O perfil ADMINISTRADOR tem sempre acesso total e não pode ser alterado");
        }
        Alcance.exigir(alcance, Alcance.de(perfil), FORA_DO_ALCANCE);
        UsuarioService.exigirVersao(dto.getVersao(), perfil.getVersao());

        String nome = nomeDisponivel(dto.getNome(), id);
        if (perfil.isSistema() && !perfil.getNome().equals(nome)) {
            throw new RegraNegocioException("Este perfil acompanha o sistema e não pode ser renomeado");
        }
        Set<Permissao> permissoes = UsuarioService.paraPermissoes(dto.getPermissoes());
        Alcance.exigir(alcance, Alcance.de(List.of(), permissoes), UsuarioService.CONCESSAO_NEGADA);
        String descricao = textoOuNulo(dto.getDescricao());

        contextoAuditoria.alteracao("Nome", perfil.getNome(), nome);
        contextoAuditoria.alteracao("Descrição", perfil.getDescricao(), descricao);
        contextoAuditoria.alteracao("Permissões",
                UsuarioService.chaves(perfil.getPermissoes()), UsuarioService.chaves(permissoes));
        perfil.setNome(nome);
        perfil.setDescricao(descricao);
        UsuarioService.substituir(perfil.getPermissoes(), permissoes);
        perfilRepository.sincronizar();
        return paraDTO(perfil, perfilRepository.contarUsuariosPorPerfil(), alcance);
    }

    @Transactional
    public void excluir(Long id, UsuarioAutenticado ator) {
        Set<String> alcance = controleAcesso.iniciarAlteracao(ator);
        Perfil perfil = buscarOuFalhar(id);
        if (perfil.isSistema()) {
            throw new RegraNegocioException("Este perfil acompanha o sistema e não pode ser excluído");
        }
        Alcance.exigir(alcance, Alcance.de(perfil), FORA_DO_ALCANCE);
        long usuarios = perfilRepository.contarUsuariosPorPerfil().getOrDefault(id, 0L);
        if (usuarios > 0) {
            throw new ConflitoException("Perfil em uso por " + usuarios + (usuarios == 1 ? " usuário" : " usuários")
                    + ". Remova a associação antes de excluir.");
        }
        perfilRepository.excluir(perfil);
    }

    private PerfilDTO paraDTO(Perfil perfil, Map<Long, Long> usuarios, Set<String> alcance) {
        return perfilMapper.paraDTO(perfil, usuarios.getOrDefault(perfil.getId(), 0L),
                alcance.containsAll(Alcance.de(perfil)));
    }

    private String nomeDisponivel(String informado, Long idAtual) {
        String nome = informado.trim().replaceAll("\\s+", " ");
        perfilRepository.buscarIdPorNome(nome).filter(outro -> !outro.equals(idAtual)).ifPresent(outro -> {
            throw new ConflitoException("Já existe um perfil com este nome");
        });
        return nome;
    }

    private static String textoOuNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private Perfil buscarOuFalhar(Long id) {
        Perfil perfil = perfilRepository.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Perfil não encontrado: id " + id));
        contextoAuditoria.recurso(perfil.getNome());
        return perfil;
    }
}
