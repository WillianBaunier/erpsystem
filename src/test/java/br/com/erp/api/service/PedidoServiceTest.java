package br.com.erp.api.service;

import br.com.erp.api.dto.ItemPedidoDTO;
import br.com.erp.api.dto.PedidoDTO;
import br.com.erp.api.entity.Cliente;
import br.com.erp.api.entity.Pedido;
import br.com.erp.api.entity.Produto;
import br.com.erp.api.exception.RegraNegocioException;
import br.com.erp.api.mapper.PedidoMapper;
import br.com.erp.api.repository.PedidoRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Spy
    private PedidoMapper pedidoMapper = new PedidoMapper();

    @Mock
    private ClienteService clienteService;

    @Mock
    private ProdutoService produtoService;

    @Mock
    private FinanceiroService financeiroService;

    @InjectMocks
    private PedidoService pedidoService;

    private Cliente clienteAtivo;
    private Produto produtoComEstoque;

    @BeforeEach
    void setUp() {
        clienteAtivo = new Cliente();
        clienteAtivo.setId(1L);
        clienteAtivo.setNome("Cliente Teste");
        clienteAtivo.setStatus(Cliente.StatusCliente.ATIVO);

        produtoComEstoque = new Produto();
        produtoComEstoque.setId(10L);
        produtoComEstoque.setDescricao("Produto Teste");
        produtoComEstoque.setPreco(new BigDecimal("50.00"));
        produtoComEstoque.setQuantidade(20);
        produtoComEstoque.setEstoqueMinimo(2);
        produtoComEstoque.setAtivo(true);

        lenient().when(pedidoRepository.salvar(any(Pedido.class))).thenAnswer(inv -> {
            Pedido p = inv.getArgument(0);
            if (p.getNumero() == null) {
                p.setNumero(100L);
            }
            return p;
        });
    }

    @Test
    void naoDeveCriarPedidoParaClienteInativo() {
        when(clienteService.buscarEntidadeAtivaOuFalhar(1L))
                .thenThrow(new RegraNegocioException("Cliente inativo nao pode realizar pedidos: Cliente Teste"));

        PedidoDTO dto = new PedidoDTO();
        dto.setClienteId(1L);

        assertThrows(RegraNegocioException.class, () -> pedidoService.criar(dto));
        verify(pedidoRepository, never()).salvar(any());
    }

    @Test
    void deveCriarPedidoParaClienteAtivo() {
        when(clienteService.buscarEntidadeAtivaOuFalhar(1L)).thenReturn(clienteAtivo);

        PedidoDTO dto = new PedidoDTO();
        dto.setClienteId(1L);

        PedidoDTO criado = pedidoService.criar(dto);

        assertNotNull(criado);
        assertEquals("ABERTO", criado.getStatus());
    }

    @Test
    void naoDeveAdicionarItemComEstoqueInsuficiente() {
        Pedido pedido = new Pedido();
        pedido.setNumero(100L);
        pedido.setCliente(clienteAtivo);
        pedido.setStatus(Pedido.StatusPedido.ABERTO);
        when(pedidoRepository.buscarPorNumero(100L)).thenReturn(java.util.Optional.of(pedido));

        produtoComEstoque.setQuantidade(1);
        when(produtoService.buscarEntidadeOuFalhar(10L)).thenReturn(produtoComEstoque);

        ItemPedidoDTO item = new ItemPedidoDTO();
        item.setProdutoId(10L);
        item.setQuantidade(5);

        assertThrows(RegraNegocioException.class, () -> pedidoService.adicionarItem(100L, item));
    }

    @Test
    void naoDevePermitirFinalizarPedidoJaFinalizado() {
        Pedido pedido = new Pedido();
        pedido.setNumero(100L);
        pedido.setCliente(clienteAtivo);
        pedido.setStatus(Pedido.StatusPedido.FINALIZADO);
        when(pedidoRepository.buscarPorNumero(100L)).thenReturn(java.util.Optional.of(pedido));

        assertThrows(RegraNegocioException.class, () -> pedidoService.finalizar(100L));
        verify(financeiroService, never()).gerarContaReceber(any());
    }

    @Test
    void finalizarPedidoDeveDarBaixaEstoqueEGerarContaReceber() {
        Pedido pedido = new Pedido();
        pedido.setNumero(100L);
        pedido.setCliente(clienteAtivo);
        pedido.setStatus(Pedido.StatusPedido.ABERTO);
        when(pedidoRepository.buscarPorNumero(100L)).thenReturn(java.util.Optional.of(pedido));
        when(produtoService.buscarEntidadeOuFalhar(10L)).thenReturn(produtoComEstoque);

        // Adiciona um item antes de finalizar
        ItemPedidoDTO item = new ItemPedidoDTO();
        item.setProdutoId(10L);
        item.setQuantidade(2);
        pedidoService.adicionarItem(100L, item);

        PedidoDTO finalizado = pedidoService.finalizar(100L);

        assertEquals("FINALIZADO", finalizado.getStatus());
        verify(produtoService, times(1)).darBaixaPorVenda(produtoComEstoque, 2);
        verify(financeiroService, times(1)).gerarContaReceber(pedido);
    }

    private Pedido pedidoAberto() {
        Pedido pedido = new Pedido();
        pedido.setNumero(100L);
        pedido.setCliente(clienteAtivo);
        pedido.setStatus(Pedido.StatusPedido.ABERTO);
        when(pedidoRepository.buscarPorNumero(100L)).thenReturn(java.util.Optional.of(pedido));
        return pedido;
    }

    @Test
    void naoDeveAceitarDescontoMaiorQueOValorDoItem() {
        pedidoAberto();
        when(produtoService.buscarEntidadeOuFalhar(10L)).thenReturn(produtoComEstoque);
        ItemPedidoDTO item = new ItemPedidoDTO();
        item.setProdutoId(10L);
        item.setQuantidade(2);
        item.setDesconto(new BigDecimal("100.01"));

        assertThrows(RegraNegocioException.class, () -> pedidoService.adicionarItem(100L, item));
        verify(pedidoRepository, never()).salvar(any());
    }

    @Test
    void naoDeveFinalizarPedidoDeClienteInativado() {
        pedidoAberto();
        clienteAtivo.setStatus(Cliente.StatusCliente.INATIVO);

        assertThrows(RegraNegocioException.class, () -> pedidoService.finalizar(100L));
        verify(financeiroService, never()).gerarContaReceber(any());
    }

    private ItemPedidoDTO itemDe(int quantidade) {
        ItemPedidoDTO item = new ItemPedidoDTO();
        item.setProdutoId(10L);
        item.setQuantidade(quantidade);
        return item;
    }

    @Test
    void naoDeveSomarItensRepetidosAcimaDoEstoque() {
        pedidoAberto();
        when(produtoService.buscarEntidadeOuFalhar(10L)).thenReturn(produtoComEstoque);
        pedidoService.adicionarItem(100L, itemDe(15));

        RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                () -> pedidoService.adicionarItem(100L, itemDe(6)));

        assertTrue(erro.getMessage().contains("disponivel: 20, solicitado no pedido: 21"));
    }

    @Test
    void naoDeveAceitarTotalAcimaDoLimiteDoBanco() {
        pedidoAberto();
        produtoComEstoque.setPreco(new BigDecimal("9999999999.99"));
        when(produtoService.buscarEntidadeOuFalhar(10L)).thenReturn(produtoComEstoque);

        assertThrows(RegraNegocioException.class, () -> pedidoService.adicionarItem(100L, itemDe(2)));
        verify(pedidoRepository, never()).salvar(any());
    }
}
