package br.com.erp.api.service;

import br.com.erp.api.dto.ItemPedidoDTO;
import br.com.erp.api.dto.PaginaRespostaDTO;
import br.com.erp.api.dto.PedidoDTO;
import br.com.erp.api.entity.Cliente;
import br.com.erp.api.entity.ItemPedido;
import br.com.erp.api.entity.Pedido;
import br.com.erp.api.entity.Produto;
import br.com.erp.api.exception.RecursoNaoEncontradoException;
import br.com.erp.api.exception.RegraNegocioException;
import br.com.erp.api.mapper.PedidoMapper;
import br.com.erp.api.repository.PedidoRepository;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.transaction.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class PedidoService {

    @Inject
    private PedidoRepository pedidoRepository;

    @Inject
    private PedidoMapper pedidoMapper;

    @Inject
    private ClienteService clienteService;

    @Inject
    private ProdutoService produtoService;

    @Inject
    private FinanceiroService financeiroService;

    /**
     * Cria um novo pedido em status ABERTO. Regra: "cliente inativo nao pode
     * fazer pedidos". Se a requisicao ja incluir itens, eles sao adicionados
     * (com as mesmas validacoes de estoque de adicionarItem).
     */
    @Transactional
    public PedidoDTO criar(PedidoDTO dto) {
        Cliente cliente = clienteService.buscarEntidadeAtivaOuFalhar(dto.getClienteId());

        Pedido pedido = new Pedido();
        pedido.setCliente(cliente);
        pedido.setStatus(Pedido.StatusPedido.ABERTO);
        pedido = pedidoRepository.salvar(pedido);

        if (dto.getItens() != null) {
            for (ItemPedidoDTO itemDTO : dto.getItens()) {
                adicionarItemNaEntidade(pedido, itemDTO);
            }
            pedido.recalcularValorTotal();
            pedido = pedidoRepository.salvar(pedido);
        }

        return pedidoMapper.paraDTO(pedido);
    }

    @Transactional
    public PedidoDTO adicionarItem(Long numeroPedido, ItemPedidoDTO itemDTO) {
        Pedido pedido = buscarEntidadeOuFalhar(numeroPedido);
        exigirStatus(pedido, Pedido.StatusPedido.ABERTO, "adicionar itens");

        adicionarItemNaEntidade(pedido, itemDTO);
        pedido.recalcularValorTotal();
        pedido = pedidoRepository.salvar(pedido);

        return pedidoMapper.paraDTO(pedido);
    }

    @Transactional
    public PedidoDTO removerItem(Long numeroPedido, Long itemId) {
        Pedido pedido = buscarEntidadeOuFalhar(numeroPedido);
        exigirStatus(pedido, Pedido.StatusPedido.ABERTO, "remover itens");

        ItemPedido item = pedido.getItens().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new RecursoNaoEncontradoException("Item nao encontrado no pedido: id " + itemId));

        pedido.removerItem(item);
        pedido.recalcularValorTotal();
        pedido = pedidoRepository.salvar(pedido);

        return pedidoMapper.paraDTO(pedido);
    }

    /**
     * Finaliza o pedido: da baixa no estoque de cada item, gera o lancamento
     * financeiro (conta a receber) e atualiza o status para FINALIZADO.
     */
    @Transactional
    public PedidoDTO finalizar(Long numeroPedido) {
        Pedido pedido = buscarEntidadeOuFalhar(numeroPedido);
        exigirStatus(pedido, Pedido.StatusPedido.ABERTO, "finalizar");

        if (pedido.getItens().isEmpty()) {
            throw new RegraNegocioException("Pedido nao pode ser finalizado sem itens");
        }

        // 1) Baixa de estoque (lanca RegraNegocioException se algum item nao tiver estoque suficiente)
        for (ItemPedido item : pedido.getItens()) {
            produtoService.darBaixaPorVenda(item.getProduto(), item.getQuantidade());
        }

        // 2) Geracao do lancamento financeiro (conta a receber)
        financeiroService.gerarContaReceber(pedido);

        // 3) Atualizacao de status
        pedido.setStatus(Pedido.StatusPedido.FINALIZADO);
        pedido = pedidoRepository.salvar(pedido);

        return pedidoMapper.paraDTO(pedido);
    }

    @Transactional
    public PedidoDTO cancelar(Long numeroPedido) {
        Pedido pedido = buscarEntidadeOuFalhar(numeroPedido);
        exigirStatus(pedido, Pedido.StatusPedido.ABERTO, "cancelar");

        pedido.setStatus(Pedido.StatusPedido.CANCELADO);
        pedido = pedidoRepository.salvar(pedido);

        return pedidoMapper.paraDTO(pedido);
    }

    public PedidoDTO consultar(Long numeroPedido) {
        return pedidoMapper.paraDTO(buscarEntidadeOuFalhar(numeroPedido));
    }

    public PaginaRespostaDTO<PedidoDTO> listarPaginado(Long clienteId, Pedido.StatusPedido status, int pagina, int tamanho) {
        List<PedidoDTO> conteudo = pedidoRepository.listarPaginado(clienteId, status, pagina, tamanho).stream()
                .map(pedidoMapper::paraDTO)
                .toList();
        long total = pedidoRepository.contarTodos(clienteId, status);
        return new PaginaRespostaDTO<>(conteudo, pagina, tamanho, total);
    }

    private void adicionarItemNaEntidade(Pedido pedido, ItemPedidoDTO itemDTO) {
        Produto produto = produtoService.buscarEntidadeOuFalhar(itemDTO.getProdutoId());

        if (!Boolean.TRUE.equals(produto.getAtivo())) {
            throw new RegraNegocioException("Produto inativo nao pode ser adicionado ao pedido: " + produto.getDescricao());
        }
        if (produto.semEstoque() || produto.getQuantidade() < itemDTO.getQuantidade()) {
            throw new RegraNegocioException("Estoque insuficiente para o produto '" + produto.getDescricao()
                    + "' (disponivel: " + produto.getQuantidade() + ", solicitado: " + itemDTO.getQuantidade() + ")");
        }

        ItemPedido item = new ItemPedido();
        item.setProduto(produto);
        item.setQuantidade(itemDTO.getQuantidade());
        item.setValorUnitario(itemDTO.getValorUnitario() != null ? itemDTO.getValorUnitario() : produto.getPreco());
        item.setDesconto(itemDTO.getDesconto() != null ? itemDTO.getDesconto() : BigDecimal.ZERO);
        item.calcularSubtotal();

        pedido.adicionarItem(item);
    }

    private void exigirStatus(Pedido pedido, Pedido.StatusPedido esperado, String operacao) {
        if (pedido.getStatus() != esperado) {
            throw new RegraNegocioException("Nao e possivel " + operacao + " um pedido com status "
                    + pedido.getStatus() + " (esperado: " + esperado + ")");
        }
    }

    private Pedido buscarEntidadeOuFalhar(Long numero) {
        Optional<Pedido> pedido = pedidoRepository.buscarPorNumero(numero);
        return pedido.orElseThrow(() -> new RecursoNaoEncontradoException("Pedido nao encontrado: numero " + numero));
    }
}
