package br.com.erp.api.service;

import br.com.erp.api.dto.ClienteDTO;
import br.com.erp.api.entity.Cliente;
import br.com.erp.api.exception.ConflitoException;
import br.com.erp.api.exception.RecursoNaoEncontradoException;
import br.com.erp.api.exception.RegraNegocioException;
import br.com.erp.api.mapper.ClienteMapper;
import br.com.erp.api.repository.ClienteRepository;
import br.com.erp.api.repository.HistoricoClienteRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private HistoricoClienteRepository historicoRepository;

    @Spy
    private ClienteMapper clienteMapper = new ClienteMapper();

    @InjectMocks
    private ClienteService clienteService;

    private ClienteDTO criarDtoValido() {
        ClienteDTO dto = new ClienteDTO();
        dto.setNome("Maria da Silva");
        dto.setCpfCnpj("12345678901");
        dto.setEmail("maria@exemplo.com");
        dto.setTelefone("34999998888");
        return dto;
    }

    @Test
    void deveRecusarCadastroComCpfJaExistente() {
        ClienteDTO dto = criarDtoValido();
        Cliente existente = new Cliente();
        existente.setId(1L);
        when(clienteRepository.buscarPorCpfCnpj("12345678901")).thenReturn(Optional.of(existente));

        assertThrows(ConflitoException.class, () -> clienteService.cadastrar(dto, "teste"));
        verify(clienteRepository, never()).salvar(any());
    }

    @Test
    void deveCadastrarClienteQuandoCpfNaoExiste() {
        ClienteDTO dto = criarDtoValido();
        when(clienteRepository.buscarPorCpfCnpj("12345678901")).thenReturn(Optional.empty());
        when(clienteRepository.salvar(any(Cliente.class))).thenAnswer(inv -> {
            Cliente c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });

        ClienteDTO resultado = clienteService.cadastrar(dto, "teste");

        assertNotNull(resultado);
        assertEquals("Maria da Silva", resultado.getNome());
        verify(historicoRepository, times(1)).salvar(any());
    }

    @Test
    void deveInativarClienteAoExcluirLogicamente() {
        Cliente cliente = new Cliente();
        cliente.setId(5L);
        cliente.setStatus(Cliente.StatusCliente.ATIVO);
        when(clienteRepository.buscarPorId(5L)).thenReturn(Optional.of(cliente));
        when(clienteRepository.salvar(any(Cliente.class))).thenAnswer(inv -> inv.getArgument(0));

        clienteService.excluirLogicamente(5L, "teste");

        assertEquals(Cliente.StatusCliente.INATIVO, cliente.getStatus());
        verify(clienteRepository, never()).buscarPorCpfCnpj(any());
    }

    @Test
    void deveLancarExcecaoAoBuscarClienteInexistente() {
        when(clienteRepository.buscarPorId(99L)).thenReturn(Optional.empty());
        assertThrows(RecursoNaoEncontradoException.class, () -> clienteService.buscarPorId(99L));
    }

    @Test
    void clienteInativoNaoPodeSerUsadoParaPedido() {
        Cliente cliente = new Cliente();
        cliente.setId(7L);
        cliente.setStatus(Cliente.StatusCliente.INATIVO);
        when(clienteRepository.buscarPorId(7L)).thenReturn(Optional.of(cliente));

        assertThrows(RegraNegocioException.class, () -> clienteService.buscarEntidadeAtivaOuFalhar(7L));
    }

    @Test
    void naoDeveSobrescreverAAlteracaoDeOutraPessoa() throws ReflectiveOperationException {
        Cliente cliente = new Cliente();
        cliente.setId(5L);
        cliente.setCpfCnpj("12345678901");
        cliente.setTelefone("3433334444");
        Field versao = Cliente.class.getDeclaredField("versao"); // mantida pelo JPA, sem setter
        versao.setAccessible(true);
        versao.set(cliente, 3L);
        when(clienteRepository.buscarPorId(5L)).thenReturn(Optional.of(cliente));
        when(clienteRepository.salvar(any(Cliente.class))).thenAnswer(inv -> inv.getArgument(0));
        ClienteDTO dto = criarDtoValido();

        dto.setVersao(2L);
        assertThrows(ConflitoException.class, () -> clienteService.alterar(5L, dto, "teste"));
        assertEquals("3433334444", cliente.getTelefone());
        verify(historicoRepository, never()).salvar(any());

        dto.setVersao(3L);
        assertEquals("34999998888", clienteService.alterar(5L, dto, "teste").getTelefone());
        dto.setVersao(null);
        assertDoesNotThrow(() -> clienteService.alterar(5L, dto, "teste"));
    }
}
