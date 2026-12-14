package br.com.erp.api.service;

import br.com.erp.api.config.AppSettings;
import br.com.erp.api.dto.LoginRequestDTO;
import br.com.erp.api.dto.LoginResponseDTO;
import br.com.erp.api.entity.Usuario;
import br.com.erp.api.exception.RegraNegocioException;
import br.com.erp.api.exception.TokenInvalidoException;
import br.com.erp.api.repository.IdentidadeUsuario;
import br.com.erp.api.repository.UsuarioRepository;
import br.com.erp.api.security.JwtUtil;
import br.com.erp.api.security.UsuarioAutenticado;
import br.com.erp.api.util.PasswordUtil;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.transaction.Transactional;

import java.util.Locale;
import java.util.Optional;

@ApplicationScoped
public class AuthService {

    private static final String HASH_FICTICIO = PasswordUtil.gerarHash("usuario-inexistente");

    @Inject
    private UsuarioRepository usuarioRepository;

    @Inject
    private JwtUtil jwtUtil;

    @Inject
    private AppSettings appSettings;

    /**
     * Valida o token e carrega a situacao atual do usuario. Consultado a cada requisicao: desativar o
     * usuario, trocar a senha, sair do sistema ou mudar permissoes precisa valer para os tokens ja emitidos.
     */
    public UsuarioAutenticado autenticar(String token) {
        JwtUtil.ClaimsToken claims = jwtUtil.validarEExtrairClaims(token);
        String hash = jwtUtil.hash(token);
        IdentidadeUsuario atual = usuarioRepository.buscarIdentidade(claims.getLogin(), hash)
                .filter(IdentidadeUsuario::ativo)
                .orElseThrow(() -> new TokenInvalidoException("Usuario inativo ou inexistente"));
        if (atual.tokenRevogado() || atual.versaoToken() != claims.getVersaoToken()) {
            throw new TokenInvalidoException("Sessão encerrada. Entre novamente.");
        }
        return new UsuarioAutenticado(atual.id(), atual.login(), atual.nome(), atual.perfis(), atual.permissoes(),
                hash, claims.getExpiraEm());
    }

    public LoginResponseDTO login(LoginRequestDTO request) {
        Usuario usuario = buscarParaLogin(request.getLogin()).orElse(null);

        // Login inexistente tambem paga o custo do PBKDF2, para o tempo de resposta nao revelar quem existe.
        String hash = usuario != null ? usuario.getSenhaHash() : HASH_FICTICIO;
        if (!PasswordUtil.verificar(request.getSenha(), hash) || usuario == null) {
            throw new TokenInvalidoException("Login ou senha invalidos");
        }

        // So informa que o usuario esta inativo a quem provou conhecer a senha.
        if (!Boolean.TRUE.equals(usuario.getAtivo())) {
            throw new RegraNegocioException("Usuario inativo");
        }

        return emitirToken(usuario.getLogin());
    }

    /** Emite um token com a situacao atual do usuario. Quem chama ja comprovou a identidade dele. */
    public LoginResponseDTO emitirToken(String login) {
        IdentidadeUsuario usuario = usuarioRepository.buscarIdentidade(login, "")
                .filter(IdentidadeUsuario::ativo)
                .orElseThrow(() -> new TokenInvalidoException("Usuario inativo ou inexistente"));
        String token = jwtUtil.gerarToken(usuario.login(), usuario.nome(), usuario.perfis(), usuario.versaoToken());
        return new LoginResponseDTO(token, appSettings.jwtExpiracaoSegundos(), usuario.nome(), usuario.perfis(),
                usuario.id(), usuario.login(), usuario.permissoes());
    }

    /** Encerra a sessao no servidor: o token apresentado deixa de ser aceito. */
    @Transactional
    public void logout(UsuarioAutenticado usuario) {
        usuarioRepository.revogarToken(usuario.getHashToken(), usuario.getExpiraEm());
    }

    /** Exato primeiro (cadastros antigos podem ter maiusculas); novos logins sao gravados em minusculas. */
    private Optional<Usuario> buscarParaLogin(String informado) {
        Optional<Usuario> exato = usuarioRepository.buscarPorLogin(informado);
        String normalizado = informado.trim().toLowerCase(Locale.ROOT);
        return exato.isPresent() || normalizado.equals(informado)
                ? exato
                : usuarioRepository.buscarPorLogin(normalizado);
    }
}
