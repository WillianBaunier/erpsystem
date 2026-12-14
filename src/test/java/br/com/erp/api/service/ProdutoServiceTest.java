package br.com.erp.api.service;

import br.com.erp.api.config.AppSettings;
import br.com.erp.api.dto.ProdutoDTO;
import br.com.erp.api.entity.Produto;
import br.com.erp.api.exception.ConflitoException;
import br.com.erp.api.exception.RegraNegocioException;
import br.com.erp.api.mapper.ProdutoMapper;
import br.com.erp.api.repository.ProdutoRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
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

    @Test
    void naoDevePermitirEntradaQueEstoureOEstoque() {
        when(produtoRepository.buscarPorId(1L)).thenReturn(Optional.of(criarProduto(10)));

        assertThrows(RegraNegocioException.class,
                () -> produtoService.registrarEntradaEstoque(1L, Integer.MAX_VALUE));
    }

    @Test
    void deveSalvarImagemComExtensaoDefinidaPeloConteudo(@TempDir Path diretorio) {
        Produto produto = criarProduto(1);
        when(produtoRepository.buscarPorId(1L)).thenReturn(Optional.of(produto));
        when(produtoRepository.salvar(any(Produto.class))).thenAnswer(inv -> inv.getArgument(0));
        when(appSettings.tamanhoMaximoUploadBytes()).thenReturn(100L);
        when(appSettings.diretorioUploadImagens()).thenReturn(diretorio.toString());
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0};

        produtoService.enviarImagem(1L, new ByteArrayInputStream(png));

        assertTrue(produto.getImagemPath().endsWith(".png"));
        assertTrue(Files.exists(Path.of(produto.getImagemPath())));
    }

    @Test
    void naoDeveAceitarArquivoQueNaoEhImagemNemAcimaDoLimite() {
        when(produtoRepository.buscarPorId(1L)).thenReturn(Optional.of(criarProduto(1)));
        when(appSettings.tamanhoMaximoUploadBytes()).thenReturn(10L);

        assertThrows(RegraNegocioException.class,
                () -> produtoService.enviarImagem(1L, new ByteArrayInputStream("<script>".getBytes())));
        RegraNegocioException grande = assertThrows(RegraNegocioException.class,
                () -> produtoService.enviarImagem(1L, new ByteArrayInputStream(new byte[11])));
        assertTrue(grande.getMessage().contains("tamanho maximo"));
        verify(produtoRepository, never()).salvar(any());
    }

    @Test
    void naoDevePermitirAlterarQuantidadePelaEdicao() {
        when(produtoRepository.buscarPorId(1L)).thenReturn(Optional.of(criarProduto(10)));
        ProdutoDTO dto = new ProdutoDTO();
        dto.setCodigo("P001");
        dto.setQuantidade(999);

        assertThrows(RegraNegocioException.class, () -> produtoService.editar(1L, dto));
        verify(produtoRepository, never()).salvar(any());
    }

    @Test
    void deveApagarAImagemAnteriorAoEnviarOutra(@TempDir Path diretorio) throws IOException {
        Path anterior = Files.write(diretorio.resolve("antiga.png"), new byte[] {1});
        Produto produto = criarProduto(1);
        produto.setImagemPath(anterior.toString());
        when(produtoRepository.buscarPorId(1L)).thenReturn(Optional.of(produto));
        when(produtoRepository.salvar(any(Produto.class))).thenAnswer(inv -> inv.getArgument(0));
        when(appSettings.tamanhoMaximoUploadBytes()).thenReturn(100L);
        when(appSettings.diretorioUploadImagens()).thenReturn(diretorio.toString());

        produtoService.enviarImagem(1L, new ByteArrayInputStream(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}));

        assertFalse(Files.exists(anterior));
        assertEquals(Path.of(produto.getImagemPath()), produtoService.localizarImagem(1L));
    }

    private ProdutoDTO edicao(Long versao) {
        ProdutoDTO dto = new ProdutoDTO();
        dto.setCodigo("P001");
        dto.setDescricao("Produto Teste");
        dto.setPreco(new BigDecimal("99.90"));
        dto.setEstoqueMinimo(5);
        dto.setVersao(versao);
        return dto;
    }

    private Produto produtoEditavel(int quantidade) {
        Produto produto = criarProduto(quantidade);
        when(produtoRepository.buscarPorId(1L)).thenReturn(Optional.of(produto));
        when(produtoRepository.salvar(any(Produto.class))).thenAnswer(inv -> inv.getArgument(0));
        return produto;
    }

    @Test
    void deveSalvarAEdicaoQuandoSoOEstoqueMudou() {
        Produto produto = produtoEditavel(10);
        Long aberta = produtoService.consultar(1L).getVersao();
        produtoService.registrarEntradaEstoque(1L, 5);
        produtoService.registrarSaidaEstoque(1L, 2);
        produtoService.darBaixaPorVenda(produto, 1);

        ProdutoDTO salvo = produtoService.editar(1L, edicao(aberta));

        assertEquals(new BigDecimal("99.90"), salvo.getPreco());
        assertEquals(12, salvo.getQuantidade());
    }

    @Test
    void naoDeveSobrescreverAEdicaoDeOutraPessoa() {
        Produto produto = produtoEditavel(10);
        Long aberta = produtoService.consultar(1L).getVersao();
        Long seguinte = produtoService.editar(1L, edicao(aberta)).getVersao();
        ProdutoDTO atrasada = edicao(aberta);
        atrasada.setPreco(BigDecimal.ONE);

        assertThrows(ConflitoException.class, () -> produtoService.editar(1L, atrasada));
        assertEquals(new BigDecimal("99.90"), produto.getPreco());
        // a versao devolvida ao salvar serve para salvar de novo; sem versao, nao ha conferencia
        assertDoesNotThrow(() -> produtoService.editar(1L, edicao(seguinte)));
        assertDoesNotThrow(() -> produtoService.editar(1L, edicao(null)));
    }
}
