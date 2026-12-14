package br.com.erp.api.service;

import br.com.erp.api.dto.ContagemAuditoriaDTO;
import br.com.erp.api.dto.IndicadoresAuditoriaDTO;
import br.com.erp.api.dto.PaginaRespostaDTO;
import br.com.erp.api.dto.RegistroAuditoriaDTO;
import br.com.erp.api.entity.RegistroAuditoria;
import br.com.erp.api.entity.RegistroAuditoria.OperacaoAuditada;
import br.com.erp.api.entity.Usuario;
import br.com.erp.api.exception.RecursoNaoEncontradoException;
import br.com.erp.api.repository.AuditoriaRepository;
import br.com.erp.api.repository.AuditoriaRepository.Agrupamento;
import br.com.erp.api.repository.FiltroAuditoria;
import br.com.erp.api.repository.UsuarioRepository;
import br.com.erp.api.util.Periodo;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.transaction.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@ApplicationScoped
public class AuditoriaService {

    /** Modulo dos registros de entrada, saida e troca da propria senha, que nao dependem de permissao. */
    public static final String MODULO_AUTENTICACAO = "AUTENTICACAO";

    private static final int LIMITE_USUARIOS = 10;
    private static final int LIMITE_GRUPOS = 50;

    @Inject
    private AuditoriaRepository auditoriaRepository;

    @Inject
    private UsuarioRepository usuarioRepository;

    /**
     * Grava em transacao propria, independente da operacao auditada.
     *
     * @param loginInformado login digitado em uma tentativa de entrada, quando nao ha usuario autenticado
     */
    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public void registrar(RegistroAuditoria registro, String loginInformado) {
        if (registro.getUsuarioLogin() == null && loginInformado != null) {
            Optional<Usuario> usuario = loginInformado.indexOf('\0') >= 0
                    ? Optional.empty()
                    : usuarioRepository.buscarPorLoginSemCaixa(loginInformado.trim());
            usuario.ifPresentOrElse(
                    u -> registro.comUsuario(u.getId(), u.getLogin()),
                    () -> registro.comDetalhes(juntar(registro.getDetalhes(),
                            "Login inexistente: " + mascarar(loginInformado))));
        }
        auditoriaRepository.gravar(registro);
    }

    /** Quem erra o campo pode ter digitado a senha no lugar do login: so o comeco e guardado. */
    static String mascarar(String login) {
        String limpo = login.trim();
        return limpo.substring(0, Math.min(2, limpo.length() / 2)) + "***";
    }

    private static String juntar(String atual, String novo) {
        return atual == null ? novo : atual + "; " + novo;
    }

    public PaginaRespostaDTO<RegistroAuditoriaDTO> listar(FiltroAuditoria filtro, int pagina, int tamanho) {
        List<RegistroAuditoriaDTO> conteudo = auditoriaRepository.listarPaginado(filtro, pagina, tamanho).stream()
                .map(RegistroAuditoriaDTO::new)
                .toList();
        return new PaginaRespostaDTO<>(conteudo, pagina, tamanho, auditoriaRepository.contar(filtro).getTotal());
    }

    public RegistroAuditoriaDTO buscarPorId(Long id) {
        return auditoriaRepository.buscarPorId(id).map(RegistroAuditoriaDTO::new)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Registro de auditoria não encontrado: id " + id));
    }

    /** @param filtro criterios adicionais; as datas dele sao substituidas pelas do periodo */
    public IndicadoresAuditoriaDTO indicadores(Periodo periodo, FiltroAuditoria filtro) {
        FiltroAuditoria f = new FiltroAuditoria(filtro.usuario(), periodo.primeiroInstante(), periodo.limite(),
                filtro.operacao(), filtro.modulo(), filtro.resultado());
        long[] distintos = auditoriaRepository.contarDistintos(f);
        List<ContagemAuditoriaDTO> porOperacao = auditoriaRepository.agrupar(f, Agrupamento.OPERACAO, LIMITE_GRUPOS);
        long loginsRecusados = porOperacao.stream()
                .filter(c -> OperacaoAuditada.LOGIN.name().equals(c.getChave()))
                .mapToLong(c -> c.getFalha() + c.getNegado()).sum();

        return new IndicadoresAuditoriaDTO(periodo.inicio(), periodo.fim(), auditoriaRepository.contar(f),
                distintos[0], distintos[1], loginsRecusados, porOperacao,
                auditoriaRepository.agrupar(f, Agrupamento.MODULO, LIMITE_GRUPOS),
                auditoriaRepository.agrupar(f, Agrupamento.USUARIO, LIMITE_USUARIOS),
                completarDias(periodo, auditoriaRepository.agruparPorDia(f)));
    }

    private static List<ContagemAuditoriaDTO> completarDias(Periodo periodo, List<ContagemAuditoriaDTO> comRegistros) {
        Map<String, ContagemAuditoriaDTO> porDia = comRegistros.stream()
                .collect(Collectors.toMap(ContagemAuditoriaDTO::getChave, Function.identity()));
        return periodo.dias().stream()
                .map(dia -> porDia.getOrDefault(dia.toString(),
                        new ContagemAuditoriaDTO(dia.toString(), 0, 0, 0, 0)))
                .toList();
    }
}
