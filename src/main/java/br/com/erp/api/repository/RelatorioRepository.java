package br.com.erp.api.repository;

import br.com.erp.api.dto.ProdutoVendidoDTO;
import br.com.erp.api.dto.TopClienteDTO;
import br.com.erp.api.entity.Financeiro;
import br.com.erp.api.entity.Pedido;
import br.com.erp.api.entity.Produto;

import javax.enterprise.context.ApplicationScoped;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@ApplicationScoped
public class RelatorioRepository {

    @PersistenceContext(unitName = "erpPU")
    private EntityManager em;

    public List<ProdutoVendidoDTO> produtosVendidos(LocalDate inicio, LocalDate fim) {
        List<Object[]> linhas = em.createQuery(
                        "SELECT p.codigo, p.descricao, SUM(i.quantidade), SUM(i.subtotal) " +
                                "FROM ItemPedido i JOIN i.produto p JOIN i.pedido ped " +
                                "WHERE ped.status = :status AND ped.data >= :inicio AND ped.data < :fim " +
                                "GROUP BY p.codigo, p.descricao " +
                                "ORDER BY SUM(i.quantidade) DESC",
                        Object[].class)
                .setParameter("status", Pedido.StatusPedido.FINALIZADO)
                .setParameter("inicio", inicio.atStartOfDay())
                .setParameter("fim", fim.plusDays(1).atStartOfDay())
                .getResultList();

        return linhas.stream()
                .map(l -> new ProdutoVendidoDTO((String) l[0], (String) l[1], (Long) l[2], (BigDecimal) l[3]))
                .toList();
    }

    public List<TopClienteDTO> topClientes(LocalDate inicio, LocalDate fim, int limite) {
        List<Object[]> linhas = em.createQuery(
                        "SELECT c.id, c.nome, COUNT(p), SUM(p.valorTotal) " +
                                "FROM Pedido p JOIN p.cliente c " +
                                "WHERE p.status = :status AND p.data >= :inicio AND p.data < :fim " +
                                "GROUP BY c.id, c.nome " +
                                "ORDER BY SUM(p.valorTotal) DESC",
                        Object[].class)
                .setParameter("status", Pedido.StatusPedido.FINALIZADO)
                .setParameter("inicio", inicio.atStartOfDay())
                .setParameter("fim", fim.plusDays(1).atStartOfDay())
                .setMaxResults(limite)
                .getResultList();

        return linhas.stream()
                .map(l -> new TopClienteDTO((Long) l[0], (String) l[1], (Long) l[2], (BigDecimal) l[3]))
                .toList();
    }

    public BigDecimal faturamentoTotal(LocalDate inicio, LocalDate fim) {
        BigDecimal total = em.createQuery(
                        "SELECT SUM(p.valorTotal) FROM Pedido p " +
                                "WHERE p.status = :status AND p.data >= :inicio AND p.data < :fim",
                        BigDecimal.class)
                .setParameter("status", Pedido.StatusPedido.FINALIZADO)
                .setParameter("inicio", inicio.atStartOfDay())
                .setParameter("fim", fim.plusDays(1).atStartOfDay())
                .getSingleResult();
        return total != null ? total : BigDecimal.ZERO;
    }

    public long totalPedidosFinalizados(LocalDate inicio, LocalDate fim) {
        return em.createQuery(
                        "SELECT COUNT(p) FROM Pedido p " +
                                "WHERE p.status = :status AND p.data >= :inicio AND p.data < :fim",
                        Long.class)
                .setParameter("status", Pedido.StatusPedido.FINALIZADO)
                .setParameter("inicio", inicio.atStartOfDay())
                .setParameter("fim", fim.plusDays(1).atStartOfDay())
                .getSingleResult();
    }

    /** Entradas de caixa: contas a receber PAGAS no periodo (baseado na data de pagamento). */
    public BigDecimal totalEntradasCaixa(LocalDate inicio, LocalDate fim) {
        return totalPago(Financeiro.TipoFinanceiro.A_RECEBER, inicio, fim);
    }

    /** Saidas de caixa: contas a pagar PAGAS no periodo. */
    public BigDecimal totalSaidasCaixa(LocalDate inicio, LocalDate fim) {
        return totalPago(Financeiro.TipoFinanceiro.A_PAGAR, inicio, fim);
    }

    private BigDecimal totalPago(Financeiro.TipoFinanceiro tipo, LocalDate inicio, LocalDate fim) {
        LocalDateTime inicioDT = inicio.atStartOfDay();
        LocalDateTime fimDT = fim.plusDays(1).atStartOfDay();
        BigDecimal total = em.createQuery(
                        "SELECT SUM(f.valor) FROM Financeiro f " +
                                "WHERE f.tipo = :tipo AND f.status = :status " +
                                "AND f.dataPagamento >= :inicio AND f.dataPagamento < :fim",
                        BigDecimal.class)
                .setParameter("tipo", tipo)
                .setParameter("status", Financeiro.StatusFinanceiro.PAGO)
                .setParameter("inicio", inicioDT)
                .setParameter("fim", fimDT)
                .getSingleResult();
        return total != null ? total : BigDecimal.ZERO;
    }

    public List<Produto> produtosSemEstoque() {
        return em.createQuery(
                        "SELECT p FROM Produto p WHERE p.ativo = true AND p.quantidade <= p.estoqueMinimo " +
                                "ORDER BY p.quantidade",
                        Produto.class)
                .getResultList();
    }
}
