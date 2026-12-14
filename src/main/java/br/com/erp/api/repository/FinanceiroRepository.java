package br.com.erp.api.repository;

import java.time.LocalDate;
import javax.persistence.TypedQuery;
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
        var query = consulta("SELECT f FROM Financeiro f", " ORDER BY f.vencimento, f.id",
                tipo, status, Financeiro.class);
        return query.setFirstResult(pagina * tamanho).setMaxResults(tamanho).getResultList();
    }

    public long contarTodos(Financeiro.TipoFinanceiro tipo, Financeiro.StatusFinanceiro status) {
        return consulta("SELECT COUNT(f) FROM Financeiro f", "", tipo, status, Long.class).getSingleResult();
    }

    /** ATRASADO e PENDENTE sao separados pelo vencimento (ver {@link Financeiro#statusEm}). */
    private <T> TypedQuery<T> consulta(String selecao, String ordenacao, Financeiro.TipoFinanceiro tipo,
                                       Financeiro.StatusFinanceiro status, Class<T> resultado) {
        StringBuilder jpql = new StringBuilder(selecao).append(" WHERE f.tipo = :tipo");
        boolean atrasados = status == Financeiro.StatusFinanceiro.ATRASADO;
        boolean pendentes = status == Financeiro.StatusFinanceiro.PENDENTE;
        if (atrasados) {
            jpql.append(" AND f.status IN (:status, :pendente) AND f.vencimento < :hoje");
        } else if (status != null) {
            jpql.append(" AND f.status = :status");
            if (pendentes) {
                jpql.append(" AND f.vencimento >= :hoje");
            }
        }

        TypedQuery<T> query = em.createQuery(jpql.append(ordenacao).toString(), resultado)
                .setParameter("tipo", tipo);
        if (status != null) {
            query.setParameter("status", status);
        }
        if (atrasados) {
            query.setParameter("pendente", Financeiro.StatusFinanceiro.PENDENTE);
        }
        if (atrasados || pendentes) {
            query.setParameter("hoje", LocalDate.now());
        }
        return query;
    }
}
