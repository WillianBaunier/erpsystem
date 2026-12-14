package br.com.erp.api.repository;

import br.com.erp.api.entity.Perfil;

import javax.enterprise.context.ApplicationScoped;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class PerfilRepository {

    @PersistenceContext(unitName = "erpPU")
    private EntityManager em;

    public Perfil salvar(Perfil perfil) {
        if (perfil.getId() == null) {
            em.persist(perfil);
            return perfil;
        }
        return em.merge(perfil);
    }

    public void sincronizar() {
        em.flush();
    }

    public void excluir(Perfil perfil) {
        em.remove(perfil);
    }

    public Optional<Perfil> buscarPorId(Long id) {
        return Optional.ofNullable(em.find(Perfil.class, id));
    }

    public List<Perfil> listarComPermissoes() {
        return em.createQuery("SELECT DISTINCT p FROM Perfil p LEFT JOIN FETCH p.permissoes ORDER BY p.nome",
                Perfil.class).getResultList();
    }

    public List<Perfil> buscarPorIds(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        return em.createQuery("SELECT DISTINCT p FROM Perfil p LEFT JOIN FETCH p.permissoes WHERE p.id IN :ids",
                        Perfil.class)
                .setParameter("ids", ids)
                .getResultList();
    }

    public Optional<Long> buscarIdPorNome(String nome) {
        return em.createQuery("SELECT p.id FROM Perfil p WHERE LOWER(p.nome) = LOWER(:nome)", Long.class)
                .setParameter("nome", nome)
                .getResultStream().findFirst();
    }

    /** Quantidade de usuarios por id de perfil. Perfis sem usuarios nao aparecem no mapa. */
    public Map<Long, Long> contarUsuariosPorPerfil() {
        Map<Long, Long> totais = new HashMap<>();
        em.createQuery("SELECT p.id, COUNT(u) FROM Usuario u JOIN u.perfis p GROUP BY p.id", Object[].class)
                .getResultList()
                .forEach(l -> totais.put((Long) l[0], (Long) l[1]));
        return totais;
    }
}
