package br.com.erp.api.repository;

import br.com.erp.api.entity.Produto;

import javax.enterprise.context.ApplicationScoped;
import javax.persistence.EntityManager;
import javax.persistence.NoResultException;
import javax.persistence.PersistenceContext;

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

    public List<Produto> listarPaginado(String categoria, Boolean ativo, int pagina, int tamanho) {
        StringBuilder jpql = new StringBuilder("SELECT p FROM Produto p WHERE 1=1");
        if (categoria != null && !categoria.isBlank()) {
            jpql.append(" AND UPPER(p.categoria) = UPPER(:categoria)");
        }
        if (ativo != null) {
            jpql.append(" AND p.ativo = :ativo");
        }
        jpql.append(" ORDER BY p.descricao");

        var query = em.createQuery(jpql.toString(), Produto.class);
        if (categoria != null && !categoria.isBlank()) {
            query.setParameter("categoria", categoria);
        }
        if (ativo != null) {
            query.setParameter("ativo", ativo);
        }
        return query.setFirstResult(pagina * tamanho).setMaxResults(tamanho).getResultList();
    }

    public long contarTodos(String categoria, Boolean ativo) {
        StringBuilder jpql = new StringBuilder("SELECT COUNT(p) FROM Produto p WHERE 1=1");
        if (categoria != null && !categoria.isBlank()) {
            jpql.append(" AND UPPER(p.categoria) = UPPER(:categoria)");
        }
        if (ativo != null) {
            jpql.append(" AND p.ativo = :ativo");
        }
        var query = em.createQuery(jpql.toString(), Long.class);
        if (categoria != null && !categoria.isBlank()) {
            query.setParameter("categoria", categoria);
        }
        if (ativo != null) {
            query.setParameter("ativo", ativo);
        }
        return query.getSingleResult();
    }

    public List<Produto> listarSemEstoque() {
        return em.createQuery(
                        "SELECT p FROM Produto p WHERE p.quantidade <= p.estoqueMinimo AND p.ativo = true ORDER BY p.quantidade",
                        Produto.class)
                .getResultList();
    }
}
