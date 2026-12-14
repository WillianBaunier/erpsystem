package br.com.erp.api.security;

import br.com.erp.api.config.AppSettings;
import br.com.erp.api.exception.TokenInvalidoException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtUtilTest {

    @Mock
    private AppSettings appSettings;

    @InjectMocks
    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        when(appSettings.jwtSecret()).thenReturn("segredo-apenas-de-teste-com-32-bytes!!");
        lenient().when(appSettings.jwtExpiracaoSegundos()).thenReturn(60L);
    }

    @Test
    void devePreservarTodosOsPerfis() {
        String token = jwtUtil.gerarToken("ana", "Ana", Set.of("VENDEDOR", "FINANCEIRO"));

        assertEquals(Set.of("VENDEDOR", "FINANCEIRO"), jwtUtil.validarEExtrairClaims(token).getPerfis());
    }

    @Test
    void devePreservarNomeComVirgulaAspasEDoisPontos() {
        String nome = "Silva, \"Ana\": x\\y,\"perfis\":\"ADMINISTRADOR\"";

        JwtUtil.ClaimsToken claims = jwtUtil.validarEExtrairClaims(jwtUtil.gerarToken("ana", nome, Set.of("VENDEDOR")));

        assertEquals(nome, claims.getNome());
        assertEquals(Set.of("VENDEDOR"), claims.getPerfis());
    }

    @Test
    void deveRecusarTokenAdulterado() {
        String token = jwtUtil.gerarToken("ana", "Ana", Set.of("VENDEDOR"));

        assertThrows(TokenInvalidoException.class, () -> jwtUtil.validarEExtrairClaims(token + "x"));
    }

    @Test
    void deveRecusarTokenExpirado() {
        when(appSettings.jwtExpiracaoSegundos()).thenReturn(-10L);
        String token = jwtUtil.gerarToken("ana", "Ana", Set.of("VENDEDOR"));

        assertThrows(TokenInvalidoException.class, () -> jwtUtil.validarEExtrairClaims(token));
    }

    @Test
    void deveTransportarAVersaoEGerarTokensDistintos() {
        String primeiro = jwtUtil.gerarToken("ana", "Ana", Set.of("VENDEDOR"), 3);
        String segundo = jwtUtil.gerarToken("ana", "Ana", Set.of("VENDEDOR"), 3);

        assertEquals(3, jwtUtil.validarEExtrairClaims(primeiro).getVersaoToken());
        assertNotEquals(primeiro, segundo);
        assertNotEquals(jwtUtil.hash(primeiro), jwtUtil.hash(segundo));
    }
}
