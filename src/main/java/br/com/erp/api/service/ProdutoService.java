package br.com.erp.api.service;

import br.com.erp.api.config.AppSettings;
import br.com.erp.api.dto.PaginaRespostaDTO;
import br.com.erp.api.dto.ProdutoDTO;
import br.com.erp.api.entity.Produto;
import br.com.erp.api.exception.ConflitoException;
import br.com.erp.api.exception.RecursoNaoEncontradoException;
import br.com.erp.api.exception.RegraNegocioException;
import br.com.erp.api.mapper.ProdutoMapper;
import br.com.erp.api.repository.ProdutoRepository;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.transaction.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class ProdutoService {

    @Inject
    private ProdutoRepository produtoRepository;

    @Inject
    private ProdutoMapper produtoMapper;

    @Inject
    private AppSettings appSettings;

    @Transactional
    public ProdutoDTO cadastrar(ProdutoDTO dto) {
        produtoRepository.buscarPorCodigo(dto.getCodigo()).ifPresent(p -> {
            throw new ConflitoException("Ja existe um produto cadastrado com este codigo");
        });

        Produto produto = new Produto();
        produtoMapper.copiarParaEntidade(dto, produto);
        produto.setQuantidade(dto.getQuantidade() != null ? dto.getQuantidade() : 0);
        produto.setAtivo(dto.getAtivo() == null || dto.getAtivo());
        produto = produtoRepository.salvar(produto);

        return produtoMapper.paraDTO(produto);
    }

    @Transactional
    public ProdutoDTO editar(Long id, ProdutoDTO dto) {
        Produto produto = buscarEntidadeOuFalhar(id);

        if (!produto.getCodigo().equals(dto.getCodigo())) {
            produtoRepository.buscarPorCodigo(dto.getCodigo()).ifPresent(outro -> {
                if (!outro.getId().equals(id)) {
                    throw new ConflitoException("Ja existe outro produto cadastrado com este codigo");
                }
            });
        }

        produtoMapper.copiarParaEntidade(dto, produto);
        produto = produtoRepository.salvar(produto);
        return produtoMapper.paraDTO(produto);
    }

    public ProdutoDTO consultar(Long id) {
        return produtoMapper.paraDTO(buscarEntidadeOuFalhar(id));
    }

    public PaginaRespostaDTO<ProdutoDTO> listarPaginado(String categoria, Boolean ativo, int pagina, int tamanho) {
        List<ProdutoDTO> conteudo = produtoRepository.listarPaginado(categoria, ativo, pagina, tamanho).stream()
                .map(produtoMapper::paraDTO)
                .toList();
        long total = produtoRepository.contarTodos(categoria, ativo);
        return new PaginaRespostaDTO<>(conteudo, pagina, tamanho, total);
    }

    /** Entrada manual de estoque (ex: compra/reposicao de fornecedor). */
    @Transactional
    public ProdutoDTO registrarEntradaEstoque(Long id, int quantidade) {
        if (quantidade <= 0) {
            throw new RegraNegocioException("Quantidade de entrada deve ser maior que zero");
        }
        Produto produto = buscarEntidadeOuFalhar(id);
        produto.setQuantidade(produto.getQuantidade() + quantidade);
        produto = produtoRepository.salvar(produto);
        return produtoMapper.paraDTO(produto);
    }

    /** Saida manual de estoque (ex: perda, ajuste, devolucao a fornecedor) - nao relacionada a uma venda. */
    @Transactional
    public ProdutoDTO registrarSaidaEstoque(Long id, int quantidade) {
        if (quantidade <= 0) {
            throw new RegraNegocioException("Quantidade de saida deve ser maior que zero");
        }
        Produto produto = buscarEntidadeOuFalhar(id);
        if (produto.getQuantidade() < quantidade) {
            throw new RegraNegocioException("Estoque insuficiente para a saida solicitada: "
                    + produto.getDescricao() + " (disponivel: " + produto.getQuantidade() + ")");
        }
        produto.setQuantidade(produto.getQuantidade() - quantidade);
        produto = produtoRepository.salvar(produto);
        return produtoMapper.paraDTO(produto);
    }

    /**
     * Baixa automatica de estoque por venda, chamada pelo PedidoService ao
     * finalizar um pedido. Lanca RegraNegocioException se nao houver estoque
     * suficiente ("nao vender produto sem estoque").
     */
    @Transactional
    public void darBaixaPorVenda(Produto produto, int quantidade) {
        if (produto.getQuantidade() < quantidade) {
            throw new RegraNegocioException("Estoque insuficiente para o produto '"
                    + produto.getDescricao() + "' (disponivel: " + produto.getQuantidade()
                    + ", solicitado: " + quantidade + ")");
        }
        produto.setQuantidade(produto.getQuantidade() - quantidade);
        produtoRepository.salvar(produto);
    }

    public Produto buscarEntidadeOuFalhar(Long id) {
        Optional<Produto> produto = produtoRepository.buscarPorId(id);
        return produto.orElseThrow(() -> new RecursoNaoEncontradoException("Produto nao encontrado: id " + id));
    }

    /**
     * Diferencial: upload de imagem do produto. Salva o arquivo no diretorio
     * configurado (UPLOAD_IMAGENS_DIR) com um nome unico e grava o caminho
     * relativo no produto.
     */
    @Transactional
    public ProdutoDTO enviarImagem(Long id, InputStream conteudo, String nomeArquivoOriginal, long tamanhoBytes) {
        if (tamanhoBytes > appSettings.tamanhoMaximoUploadBytes()) {
            throw new RegraNegocioException("Imagem excede o tamanho maximo permitido de "
                    + appSettings.tamanhoMaximoUploadBytes() + " bytes");
        }

        Produto produto = buscarEntidadeOuFalhar(id);

        String extensao = "";
        int idx = nomeArquivoOriginal != null ? nomeArquivoOriginal.lastIndexOf('.') : -1;
        if (idx > -1) {
            extensao = nomeArquivoOriginal.substring(idx);
        }
        String nomeArmazenado = "produto-" + id + "-" + UUID.randomUUID() + extensao;

        try {
            Path diretorio = Path.of(appSettings.diretorioUploadImagens());
            Files.createDirectories(diretorio);
            Path destino = diretorio.resolve(nomeArmazenado);
            Files.copy(conteudo, destino, StandardCopyOption.REPLACE_EXISTING);
            produto.setImagemPath(destino.toString());
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao salvar imagem do produto", e);
        }

        produto = produtoRepository.salvar(produto);
        return produtoMapper.paraDTO(produto);
    }
}
