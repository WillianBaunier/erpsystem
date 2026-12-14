package br.com.erp.api.mapper;

import br.com.erp.api.dto.PerfilDTO;
import br.com.erp.api.entity.Perfil;
import br.com.erp.api.entity.Permissao;

import javax.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class PerfilMapper {

    public PerfilDTO paraDTO(Perfil p, long totalUsuarios, boolean gerenciavel) {
        PerfilDTO dto = new PerfilDTO();
        dto.setId(p.getId());
        dto.setNome(p.getNome());
        dto.setDescricao(p.getDescricao());
        dto.setPermissoes(p.getPermissoes().stream().map(Permissao::chave).sorted().toList());
        dto.setSistema(p.isSistema());
        dto.setTotalUsuarios(totalUsuarios);
        dto.setGerenciavel(gerenciavel);
        dto.setVersao(p.getVersao());
        return dto;
    }
}
