package br.com.erp.api.service;

import br.com.erp.api.entity.Usuario;
import br.com.erp.api.exception.AcessoNegadoException;
import br.com.erp.api.exception.RegraNegocioException;
import br.com.erp.api.repository.UsuarioRepository;
import br.com.erp.api.security.Alcance;
import br.com.erp.api.security.UsuarioAutenticado;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.transaction.Transactional;

import java.util.Set;

/** Garantias comuns a toda alteracao de usuarios, perfis e permissoes. */
@ApplicationScoped
public class ControleAcessoService {

    @Inject
    private UsuarioRepository usuarioRepository;

    /**
     * Deve ser a primeira chamada da transacao: espera qualquer outra alteracao de acesso terminar e so
     * entao le o {@link Alcance} de quem altera, que pode ter mudado desde a autenticacao da requisicao.
     */
    @Transactional(Transactional.TxType.MANDATORY)
    public Set<String> iniciarAlteracao(UsuarioAutenticado ator) {
        usuarioRepository.travarControleDeAcesso();
        return usuarioRepository.buscarPorId(ator.getId())
                .filter(Usuario::isAtivo)
                .map(Alcance::de)
                .orElseThrow(() -> new AcessoNegadoException("Seu usuário não está mais ativo"));
    }

    /** Chamado depois de enviar a alteracao ao banco; a excecao desfaz a transacao. */
    @Transactional(Transactional.TxType.MANDATORY)
    public void exigirAdministradorAtivo() {
        if (usuarioRepository.contarAdministradoresAtivos() == 0) {
            throw new RegraNegocioException("O sistema precisa ter ao menos um administrador ativo");
        }
    }
}
