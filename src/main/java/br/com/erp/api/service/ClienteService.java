package br.com.erp.api.service;

import br.com.erp.api.dto.ClienteDTO;
import br.com.erp.api.dto.HistoricoClienteDTO;
import br.com.erp.api.dto.PaginaRespostaDTO;
import br.com.erp.api.entity.Cliente;
import br.com.erp.api.entity.HistoricoAlteracaoCliente;
import br.com.erp.api.exception.ConflitoException;
import br.com.erp.api.exception.RecursoNaoEncontradoException;
import br.com.erp.api.mapper.ClienteMapper;
import br.com.erp.api.repository.ClienteRepository;
import br.com.erp.api.repository.HistoricoClienteRepository;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.transaction.Transactional;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class ClienteService {

    @Inject
    private ClienteRepository clienteRepository;

    @Inject
    private HistoricoClienteRepository historicoRepository;

    @Inject
    private ClienteMapper clienteMapper;

    @Transactional
    public ClienteDTO cadastrar(ClienteDTO dto, String usuarioResponsavel) {
        clienteRepository.buscarPorCpfCnpj(dto.getCpfCnpj()).ifPresent(c -> {
            throw new ConflitoException("Ja existe um cliente cadastrado com este CPF/CNPJ");
        });

        Cliente cliente = new Cliente();
        clienteMapper.copiarParaEntidade(dto, cliente);
        cliente.setStatus(Cliente.StatusCliente.ATIVO);
        cliente = clienteRepository.salvar(cliente);

        registrarHistorico(cliente.getId(), HistoricoAlteracaoCliente.TipoOperacao.CADASTRO,
                usuarioResponsavel, "Cliente cadastrado: " + cliente.getNome());

        return clienteMapper.paraDTO(cliente);
    }

    @Transactional
    public ClienteDTO alterar(Long id, ClienteDTO dto, String usuarioResponsavel) {
        Cliente cliente = buscarEntidadeOuFalhar(id);
        UsuarioService.exigirVersao(dto.getVersao(), cliente.getVersao());

        if (!cliente.getCpfCnpj().equals(dto.getCpfCnpj())) {
            clienteRepository.buscarPorCpfCnpj(dto.getCpfCnpj()).ifPresent(outro -> {
                if (!outro.getId().equals(id)) {
                    throw new ConflitoException("Ja existe outro cliente cadastrado com este CPF/CNPJ");
                }
            });
        }

        String detalhesAntes = resumo(cliente);
        clienteMapper.copiarParaEntidade(dto, cliente);
        cliente = clienteRepository.salvar(cliente);

        registrarHistorico(cliente.getId(), HistoricoAlteracaoCliente.TipoOperacao.ALTERACAO,
                usuarioResponsavel, "Antes: " + detalhesAntes + " | Depois: " + resumo(cliente));
        // a resposta precisa levar a versao nova, para permitir outra edicao em seguida
        clienteRepository.sincronizar();

        return clienteMapper.paraDTO(cliente);
    }

    @Transactional
    public void excluirLogicamente(Long id, String usuarioResponsavel) {
        Cliente cliente = buscarEntidadeOuFalhar(id);
        cliente.setStatus(Cliente.StatusCliente.INATIVO);
        clienteRepository.salvar(cliente);

        registrarHistorico(id, HistoricoAlteracaoCliente.TipoOperacao.EXCLUSAO_LOGICA,
                usuarioResponsavel, "Cliente inativado (exclusao logica)");
    }

    public ClienteDTO buscarPorId(Long id) {
        return clienteMapper.paraDTO(buscarEntidadeOuFalhar(id));
    }

    public PaginaRespostaDTO<ClienteDTO> buscarPorNome(String nome, int pagina, int tamanho) {
        List<ClienteDTO> conteudo = clienteRepository.buscarPorNome(nome, pagina, tamanho).stream()
                .map(clienteMapper::paraDTO)
                .toList();
        long total = clienteRepository.contarPorNome(nome);
        return new PaginaRespostaDTO<>(conteudo, pagina, tamanho, total);
    }

    public PaginaRespostaDTO<ClienteDTO> listarPaginado(Cliente.StatusCliente status, String busca, int pagina, int tamanho) {
        List<ClienteDTO> conteudo = clienteRepository.listarPaginado(status, busca, pagina, tamanho).stream()
                .map(clienteMapper::paraDTO)
                .toList();
        long total = clienteRepository.contarTodos(status, busca);
        return new PaginaRespostaDTO<>(conteudo, pagina, tamanho, total);
    }

    public List<HistoricoClienteDTO> buscarHistorico(Long clienteId) {
        buscarEntidadeOuFalhar(clienteId);
        return historicoRepository.buscarPorCliente(clienteId).stream()
                .map(h -> new HistoricoClienteDTO(h.getId(), h.getOperacao().name(),
                        h.getUsuarioResponsavel(), h.getDataHora(), h.getDetalhes()))
                .toList();
    }

    /** Usado pelo PedidoService para validar a regra "cliente inativo nao pode fazer pedidos". */
    public Cliente buscarEntidadeAtivaOuFalhar(Long id) {
        Cliente cliente = buscarEntidadeOuFalhar(id);
        if (!cliente.isAtivo()) {
            throw new br.com.erp.api.exception.RegraNegocioException(
                    "Cliente inativo nao pode realizar pedidos: " + cliente.getNome());
        }
        return cliente;
    }

    private Cliente buscarEntidadeOuFalhar(Long id) {
        Optional<Cliente> cliente = clienteRepository.buscarPorId(id);
        return cliente.orElseThrow(() -> new RecursoNaoEncontradoException("Cliente nao encontrado: id " + id));
    }

    private void registrarHistorico(Long clienteId, HistoricoAlteracaoCliente.TipoOperacao tipo,
                                     String usuarioResponsavel, String detalhes) {
        historicoRepository.salvar(new HistoricoAlteracaoCliente(clienteId, tipo, usuarioResponsavel, detalhes));
    }

    private String resumo(Cliente c) {
        return c.getNome() + " / " + c.getCpfCnpj() + " / " + c.getEmail() + " / " + c.getTelefone() + " / " + c.getEndereco()
                + " / " + c.getCidade() + " / " + c.getEstado() + " / " + c.getCep();
    }
}
