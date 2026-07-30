package br.com.erp.api.service;

import br.com.erp.api.config.AppSettings;
import br.com.erp.api.dto.LoginRequestDTO;
import br.com.erp.api.dto.LoginResponseDTO;
import br.com.erp.api.entity.Permissao;
import br.com.erp.api.entity.Usuario;
import br.com.erp.api.exception.RegraNegocioException;
import br.com.erp.api.exception.TokenInvalidoException;
import br.com.erp.api.repository.UsuarioRepository;
import br.com.erp.api.security.JwtUtil;
import br.com.erp.api.util.PasswordUtil;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;

import java.util.Set;
import java.util.stream.Collectors;

@ApplicationScoped
public class AuthService {

    @Inject
    private UsuarioRepository usuarioRepository;

    @Inject
    private JwtUtil jwtUtil;

    @Inject
    private AppSettings appSettings;

    public LoginResponseDTO login(LoginRequestDTO request) {
        Usuario usuario = usuarioRepository.buscarPorLogin(request.getLogin())
                .orElseThrow(() -> new TokenInvalidoException("Login ou senha invalidos"));

        if (!Boolean.TRUE.equals(usuario.getAtivo())) {
            throw new RegraNegocioException("Usuario inativo");
        }

        if (!PasswordUtil.verificar(request.getSenha(), usuario.getSenhaHash())) {
            throw new TokenInvalidoException("Login ou senha invalidos");
        }

        Set<String> perfis = usuario.getPermissoes().stream()
                .map(Permissao::getNome)
                .map(Enum::name)
                .collect(Collectors.toSet());

        String token = jwtUtil.gerarToken(usuario.getLogin(), usuario.getNome(), perfis);

        return new LoginResponseDTO(token, appSettings.jwtExpiracaoSegundos(), usuario.getNome(), perfis);
    }
}
