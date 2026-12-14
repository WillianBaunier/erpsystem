package br.com.erp.api.repository;

import br.com.erp.api.entity.Pedido;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.persistence.EntityManager;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PedidoRepositoryTest {

    @Mock
    private EntityManager em;

    @InjectMocks
    private PedidoRepository pedidoRepository;

    @Test
    void naoDeveFazerMergeDePedidoJaGerenciado() {
        Pedido pedido = new Pedido();
        pedido.setNumero(1L);
        when(em.contains(pedido)).thenReturn(true);

        assertSame(pedido, pedidoRepository.salvar(pedido));

        verify(em, never()).merge(any());
        verify(em).flush();
    }
}
