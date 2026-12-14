package br.com.erp.api.repository;

import br.com.erp.api.entity.Pedido;

import javax.enterprise.context.ApplicationScoped;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class PedidoRepository {

    @PersistenceContext(unitName = "erpPU")
    private EntityManager em;

    public Pedido salvar(Pedido pedido) {
        if (pedido.getNumero() == null) {
            em.persist(pedido);
            return pedido;
        }
        // merge de um pedido ja gerenciado copia os itens novos e deixa o original transiente na lista
        // (TransientObjectException no commit). O flush persiste os itens por cascata e preenche os ids.
        Pedido gerenciado = em.contains(pedido) ? pedido : em.merge(pedido);
        em.flush();
        return gerenciado;
    }

    public Optional<Pedido> buscarPorNumero(Long numero) {
        return Optional.ofNullable(em.find(Pedido.class, numero));
    }

    public List<Pedido> listarPaginado(Long clienteId, Pedido.StatusPedido status, int pagina, int tamanho) {
        StringBuilder jpql = new StringBuilder("SELECT p FROM Pedido p WHERE 1=1");
        if (clienteId != null) {
            jpql.append(" AND p.cliente.id = :clienteId");
        }
        if (status != null) {
            jpql.append(" AND p.status = :status");
        }
        jpql.append(" ORDER BY p.data DESC, p.numero DESC");

        var query = em.createQuery(jpql.toString(), Pedido.class);
        if (clienteId != null) {
            query.setParameter("clienteId", clienteId);
        }
        if (status != null) {
            query.setParameter("status", status);
        }
        return query.setFirstResult(pagina * tamanho).setMaxResults(tamanho).getResultList();
    }

    public long contarTodos(Long clienteId, Pedido.StatusPedido status) {
        StringBuilder jpql = new StringBuilder("SELECT COUNT(p) FROM Pedido p WHERE 1=1");
        if (clienteId != null) {
            jpql.append(" AND p.cliente.id = :clienteId");
        }
        if (status != null) {
            jpql.append(" AND p.status = :status");
        }
        var query = em.createQuery(jpql.toString(), Long.class);
        if (clienteId != null) {
            query.setParameter("clienteId", clienteId);
        }
        if (status != null) {
            query.setParameter("status", status);
        }
        return query.getSingleResult();
    }
}
