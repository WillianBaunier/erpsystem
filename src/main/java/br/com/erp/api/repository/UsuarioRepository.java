package br.com.erp.api.repository;

import br.com.erp.api.entity.Perfil;
import br.com.erp.api.entity.Usuario;

import javax.enterprise.context.ApplicationScoped;
import javax.persistence.EntityManager;
import javax.persistence.NoResultException;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@ApplicationScoped
public class UsuarioRepository {

    private static final String CONSULTA_IDENTIDADE =
            "SELECT u.id, u.login, u.nome, u.ativo, u.versao_token, " +
            "  (SELECT string_agg(p.nome, ',') FROM usuario_permissao up " +
            "     JOIN permissao p ON p.id = up.permissao_id WHERE up.usuario_id = u.id) AS perfis, " +
            "  (SELECT string_agg(c.modulo || ':' || c.operacao, ',') FROM (" +
            "      SELECT po.modulo, po.operacao FROM perfil_operacao po " +
            "        JOIN usuario_permissao up ON up.permissao_id = po.permissao_id WHERE up.usuario_id = u.id " +
            "      UNION " +
            "      SELECT uo.modulo, uo.operacao FROM usuario_operacao uo WHERE uo.usuario_id = u.id) c) AS permissoes, " +
            "  EXISTS (SELECT 1 FROM token_revogado t WHERE t.hash = :hash) AS revogado " +
            "FROM usuario u WHERE u.login = :login";

    @PersistenceContext(unitName = "erpPU")
    private EntityManager em;

    public Usuario salvar(Usuario usuario) {
        if (usuario.getId() == null) {
            em.persist(usuario);
            return usuario;
        }
        return em.merge(usuario);
    }

    /** Envia as alteracoes pendentes ao banco, para as consultas seguintes e a versao ja as refletirem. */
    public void sincronizar() {
        em.flush();
    }

    public Optional<Usuario> buscarPorId(Long id) {
        return Optional.ofNullable(em.find(Usuario.class, id));
    }

    public Optional<Usuario> buscarPorLogin(String login) {
        try {
            return Optional.of(em.createQuery(
                            "SELECT u FROM Usuario u WHERE u.login = :login", Usuario.class)
                    .setParameter("login", login)
                    .getSingleResult());
        } catch (NoResultException e) {
            return Optional.empty();
        }
    }

    /** Cadastros antigos podem ter logins que so diferem por maiusculas: prefere a grafia exata. */
    public Optional<Usuario> buscarPorLoginSemCaixa(String login) {
        return em.createQuery("SELECT u FROM Usuario u WHERE LOWER(u.login) = LOWER(:login) "
                        + "ORDER BY CASE WHEN u.login = :login THEN 0 ELSE 1 END, u.id", Usuario.class)
                .setParameter("login", login)
                .setMaxResults(1)
                .getResultStream().findFirst();
    }

    /** Situacao, perfis e permissoes efetivas em uma unica ida ao banco (executada em toda requisicao). */
    public Optional<IdentidadeUsuario> buscarIdentidade(String login, String hashToken) {
        List<?> linhas = em.createNativeQuery(CONSULTA_IDENTIDADE)
                .setParameter("login", login)
                .setParameter("hash", hashToken)
                .getResultList();
        if (linhas.isEmpty()) {
            return Optional.empty();
        }
        Object[] l = (Object[]) linhas.get(0);
        return Optional.of(new IdentidadeUsuario(((Number) l[0]).longValue(), (String) l[1], (String) l[2],
                (Boolean) l[3], ((Number) l[4]).intValue(), separar(l[5]), separar(l[6]), (Boolean) l[7]));
    }

    private static Set<String> separar(Object agregado) {
        return agregado == null ? Set.of() : Set.of(agregado.toString().split(","));
    }

