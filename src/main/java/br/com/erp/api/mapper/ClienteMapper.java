package br.com.erp.api.mapper;

import br.com.erp.api.dto.ClienteDTO;
import br.com.erp.api.entity.Cliente;

import javax.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ClienteMapper {

    public ClienteDTO paraDTO(Cliente c) {
        if (c == null) {
            return null;
        }
        ClienteDTO dto = new ClienteDTO();
        dto.setId(c.getId());
        dto.setNome(c.getNome());
        dto.setCpfCnpj(c.getCpfCnpj());
        dto.setTelefone(c.getTelefone());
        dto.setEmail(c.getEmail());
        dto.setEndereco(c.getEndereco());
        dto.setCidade(c.getCidade());
        dto.setEstado(c.getEstado());
        dto.setCep(c.getCep());
        dto.setStatus(c.getStatus().name());
        dto.setDataCadastro(c.getDataCadastro());
        dto.setVersao(c.getVersao());
        return dto;
    }

    public void copiarParaEntidade(ClienteDTO dto, Cliente c) {
        c.setNome(dto.getNome());
        c.setCpfCnpj(dto.getCpfCnpj());
        c.setTelefone(dto.getTelefone());
        c.setEmail(dto.getEmail());
        c.setEndereco(dto.getEndereco());
        c.setCidade(dto.getCidade());
        c.setEstado(dto.getEstado());
        c.setCep(dto.getCep());
    }
}
