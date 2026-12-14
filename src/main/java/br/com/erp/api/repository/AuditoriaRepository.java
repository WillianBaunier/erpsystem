package br.com.erp.api.repository;

import br.com.erp.api.dto.ContagemAuditoriaDTO;
import br.com.erp.api.dto.UsoDTO;
import br.com.erp.api.entity.RegistroAuditoria;

import javax.enterprise.context.ApplicationScoped;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.Query;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Inclusao e consulta da auditoria. Nao ha alteracao nem exclusao: o banco tambem as recusa. */
@ApplicationScoped
public class AuditoriaRepository {

    private static final String POR_RESULTADO = "COUNT(*) AS total, "
            + "COUNT(*) FILTER (WHERE resultado = 'SUCESSO') AS sucesso, "
            + "COUNT(*) FILTER (WHERE resultado = 'FALHA') AS falha, "
            + "COUNT(*) FILTER (WHERE resultado = 'NEGADO') AS negado";

    private static final String CONSULTAS = "COUNT(*) FILTER (WHERE operacao IN ('VISUALIZAR', 'EXPORTAR')) AS consultas";
    private static final String ALTERACOES = "COUNT(*) FILTER (WHERE operacao IN ('INCLUIR', 'EDITAR', 'EXCLUIR')) AS alteracoes";

    /** Operacoes concluidas nos modulos do sistema: entradas, saidas, falhas e negacoes nao contam como uso. */
    private static final String CONDICAO_USO = " FROM auditoria WHERE resultado = 'SUCESSO' "
            + "AND modulo <> 'AUTENTICACAO' AND data_hora >= :inicio AND data_hora < :fim ";

    /** Dia no fuso do servidor, e nao em UTC: uma venda das 22h pertence ao proprio dia. */
    private static final String DIA = "CAST(data_hora AT TIME ZONE :fuso AS DATE)";

    /** Colunas pelas quais os indicadores podem ser agrupados. */
    public enum Agrupamento {
        OPERACAO("operacao"), MODULO("modulo"), USUARIO("COALESCE(usuario_login, '')");

        private final String expressao;

        Agrupamento(String expressao) {
            this.expressao = expressao;
        }
    }

    @PersistenceContext(unitName = "erpPU")
    private EntityManager em;

    public void gravar(RegistroAuditoria registro) {
        em.persist(registro);
    }

    public Optional<RegistroAuditoria> buscarPorId(Long id) {
        return Optional.ofNullable(em.find(RegistroAuditoria.class, id));
    }

    public Optional<Instant> ultimoAcesso(Long usuarioId) {
        return Optional.ofNullable(em.createQuery("SELECT MAX(r.dataHora) FROM RegistroAuditoria r "
                        + "WHERE r.usuarioId = :id AND r.operacao = :operacao AND r.resultado = :resultado", Instant.class)
                .setParameter("id", usuarioId)
                .setParameter("operacao", RegistroAuditoria.OperacaoAuditada.LOGIN)
                .setParameter("resultado", RegistroAuditoria.Resultado.SUCESSO)
                .getSingleResult());
    }

    @SuppressWarnings("unchecked")
    public List<RegistroAuditoria> listarPaginado(FiltroAuditoria filtro, int pagina, int tamanho) {
        Map<String, Object> parametros = new HashMap<>();
        Query consulta = em.createNativeQuery("SELECT * FROM auditoria" + onde(filtro, parametros)
                + " ORDER BY data_hora DESC, id DESC", RegistroAuditoria.class);
        return preparar(consulta, parametros).setFirstResult(pagina * tamanho).setMaxResults(tamanho).getResultList();
    }

    /** Total geral e por resultado. */
    public ContagemAuditoriaDTO contar(FiltroAuditoria filtro) {
        Map<String, Object> parametros = new HashMap<>();
        Query consulta = em.createNativeQuery("SELECT NULL AS chave, " + POR_RESULTADO + " FROM auditoria"
                + onde(filtro, parametros));
        return paraContagem((Object[]) preparar(consulta, parametros).getSingleResult());
    }

    /** Usuarios identificados e enderecos IP distintos, nesta ordem. */
    public long[] contarDistintos(FiltroAuditoria filtro) {
        Map<String, Object> parametros = new HashMap<>();
        Query consulta = em.createNativeQuery("SELECT COUNT(DISTINCT usuario_id) AS usuarios, COUNT(DISTINCT ip) AS ips FROM auditoria"
                + onde(filtro, parametros));
        Object[] linha = (Object[]) preparar(consulta, parametros).getSingleResult();
        return new long[]{numero(linha[0]), numero(linha[1])};
    }

