package br.com.erp.api.mapper;

import br.com.erp.api.dto.ProdutoDTO;
import br.com.erp.api.entity.Produto;

import javax.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ProdutoMapper {

    public ProdutoDTO paraDTO(Produto p) {
        if (p == null) {
            return null;
        }
        ProdutoDTO dto = new ProdutoDTO();
        dto.setId(p.getId());
        dto.setCodigo(p.getCodigo());
        dto.setDescricao(p.getDescricao());
        dto.setCategoria(p.getCategoria());
        dto.setPreco(p.getPreco());
        dto.setQuantidade(p.getQuantidade());
        dto.setEstoqueMinimo(p.getEstoqueMinimo());
        dto.setFornecedor(p.getFornecedor());
        dto.setAtivo(p.getAtivo());
        dto.setEstoqueBaixo(p.estoqueBaixo());
        dto.setVersao(p.getVersaoCadastro());
        if (p.getImagemPath() != null) {
            dto.setImagemUrl("/api/produtos/" + p.getId() + "/imagem");
        }
        return dto;
    }

    public void copiarParaEntidade(ProdutoDTO dto, Produto p) {
        p.setCodigo(dto.getCodigo());
        p.setDescricao(dto.getDescricao());
        p.setCategoria(dto.getCategoria());
        p.setPreco(dto.getPreco());
        p.setEstoqueMinimo(dto.getEstoqueMinimo());
        p.setFornecedor(dto.getFornecedor());
        if (dto.getAtivo() != null) {
            p.setAtivo(dto.getAtivo());
        }
    }
}