    /**
     * @param busca    trecho do nome ou do login (opcional)
     * @param ativo    situacao (opcional)
     * @param perfilId perfil associado (opcional)
     */
    public List<Usuario> listarPaginado(String busca, Boolean ativo, Long perfilId, int pagina, int tamanho) {
        List<Long> ids = filtrar("SELECT u.id FROM Usuario u", " ORDER BY u.nome, u.id",
                busca, ativo, perfilId, Long.class)
                .setFirstResult(pagina * tamanho).setMaxResults(tamanho).getResultList();
        if (ids.isEmpty()) {
            return List.of();
        }
        // os perfis vem junto, em uma segunda consulta, para nao haver uma consulta por usuario listado
        return em.createQuery("SELECT DISTINCT u FROM Usuario u LEFT JOIN FETCH u.perfis WHERE u.id IN :ids "
                        + "ORDER BY u.nome, u.id", Usuario.class)
                .setParameter("ids", ids)
                .getResultList();
    }

    public long contarTodos(String busca, Boolean ativo, Long perfilId) {
        return filtrar("SELECT COUNT(u) FROM Usuario u", "", busca, ativo, perfilId, Long.class).getSingleResult();
    }

    private <T> TypedQuery<T> filtrar(String selecao, String ordenacao, String busca, Boolean ativo, Long perfilId,
                                      Class<T> resultado) {
        StringBuilder jpql = new StringBuilder(selecao).append(" WHERE 1=1");
        boolean comBusca = busca != null && !busca.isBlank();
        if (comBusca) {
            jpql.append(" AND (LOWER(u.nome) LIKE LOWER(:busca) ESCAPE '!' OR LOWER(u.login) LIKE LOWER(:busca) ESCAPE '!')");
        }
        if (ativo != null) {
            jpql.append(" AND u.ativo = :ativo");
        }
        if (perfilId != null) {
            jpql.append(" AND EXISTS (SELECT p.id FROM u.perfis p WHERE p.id = :perfilId)");
        }
        TypedQuery<T> query = em.createQuery(jpql.append(ordenacao).toString(), resultado);
        if (comBusca) {
            query.setParameter("busca", Buscas.contendo(busca));
        }
        if (ativo != null) {
            query.setParameter("ativo", ativo);
        }
        if (perfilId != null) {
            query.setParameter("perfilId", perfilId);
        }
        return query;
    }

    /**
     * Serializa as mudancas de usuarios, perfis e permissoes travando a linha do perfil ADMINISTRADOR
     * ate o fim da transacao. Sem isso, dois administradores desativando um ao outro ao mesmo tempo
     * passariam os dois pela verificacao e deixariam o sistema sem administrador.
     */
    public void travarControleDeAcesso() {
        em.createNativeQuery("SELECT id FROM permissao WHERE nome = :nome FOR UPDATE")
                .setParameter("nome", Perfil.ADMINISTRADOR)
                .getResultList();
    }

    public long contarPorSituacao(boolean ativo) {
        return em.createQuery("SELECT COUNT(u) FROM Usuario u WHERE u.ativo = :ativo", Long.class)
                .setParameter("ativo", ativo)
                .getSingleResult();
    }

    public long contarAdministradoresAtivos() {
        return em.createQuery("SELECT COUNT(DISTINCT u) FROM Usuario u JOIN u.perfis p "
                        + "WHERE u.ativo = true AND p.nome = :nome", Long.class)
                .setParameter("nome", Perfil.ADMINISTRADOR)
                .getSingleResult();
    }

    public void revogarToken(String hash, Instant expiraEm) {
        em.createNativeQuery("DELETE FROM token_revogado WHERE expira_em < now()").executeUpdate();
        em.createNativeQuery("INSERT INTO token_revogado (hash, expira_em) "
                        + "VALUES (:hash, to_timestamp(:expira)) ON CONFLICT DO NOTHING")
                .setParameter("hash", hash)
                .setParameter("expira", (double) expiraEm.getEpochSecond())
                .executeUpdate();
    }
}
