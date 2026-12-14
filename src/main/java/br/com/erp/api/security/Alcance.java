package br.com.erp.api.security;

import br.com.erp.api.entity.Perfil;
import br.com.erp.api.entity.Permissao;
import br.com.erp.api.entity.Usuario;
import br.com.erp.api.exception.AcessoNegadoException;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * "Alcance" de um usuario ou perfil: tudo o que ele pode fazer. Impede a escalada de privilegio com
 * uma unica regra: so se gerencia (cria, edita, desativa, redefine senha, concede) o que cabe no
 * proprio alcance. O perfil ADMINISTRADOR conta como um item a mais, para que nem quem receba todas
 * as permissoes do catalogo consiga agir sobre um administrador ou criar outro.
 */
public final class Alcance {

    private static final String MARCA_ADMINISTRADOR = "PERFIL:" + Perfil.ADMINISTRADOR;

    private Alcance() {
    }

    public static Set<String> de(Usuario usuario) {
        return de(usuario.getPerfis(), usuario.getPermissoesDiretas());
    }

    public static Set<String> de(Collection<Perfil> perfis, Collection<Permissao> diretas) {
        Set<String> alcance = new HashSet<>();
        perfis.forEach(p -> alcance.addAll(de(p)));
        diretas.forEach(p -> alcance.add(p.chave()));
        return alcance;
    }

    public static Set<String> de(Perfil perfil) {
        Set<String> alcance = new HashSet<>();
        perfil.getPermissoes().forEach(p -> alcance.add(p.chave()));
        if (perfil.isAdministrador()) {
            alcance.add(MARCA_ADMINISTRADOR);
        }
        return alcance;
    }

    public static Set<String> de(UsuarioAutenticado usuario) {
        Set<String> alcance = new HashSet<>(usuario.getPermissoes());
        if (usuario.isAdministrador()) {
            alcance.add(MARCA_ADMINISTRADOR);
        }
        return alcance;
    }

    /** @throws AcessoNegadoException com a mensagem informada, se algo do alvo estiver fora do alcance do ator */
    public static void exigir(Set<String> ator, Set<String> alvo, String mensagem) {
        if (!ator.containsAll(alvo)) {
            throw new AcessoNegadoException(mensagem);
        }
    }
}
