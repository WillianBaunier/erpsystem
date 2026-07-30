package br.com.erp.api.service;

import br.com.erp.api.dto.*;
import br.com.erp.api.entity.Produto;
import br.com.erp.api.repository.RelatorioRepository;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;

import java.time.LocalDate;
import java.util.List;

@ApplicationScoped
public class RelatorioService {

    @Inject
    private RelatorioRepository relatorioRepository;

    public List<ProdutoVendidoDTO> produtosVendidos(LocalDate inicio, LocalDate fim) {
        return relatorioRepository.produtosVendidos(inicio, fim);
    }

    public List<TopClienteDTO> topClientes(LocalDate inicio, LocalDate fim, Integer limite) {
        return relatorioRepository.topClientes(inicio, fim, limite != null ? limite : 10);
    }

    public FaturamentoDTO faturamento(LocalDate inicio, LocalDate fim) {
        long totalPedidos = relatorioRepository.totalPedidosFinalizados(inicio, fim);
        return new FaturamentoDTO(inicio, fim, totalPedidos, relatorioRepository.faturamentoTotal(inicio, fim));
    }

    public FluxoCaixaDTO fluxoCaixa(LocalDate inicio, LocalDate fim) {
        return new FluxoCaixaDTO(
                inicio, fim,
                relatorioRepository.totalEntradasCaixa(inicio, fim),
                relatorioRepository.totalSaidasCaixa(inicio, fim)
        );
    }

    public List<ProdutoSemEstoqueDTO> produtosSemEstoque() {
        return relatorioRepository.produtosSemEstoque().stream()
                .map(this::paraProdutoSemEstoqueDTO)
                .toList();
    }

    private ProdutoSemEstoqueDTO paraProdutoSemEstoqueDTO(Produto p) {
        return new ProdutoSemEstoqueDTO(p.getId(), p.getCodigo(), p.getDescricao(), p.getQuantidade(), p.getEstoqueMinimo());
    }
}
