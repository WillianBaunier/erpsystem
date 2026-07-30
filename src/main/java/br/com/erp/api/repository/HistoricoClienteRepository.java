package br.com.erp.api.repository;

import br.com.erp.api.entity.HistoricoAlteracaoCliente;

import javax.enterprise.context.ApplicationScoped;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import java.util.List;

@ApplicationScoped
public class HistoricoClienteRepository {

    @PersistenceContext(unitName = "erpPU")
    private EntityManager em;

    public void salvar(HistoricoAlteracaoCliente historico) {
        em.persist(historico);
    }

    public List<HistoricoAlteracaoCliente> buscarPorCliente(Long clienteId) {
        return em.createQuery(
                        "SELECT h FROM HistoricoAlteracaoCliente h WHERE h.clienteId = :clienteId ORDER BY h.dataHora DESC",
                        HistoricoAlteracaoCliente.class)
                .setParameter("clienteId", clienteId)
                .getResultList();
    }
}
