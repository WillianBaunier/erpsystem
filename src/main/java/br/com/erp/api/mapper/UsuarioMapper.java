package br.com.erp.api.mapper;

import br.com.erp.api.dto.PerfilResumoDTO;
import br.com.erp.api.dto.UsuarioDTO;
import br.com.erp.api.entity.Perfil;
import br.com.erp.api.entity.Permissao;
import br.com.erp.api.entity.Usuario;
import br.com.erp.api.util.Datas;

import javax.enterprise.context.ApplicationScoped;

import java.time.Instant;
import java.util.Comparator;
import java.util.stream.Stream;

@ApplicationScoped
public class UsuarioMapper {

    /** Dados da listagem: sem permissoes, que exigiriam consultas adicionais por usuario. */
    public UsuarioDTO paraResumo(Usuario u) {
        UsuarioDTO dto = new UsuarioDTO();
        dto.setId(u.getId());
        dto.setNome(u.getNome());
        dto.setLogin(u.getLogin());
        dto.setAtivo(u.isAtivo());
        dto.setDataCadastro(u.getDataCadastro());
        dto.setVersao(u.getVersao());
        dto.setPerfis(u.getPerfis().stream()
                .sorted(Comparator.comparing(Perfil::getNome))
                .map(p -> new PerfilResumoDTO(p.getId(), p.getNome()))
                .toList());
        return dto;
    }

    public UsuarioDTO paraDetalhe(Usuario u, Instant ultimoAcesso, boolean gerenciavel) {
        UsuarioDTO dto = paraResumo(u);
        dto.setPermissoesDiretas(u.getPermissoesDiretas().stream().map(Permissao::chave).sorted().toList());
        dto.setPermissoesEfetivas(Stream.concat(
                        u.getPerfis().stream().flatMap(p -> p.getPermissoes().stream()),
                        u.getPermissoesDiretas().stream())
                .map(Permissao::chave).distinct().sorted().toList());
        dto.setUltimoAcesso(Datas.noFusoDoServidor(ultimoAcesso));
        dto.setGerenciavel(gerenciavel);
        return dto;
    }
}
