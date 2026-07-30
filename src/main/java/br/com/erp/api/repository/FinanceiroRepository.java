package br.com.erp.api.repository;

import br.com.erp.api.entity.Financeiro;

import javax.enterprise.context.ApplicationScoped;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class FinanceiroRepository {

    @PersistenceContext(unitName = "erpPU")
    private EntityManager em;

    public Financeiro salvar(Financeiro financeiro) {
        if (financeiro.getId() == null) {
            em.persist(financeiro);
            return financeiro;
        }
        return em.merge(financeiro);
    }

    public Optional<Financeiro> buscarPorId(Long id) {
        return Optional.ofNullable(em.find(Financeiro.class, id));
    }

    public List<Financeiro> listarPaginado(Financeiro.TipoFinanceiro tipo, Financeiro.StatusFinanceiro status,
                                            int pagina, int tamanho) {
        StringBuilder jpql = new StringBuilder("SELECT f FROM Financeiro f WHERE f.tipo = :tipo");
        if (status != null) {
            jpql.append(" AND f.status = :status");
        }
        jpql.append(" ORDER BY f.vencimento");

        var query = em.createQuery(jpql.toString(), Financeiro.class).setParameter("tipo", tipo);
        if (status != null) {
            query.setParameter("status", status);
        }
        return query.setFirstResult(pagina * tamanho).setMaxResults(tamanho).getResultList();
    }

    public long contarTodos(Financeiro.TipoFinanceiro tipo, Financeiro.StatusFinanceiro status) {
        StringBuilder jpql = new StringBuilder("SELECT COUNT(f) FROM Financeiro f WHERE f.tipo = :tipo");
        if (status != null) {
            jpql.append(" AND f.status = :status");
        }
        var query = em.createQuery(jpql.toString(), Long.class).setParameter("tipo", tipo);
        if (status != null) {
            query.setParameter("status", status);
        }
        return query.getSingleResult();
    }
}
