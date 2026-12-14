package br.com.erp.api.service;

import br.com.erp.api.util.Datas;
import br.com.erp.api.config.AppSettings;
import br.com.erp.api.dto.FinanceiroDTO;
import br.com.erp.api.dto.PaginaRespostaDTO;
import br.com.erp.api.entity.Financeiro;
import br.com.erp.api.entity.Pedido;
import br.com.erp.api.exception.RecursoNaoEncontradoException;
import br.com.erp.api.exception.RegraNegocioException;
import br.com.erp.api.mapper.FinanceiroMapper;
import br.com.erp.api.repository.FinanceiroRepository;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.transaction.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class FinanceiroService {

    @Inject
    private FinanceiroRepository financeiroRepository;

    @Inject
    private FinanceiroMapper financeiroMapper;

    @Inject
    private AppSettings appSettings;

    /** Gera automaticamente a conta a receber quando um pedido e finalizado. */
    @Transactional
    public Financeiro gerarContaReceber(Pedido pedido) {
        Financeiro financeiro = new Financeiro();
        financeiro.setTipo(Financeiro.TipoFinanceiro.A_RECEBER);
        financeiro.setCliente(pedido.getCliente());
        financeiro.setPedido(pedido);
        financeiro.setValor(pedido.getValorTotal());
        financeiro.setVencimento(LocalDate.now().plusDays(appSettings.prazoVencimentoRecebimentoDias()));
        financeiro.setStatus(Financeiro.StatusFinanceiro.PENDENTE);
        return financeiroRepository.salvar(financeiro);
    }

    @Transactional
    public FinanceiroDTO cadastrarContaPagar(FinanceiroDTO dto) {
        if (dto.getFornecedor() == null || dto.getFornecedor().isBlank()) {
            throw new RegraNegocioException("fornecedor e obrigatorio para uma conta a pagar");
        }
        Datas.exigirPlausivel(dto.getVencimento(), "vencimento");
        Financeiro financeiro = new Financeiro();
        financeiro.setTipo(Financeiro.TipoFinanceiro.A_PAGAR);
        financeiro.setFornecedor(dto.getFornecedor());
        financeiro.setValor(dto.getValor());
        financeiro.setVencimento(dto.getVencimento());
        financeiro.setStatus(Financeiro.StatusFinanceiro.PENDENTE);
        financeiro = financeiroRepository.salvar(financeiro);
        return financeiroMapper.paraDTO(financeiro);
    }

    @Transactional
    public FinanceiroDTO darBaixa(Long id) {
        Financeiro financeiro = buscarEntidadeOuFalhar(id);
        if (financeiro.getStatus() == Financeiro.StatusFinanceiro.PAGO) {
            throw new RegraNegocioException("Lancamento ja esta pago");
        }
        if (financeiro.getStatus() == Financeiro.StatusFinanceiro.CANCELADO) {
            throw new RegraNegocioException("Lancamento cancelado nao pode ser pago");
        }
        financeiro.setStatus(Financeiro.StatusFinanceiro.PAGO);
        financeiro.setDataPagamento(LocalDateTime.now());
        financeiro = financeiroRepository.salvar(financeiro);
        return financeiroMapper.paraDTO(financeiro);
    }

    @Transactional
    public FinanceiroDTO buscarPorId(Long id) {
        return financeiroMapper.paraDTO(buscarEntidadeOuFalhar(id));
    }

    @Transactional
    public PaginaRespostaDTO<FinanceiroDTO> listarContasReceber(Financeiro.StatusFinanceiro status, int pagina, int tamanho) {
        return listar(Financeiro.TipoFinanceiro.A_RECEBER, status, pagina, tamanho);
    }

    @Transactional
    public PaginaRespostaDTO<FinanceiroDTO> listarContasPagar(Financeiro.StatusFinanceiro status, int pagina, int tamanho) {
        return listar(Financeiro.TipoFinanceiro.A_PAGAR, status, pagina, tamanho);
    }

    private PaginaRespostaDTO<FinanceiroDTO> listar(Financeiro.TipoFinanceiro tipo, Financeiro.StatusFinanceiro status,
                                                      int pagina, int tamanho) {
        List<FinanceiroDTO> conteudo = financeiroRepository.listarPaginado(tipo, status, pagina, tamanho).stream()
                .map(financeiroMapper::paraDTO)
                .toList();
        long total = financeiroRepository.contarTodos(tipo, status);
        return new PaginaRespostaDTO<>(conteudo, pagina, tamanho, total);
    }

    private Financeiro buscarEntidadeOuFalhar(Long id) {
        Optional<Financeiro> financeiro = financeiroRepository.buscarPorId(id);
        return financeiro.orElseThrow(() -> new RecursoNaoEncontradoException("Lancamento financeiro nao encontrado: id " + id));
    }
}
