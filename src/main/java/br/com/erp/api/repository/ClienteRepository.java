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

    /** Envia as alteracoes pendentes ao banco, o que tambem atualiza a versao da entidade. */
    public void sincronizar() {
        em.flush();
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
                        "SELECT c FROM Cliente c WHERE UPPER(c.nome) LIKE UPPER(:nome) ORDER BY c.nome, c.id",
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

    /**
     * @param status situacao (opcional)
     * @param busca  trecho do nome, do documento ou do e-mail (opcional)
     */
    public List<Cliente> listarPaginado(Cliente.StatusCliente status, String busca, int pagina, int tamanho) {
        return filtrar("SELECT c FROM Cliente c", " ORDER BY c.nome, c.id", status, busca, Cliente.class)
                .setFirstResult(pagina * tamanho).setMaxResults(tamanho).getResultList();
    }

    public long contarTodos(Cliente.StatusCliente status, String busca) {
        return filtrar("SELECT COUNT(c) FROM Cliente c", "", status, busca, Long.class).getSingleResult();
    }

    private <T> TypedQuery<T> filtrar(String selecao, String ordenacao, Cliente.StatusCliente status, String busca,
                                      Class<T> resultado) {
        StringBuilder jpql = new StringBuilder(selecao).append(" WHERE 1=1");
        boolean comBusca = busca != null && !busca.isBlank();
        if (status != null) {
            jpql.append(" AND c.status = :status");
        }
        if (comBusca) {
            jpql.append(" AND (LOWER(c.nome) LIKE LOWER(:busca) ESCAPE '!' OR c.cpfCnpj LIKE :busca ESCAPE '!'"
                    + " OR LOWER(c.email) LIKE LOWER(:busca) ESCAPE '!')");
        }
        TypedQuery<T> query = em.createQuery(jpql.append(ordenacao).toString(), resultado);
        if (status != null) {
            query.setParameter("status", status);
        }
        if (comBusca) {
            query.setParameter("busca", Buscas.contendo(busca));
        }
        return query;
    }
}
