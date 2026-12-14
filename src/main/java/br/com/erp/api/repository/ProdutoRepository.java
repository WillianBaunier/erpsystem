package br.com.erp.api.repository;

import br.com.erp.api.entity.Produto;

import javax.enterprise.context.ApplicationScoped;
import javax.persistence.EntityManager;
import javax.persistence.NoResultException;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class ProdutoRepository {

    @PersistenceContext(unitName = "erpPU")
    private EntityManager em;

    public Produto salvar(Produto produto) {
        if (produto.getId() == null) {
            em.persist(produto);
            return produto;
        }
        return em.merge(produto);
    }

    /** Envia as alteracoes pendentes ao banco, antecipando erros que so surgiriam no commit. */
    public void sincronizar() {
        em.flush();
    }

    public Optional<Produto> buscarPorId(Long id) {
        return Optional.ofNullable(em.find(Produto.class, id));
    }

    public Optional<Produto> buscarPorCodigo(String codigo) {
        try {
            return Optional.of(em.createQuery(
                            "SELECT p FROM Produto p WHERE p.codigo = :codigo", Produto.class)
                    .setParameter("codigo", codigo)
                    .getSingleResult());
        } catch (NoResultException e) {
            return Optional.empty();
        }
    }

    /**
     * @param categoria categoria exata, sem diferenciar maiusculas (opcional)
     * @param ativo     situacao (opcional)
     * @param busca     trecho do codigo ou da descricao (opcional)
     */
    public List<Produto> listarPaginado(String categoria, Boolean ativo, String busca, int pagina, int tamanho) {
        return filtrar("SELECT p FROM Produto p", " ORDER BY p.descricao, p.id", categoria, ativo, busca, Produto.class)
                .setFirstResult(pagina * tamanho).setMaxResults(tamanho).getResultList();
    }

    public long contarTodos(String categoria, Boolean ativo, String busca) {
        return filtrar("SELECT COUNT(p) FROM Produto p", "", categoria, ativo, busca, Long.class).getSingleResult();
    }

    private <T> TypedQuery<T> filtrar(String selecao, String ordenacao, String categoria, Boolean ativo, String busca,
                                      Class<T> resultado) {
        StringBuilder jpql = new StringBuilder(selecao).append(" WHERE 1=1");
        boolean comCategoria = categoria != null && !categoria.isBlank();
        boolean comBusca = busca != null && !busca.isBlank();
        if (comCategoria) {
            jpql.append(" AND UPPER(p.categoria) = UPPER(:categoria)");
        }
        if (ativo != null) {
            jpql.append(" AND p.ativo = :ativo");
        }
        if (comBusca) {
            jpql.append(" AND (LOWER(p.descricao) LIKE LOWER(:busca) ESCAPE '!'"
                    + " OR LOWER(p.codigo) LIKE LOWER(:busca) ESCAPE '!')");
        }
        TypedQuery<T> query = em.createQuery(jpql.append(ordenacao).toString(), resultado);
        if (comCategoria) {
            query.setParameter("categoria", categoria);
        }
        if (ativo != null) {
            query.setParameter("ativo", ativo);
        }
        if (comBusca) {
            query.setParameter("busca", Buscas.contendo(busca));
        }
        return query;
    }

    public List<Produto> listarSemEstoque() {
        return em.createQuery(
                        "SELECT p FROM Produto p WHERE p.quantidade <= p.estoqueMinimo AND p.ativo = true ORDER BY p.quantidade",
                        Produto.class)
                .getResultList();
    }
}
