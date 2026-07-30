package br.com.erp.api.service;

import br.com.erp.api.config.AppSettings;
import br.com.erp.api.entity.Produto;
import br.com.erp.api.exception.RegraNegocioException;
import br.com.erp.api.mapper.ProdutoMapper;
import br.com.erp.api.repository.ProdutoRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProdutoServiceTest {

    @Mock
    private ProdutoRepository produtoRepository;

    @Spy
    private ProdutoMapper produtoMapper = new ProdutoMapper();

    @Mock
    private AppSettings appSettings;

    @InjectMocks
    private ProdutoService produtoService;

    private Produto criarProduto(int quantidade) {
        Produto p = new Produto();
        p.setId(1L);
        p.setCodigo("P001");
        p.setDescricao("Produto Teste");
        p.setPreco(new BigDecimal("10.00"));
        p.setQuantidade(quantidade);
        p.setEstoqueMinimo(5);
        p.setAtivo(true);
        return p;
    }

    @Test
    void naoDevePermitirSaidaMaiorQueEstoqueDisponivel() {
        Produto produto = criarProduto(3);
        when(produtoRepository.buscarPorId(1L)).thenReturn(Optional.of(produto));

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> produtoService.registrarSaidaEstoque(1L, 10));

        assertTrue(ex.getMessage().contains("Estoque insuficiente"));
        verify(produtoRepository, never()).salvar(any());
    }

    @Test
    void devePermitirSaidaDentroDoEstoqueDisponivel() {
        Produto produto = criarProduto(10);
        when(produtoRepository.buscarPorId(1L)).thenReturn(Optional.of(produto));
        when(produtoRepository.salvar(any(Produto.class))).thenAnswer(inv -> inv.getArgument(0));

        produtoService.registrarSaidaEstoque(1L, 4);

        assertEquals(6, produto.getQuantidade());
    }

    @Test
    void deveAumentarEstoqueNaEntrada() {
        Produto produto = criarProduto(5);
        when(produtoRepository.buscarPorId(1L)).thenReturn(Optional.of(produto));
        when(produtoRepository.salvar(any(Produto.class))).thenAnswer(inv -> inv.getArgument(0));

        produtoService.registrarEntradaEstoque(1L, 20);

        assertEquals(25, produto.getQuantidade());
    }

    @Test
    void naoDeveDarBaixaPorVendaSemEstoqueSuficiente() {
        Produto produto = criarProduto(2);

        RegraNegocioException ex = assertThrows(RegraNegocioException.class,
                () -> produtoService.darBaixaPorVenda(produto, 5));

        assertTrue(ex.getMessage().contains("Estoque insuficiente"));
        assertEquals(2, produto.getQuantidade());
    }

    @Test
    void deveIndicarEstoqueBaixoQuandoNoLimiteMinimo() {
        Produto produto = criarProduto(5); // igual ao estoqueMinimo (5)
        assertTrue(produto.estoqueBaixo());
    }
}
