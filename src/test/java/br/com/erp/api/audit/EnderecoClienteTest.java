package br.com.erp.api.audit;

import br.com.erp.api.config.AppSettings;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EnderecoClienteTest {

    @Mock
    private AppSettings appSettings;
    @InjectMocks
    private EnderecoCliente enderecoCliente;

    private String identificar(String proxies, String conexao, String cabecalho) {
        lenient().when(appSettings.proxiesConfiaveis()).thenReturn(proxies);
        return enderecoCliente.identificar(conexao, cabecalho);
    }

    @Test
    void aceitaOCabecalhoSomenteDeProxyConfiavel() {
        assertEquals("200.1.2.3", identificar("172.16.0.0/12", "172.31.9.9", "200.1.2.3"));
        assertEquals("200.1.2.3", identificar("10.0.0.1, 172.18.0.5", "172.18.0.5", "200.1.2.3"));
        assertEquals("172.32.0.1", identificar("172.16.0.0/12", "172.32.0.1", "200.1.2.3"));
        assertEquals("172.18.0.5", identificar("", "172.18.0.5", "200.1.2.3"));
    }

    @Test
    void ignoraCabecalhoAusenteOuQueNaoSejaEndereco() {
        assertEquals("127.0.0.1", identificar("127.0.0.1", "127.0.0.1", null));
        assertEquals("127.0.0.1", identificar("127.0.0.1", "127.0.0.1", "servidor.exemplo.com"));
        assertEquals("127.0.0.1", identificar("127.0.0.1", "127.0.0.1", "<script>"));
        assertNull(identificar("127.0.0.1", null, null));
    }

    @Test
    void aceitaIpv6() {
        assertEquals("2001:db8:0:0:0:0:0:1", identificar("::1", "::1", "2001:db8::1"));
        assertEquals("0:0:0:0:0:0:0:1", identificar("127.0.0.1", "::1", "2001:db8::1"));
    }
}
