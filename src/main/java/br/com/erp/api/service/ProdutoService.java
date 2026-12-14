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
        UsuarioService.exigirVersao(dto.getVersao(), produto.getVersaoCadastro());

        if (!produto.getCodigo().equals(dto.getCodigo())) {
            produtoRepository.buscarPorCodigo(dto.getCodigo()).ifPresent(outro -> {
                if (!outro.getId().equals(id)) {
                    throw new ConflitoException("Ja existe outro produto cadastrado com este codigo");
                }
            });
        }

        if (dto.getQuantidade() != null && !dto.getQuantidade().equals(produto.getQuantidade())) {
            throw new RegraNegocioException("A quantidade em estoque nao e alterada pela edicao (atual: "
                    + produto.getQuantidade() + "). Use a entrada ou a saida de estoque.");
        }

        produtoMapper.copiarParaEntidade(dto, produto);
        produto.registrarEdicaoCadastral();
        produto = produtoRepository.salvar(produto);
        return produtoMapper.paraDTO(produto);
    }

    public ProdutoDTO consultar(Long id) {
        return produtoMapper.paraDTO(buscarEntidadeOuFalhar(id));
    }

    public PaginaRespostaDTO<ProdutoDTO> listarPaginado(String categoria, Boolean ativo, String busca, int pagina, int tamanho) {
        List<ProdutoDTO> conteudo = produtoRepository.listarPaginado(categoria, ativo, busca, pagina, tamanho).stream()
                .map(produtoMapper::paraDTO)
                .toList();
        long total = produtoRepository.contarTodos(categoria, ativo, busca);
        return new PaginaRespostaDTO<>(conteudo, pagina, tamanho, total);
    }

    /** Entrada manual de estoque (ex: compra/reposicao de fornecedor). */
    @Transactional
    public ProdutoDTO registrarEntradaEstoque(Long id, int quantidade) {
        if (quantidade <= 0) {
            throw new RegraNegocioException("Quantidade de entrada deve ser maior que zero");
        }
        Produto produto = buscarEntidadeOuFalhar(id);
        if (quantidade > Integer.MAX_VALUE - produto.getQuantidade()) {
            throw new RegraNegocioException("Quantidade de entrada excede o limite de estoque suportado");
        }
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
     * no produto. Tamanho e tipo sao verificados pelo conteudo recebido, nunca
     * pelos cabecalhos ou pelo nome informados pelo cliente.
     */
    @Transactional
    public ProdutoDTO enviarImagem(Long id, InputStream conteudo) {
        Produto produto = buscarEntidadeOuFalhar(id);
        long maximo = appSettings.tamanhoMaximoUploadBytes();
        String imagemAnterior = produto.getImagemPath();

        try {
            // le no maximo um byte alem do limite: basta para detectar o excesso sem consumir tudo
            byte[] bytes = conteudo.readNBytes((int) Math.min(maximo + 1, Integer.MAX_VALUE));
            if (bytes.length > maximo) {
                throw new RegraNegocioException("Imagem excede o tamanho maximo permitido de " + maximo + " bytes");
            }
            String nomeArmazenado = "produto-" + id + "-" + UUID.randomUUID() + extensaoPeloConteudo(bytes);

            Path diretorio = Path.of(appSettings.diretorioUploadImagens());
            Files.createDirectories(diretorio);
            Path destino = diretorio.resolve(nomeArmazenado);
            Files.write(destino, bytes);
            produto.setImagemPath(destino.toString());

            produto = produtoRepository.salvar(produto);
            if (imagemAnterior != null) {
                // so apaga a antiga depois que o banco aceitou a troca (ex.: sem conflito de versao)
                produtoRepository.sincronizar();
                Files.deleteIfExists(Path.of(imagemAnterior));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao salvar imagem do produto", e);
        }

        return produtoMapper.paraDTO(produto);
    }

    /** Arquivo da imagem enviada para o produto. O caminho e sempre o gerado no upload. */
    public Path localizarImagem(Long id) {
        String caminho = buscarEntidadeOuFalhar(id).getImagemPath();
        if (caminho == null || !Files.isRegularFile(Path.of(caminho))) {
            throw new RecursoNaoEncontradoException("Produto sem imagem: id " + id);
        }
        return Path.of(caminho);
    }

    /** Identifica PNG, JPEG ou WEBP pela assinatura do arquivo ("magic bytes"). */
    private String extensaoPeloConteudo(byte[] b) {
        if (temAssinatura(b, 0, 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n')) {
            return ".png";
        }
        if (temAssinatura(b, 0, 0xFF, 0xD8, 0xFF)) {
            return ".jpg";
        }
        if (temAssinatura(b, 0, 'R', 'I', 'F', 'F') && temAssinatura(b, 8, 'W', 'E', 'B', 'P')) {
            return ".webp";
        }
        throw new RegraNegocioException("Arquivo nao e uma imagem PNG, JPEG ou WEBP valida");
    }

    private boolean temAssinatura(byte[] conteudo, int inicio, int... assinatura) {
        if (conteudo.length < inicio + assinatura.length) {
            return false;
        }
        for (int i = 0; i < assinatura.length; i++) {
            if ((conteudo[inicio + i] & 0xFF) != assinatura[i]) {
                return false;
            }
        }
        return true;
    }
}
