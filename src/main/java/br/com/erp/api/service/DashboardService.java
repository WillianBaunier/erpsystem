package br.com.erp.api.service;

import br.com.erp.api.dto.*;
import br.com.erp.api.entity.Cliente;
import br.com.erp.api.entity.RegistroAuditoria.OperacaoAuditada;
import br.com.erp.api.repository.AuditoriaRepository;
import br.com.erp.api.repository.ClienteRepository;
import br.com.erp.api.repository.FiltroAuditoria;
import br.com.erp.api.repository.ProdutoRepository;
import br.com.erp.api.repository.UsuarioRepository;
import br.com.erp.api.security.Modulo;
import br.com.erp.api.security.Operacao;
import br.com.erp.api.security.UsuarioAutenticado;
import br.com.erp.api.util.Periodo;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Indicadores do dashboard geral. Uso do sistema vem da auditoria; os numeros de vendas e caixa vem do
 * RelatorioService, para serem sempre os mesmos dos relatorios.
 */
@ApplicationScoped
public class DashboardService {

    @Inject
    private AuditoriaRepository auditoriaRepository;

    @Inject
    private UsuarioRepository usuarioRepository;

    @Inject
    private ClienteRepository clienteRepository;

    @Inject
    private ProdutoRepository produtoRepository;

    @Inject
    private RelatorioService relatorioService;

    public DashboardDTO resumir(Periodo periodo, UsuarioAutenticado usuario) {
        UsoDTO uso = auditoriaRepository.uso(periodo.primeiroInstante(), periodo.limite());
        Periodo anterior = periodo.anterior();
        ContagemAuditoriaDTO registros = auditoriaRepository.contar(filtro(periodo, null));

        DashboardDTO dto = new DashboardDTO();
        dto.setPeriodoInicio(periodo.inicio());
        dto.setPeriodoFim(periodo.fim());
        dto.setUsuarios(new DashboardDTO.Usuarios(usuarioRepository.contarPorSituacao(true),
                usuarioRepository.contarPorSituacao(false), uso.getUsuarios()));
        dto.setOperacoes(new DashboardDTO.Operacoes(uso.getConsultas(), uso.getAlteracoes(),
                auditoriaRepository.uso(anterior.primeiroInstante(), anterior.limite()).getTotal(),
                auditoriaRepository.contar(filtro(periodo, OperacaoAuditada.LOGIN)).getSucesso(),
                registros.getFalha(), registros.getNegado()));
        dto.setPorModulo(auditoriaRepository.usoPorModulo(periodo.primeiroInstante(), periodo.limite()));
        dto.setPorDia(completarDias(periodo,
                auditoriaRepository.usoPorDia(periodo.primeiroInstante(), periodo.limite())));
        dto.setNegocio(negocio(periodo, usuario));
        return dto;
    }

    /** Acessar o dashboard nao da direito aos numeros de modulos que o usuario nao pode consultar. */
    private DashboardDTO.Negocio negocio(Periodo periodo, UsuarioAutenticado usuario) {
        DashboardDTO.Negocio negocio = new DashboardDTO.Negocio();
        if (usuario.pode(Modulo.CLIENTES, Operacao.VISUALIZAR)) {
            negocio.setClientesAtivos(clienteRepository.contarTodos(Cliente.StatusCliente.ATIVO, null));
        }
        if (usuario.pode(Modulo.PRODUTOS, Operacao.VISUALIZAR)) {
            negocio.setProdutosAtivos(produtoRepository.contarTodos(null, true, null));
        }
        if (usuario.pode(Modulo.RELATORIO_ESTOQUE, Operacao.VISUALIZAR)) {
            negocio.setProdutosEstoqueBaixo((long) relatorioService.produtosSemEstoque().size());
        }
        if (usuario.pode(Modulo.RELATORIO_FINANCEIRO, Operacao.VISUALIZAR)) {
            FaturamentoDTO faturamento = relatorioService.faturamento(periodo.inicio(), periodo.fim());
            FluxoCaixaDTO caixa = relatorioService.fluxoCaixa(periodo.inicio(), periodo.fim());
            negocio.setPedidosFinalizados(faturamento.getTotalPedidos());
            negocio.setTotalFaturado(faturamento.getTotalFaturado());
            negocio.setEntradasCaixa(caixa.getTotalEntradas());
            negocio.setSaidasCaixa(caixa.getTotalSaidas());
        }
        return negocio;
    }

    private static FiltroAuditoria filtro(Periodo periodo, OperacaoAuditada operacao) {
        return new FiltroAuditoria(null, periodo.primeiroInstante(), periodo.limite(), operacao, null, null);
    }

    private static List<UsoDTO> completarDias(Periodo periodo, List<UsoDTO> comUso) {
        Map<String, UsoDTO> porDia = comUso.stream().collect(Collectors.toMap(UsoDTO::getChave, Function.identity()));
        return periodo.dias().stream()
                .map(dia -> porDia.getOrDefault(dia.toString(), new UsoDTO(dia.toString(), 0, 0, 0)))
                .toList();
    }
}
