package br.com.erp.api.service;

import br.com.erp.api.util.Datas;
import br.com.erp.api.config.AppSettings;
import br.com.erp.api.exception.RequisicaoInvalidaException;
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

    @Inject
    private AppSettings appSettings;

    public List<ProdutoVendidoDTO> produtosVendidos(LocalDate inicio, LocalDate fim) {
        validarPeriodo(inicio, fim);
        return relatorioRepository.produtosVendidos(inicio, fim);
    }

    public List<TopClienteDTO> topClientes(LocalDate inicio, LocalDate fim, Integer limite) {
        validarPeriodo(inicio, fim);
        if (limite != null && limite < 1) {
            throw new RequisicaoInvalidaException("Parametro 'limite' deve ser maior que zero");
        }
        int efetivo = limite != null
                ? Math.min(limite, appSettings.tamanhoPaginaMaximo())
                : appSettings.limiteTopClientes();
        return relatorioRepository.topClientes(inicio, fim, efetivo);
    }

    public FaturamentoDTO faturamento(LocalDate inicio, LocalDate fim) {
        validarPeriodo(inicio, fim);
        long totalPedidos = relatorioRepository.totalPedidosFinalizados(inicio, fim);
        return new FaturamentoDTO(inicio, fim, totalPedidos, relatorioRepository.faturamentoTotal(inicio, fim));
    }

    public FluxoCaixaDTO fluxoCaixa(LocalDate inicio, LocalDate fim) {
        validarPeriodo(inicio, fim);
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

    private void validarPeriodo(LocalDate inicio, LocalDate fim) {
        Datas.exigirPlausivel(inicio, "dataInicio");
        Datas.exigirPlausivel(fim, "dataFim");
        if (fim.isBefore(inicio)) {
            throw new RequisicaoInvalidaException("dataFim nao pode ser anterior a dataInicio");
        }
    }

    private ProdutoSemEstoqueDTO paraProdutoSemEstoqueDTO(Produto p) {
        return new ProdutoSemEstoqueDTO(p.getId(), p.getCodigo(), p.getDescricao(), p.getQuantidade(), p.getEstoqueMinimo());
    }
}