    public List<ContagemAuditoriaDTO> agrupar(FiltroAuditoria filtro, Agrupamento agrupamento, int limite) {
        Map<String, Object> parametros = new HashMap<>();
        Query consulta = em.createNativeQuery("SELECT " + agrupamento.expressao + " AS chave, " + POR_RESULTADO
                + " FROM auditoria" + onde(filtro, parametros) + " GROUP BY 1 ORDER BY 2 DESC, 1");
        return linhas(preparar(consulta, parametros).setMaxResults(limite)).stream()
                .map(AuditoriaRepository::paraContagem).toList();
    }

    /** Somente os dias com registros; a chave e a data yyyy-MM-dd. */
    public List<ContagemAuditoriaDTO> agruparPorDia(FiltroAuditoria filtro) {
        Map<String, Object> parametros = new HashMap<>();
        Query consulta = em.createNativeQuery("SELECT " + DIA + " AS chave, " + POR_RESULTADO + " FROM auditoria"
                + onde(filtro, parametros) + " GROUP BY 1 ORDER BY 1");
        parametros.put("fuso", ZoneId.systemDefault().getId());
        return linhas(preparar(consulta, parametros)).stream().map(AuditoriaRepository::paraContagem).toList();
    }

    /** Uso total do periodo (chave nula). */
    public UsoDTO uso(Instant inicio, Instant fim) {
        return consultarUso("NULL", "", inicio, fim, Map.of()).get(0);
    }

    public List<UsoDTO> usoPorModulo(Instant inicio, Instant fim) {
        return consultarUso("modulo", "GROUP BY 1 ORDER BY COUNT(*) DESC, 1", inicio, fim, Map.of());
    }

    /** Somente os dias com uso; a chave e a data yyyy-MM-dd. */
    public List<UsoDTO> usoPorDia(Instant inicio, Instant fim) {
        return consultarUso(DIA, "GROUP BY 1 ORDER BY 1", inicio, fim, Map.of("fuso", ZoneId.systemDefault().getId()));
    }

    private List<UsoDTO> consultarUso(String chave, String sufixo, Instant inicio, Instant fim,
                                      Map<String, Object> extras) {
        Map<String, Object> parametros = new HashMap<>(extras);
        parametros.put("inicio", Timestamp.from(inicio));
        parametros.put("fim", Timestamp.from(fim));
        Query consulta = em.createNativeQuery("SELECT " + chave + " AS chave, " + CONSULTAS + ", " + ALTERACOES
                + ", COUNT(DISTINCT usuario_id) AS usuarios" + CONDICAO_USO + sufixo);
        return linhas(preparar(consulta, parametros)).stream()
                .map(l -> new UsoDTO(texto(l[0]), numero(l[1]), numero(l[2]), numero(l[3])))
                .toList();
    }

    private static String onde(FiltroAuditoria f, Map<String, Object> parametros) {
        StringBuilder sql = new StringBuilder(" WHERE 1=1");
        if (f.usuario() != null && !f.usuario().isBlank()) {
            sql.append(" AND LOWER(usuario_login) LIKE LOWER(:usuario) ESCAPE '!'");
            parametros.put("usuario", Buscas.contendo(f.usuario()));
        }
        if (f.inicio() != null) {
            sql.append(" AND data_hora >= :inicio");
            parametros.put("inicio", Timestamp.from(f.inicio()));
        }
        if (f.fim() != null) {
            sql.append(" AND data_hora < :fim");
            parametros.put("fim", Timestamp.from(f.fim()));
        }
        if (f.operacao() != null) {
            sql.append(" AND operacao = :operacao");
            parametros.put("operacao", f.operacao().name());
        }
        if (f.modulo() != null) {
            sql.append(" AND modulo = :modulo");
            parametros.put("modulo", f.modulo());
        }
        if (f.resultado() != null) {
            sql.append(" AND resultado = :resultado");
            parametros.put("resultado", f.resultado().name());
        }
        return sql.toString();
    }

    private static Query preparar(Query consulta, Map<String, Object> parametros) {
        parametros.forEach(consulta::setParameter);
        return consulta;
    }

    @SuppressWarnings("unchecked")
    private static List<Object[]> linhas(Query consulta) {
        return consulta.getResultList();
    }

    private static ContagemAuditoriaDTO paraContagem(Object[] l) {
        return new ContagemAuditoriaDTO(texto(l[0]), numero(l[1]), numero(l[2]), numero(l[3]), numero(l[4]));
    }

    private static String texto(Object valor) {
        return valor == null ? null : valor.toString();
    }

    private static long numero(Object valor) {
        return ((Number) valor).longValue();
    }
}
