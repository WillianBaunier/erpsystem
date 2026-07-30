package br.com.erp.api.repository;

import br.com.erp.api.entity.Cliente;

import javax.enterprise.context.ApplicationScoped;
import javax.persistence.EntityManager;
import javax.persistence.NoResultException;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class ClienteRepository {

    @PersistenceContext(unitName = "erpPU")
    private EntityManager em;

    public Cliente salvar(Cliente cliente) {
        if (cliente.getId() == null) {
            em.persist(cliente);
            return cliente;
        }
        return em.merge(cliente);
    }

    public Optional<Cliente> buscarPorId(Long id) {
        return Optional.ofNullable(em.find(Cliente.class, id));
    }

    public Optional<Cliente> buscarPorCpfCnpj(String cpfCnpj) {
        try {
            Cliente cliente = em.createQuery(
                            "SELECT c FROM Cliente c WHERE c.cpfCnpj = :cpfCnpj", Cliente.class)
                    .setParameter("cpfCnpj", cpfCnpj)
                    .getSingleResult();
            return Optional.of(cliente);
        } catch (NoResultException e) {
            return Optional.empty();
        }
    }

    public List<Cliente> buscarPorNome(String nome, int pagina, int tamanho) {
        return em.createQuery(
                        "SELECT c FROM Cliente c WHERE UPPER(c.nome) LIKE UPPER(:nome) ORDER BY c.nome",
                        Cliente.class)
                .setParameter("nome", "%" + nome + "%")
                .setFirstResult(pagina * tamanho)
                .setMaxResults(tamanho)
                .getResultList();
    }

    public long contarPorNome(String nome) {
        return em.createQuery(
                        "SELECT COUNT(c) FROM Cliente c WHERE UPPER(c.nome) LIKE UPPER(:nome)", Long.class)
                .setParameter("nome", "%" + nome + "%")
                .getSingleResult();
    }

    public List<Cliente> listarPaginado(Cliente.StatusCliente status, int pagina, int tamanho) {
        TypedQuery<Cliente> query;
        if (status != null) {
            query = em.createQuery(
                    "SELECT c FROM Cliente c WHERE c.status = :status ORDER BY c.nome", Cliente.class);
            query.setParameter("status", status);
        } else {
            query = em.createQuery("SELECT c FROM Cliente c ORDER BY c.nome", Cliente.class);
        }
        return query.setFirstResult(pagina * tamanho).setMaxResults(tamanho).getResultList();
    }

    public long contarTodos(Cliente.StatusCliente status) {
        if (status != null) {
            return em.createQuery("SELECT COUNT(c) FROM Cliente c WHERE c.status = :status", Long.class)
                    .setParameter("status", status)
                    .getSingleResult();
        }
        return em.createQuery("SELECT COUNT(c) FROM Cliente c", Long.class).getSingleResult();
    }
}
