package br.com.erp.api.mapper;

import br.com.erp.api.dto.ItemPedidoDTO;
import br.com.erp.api.dto.PedidoDTO;
import br.com.erp.api.entity.ItemPedido;
import br.com.erp.api.entity.Pedido;

import javax.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class PedidoMapper {

    public PedidoDTO paraDTO(Pedido p) {
        if (p == null) {
            return null;
        }
        PedidoDTO dto = new PedidoDTO();
        dto.setNumero(p.getNumero());
        dto.setClienteId(p.getCliente().getId());
        dto.setClienteNome(p.getCliente().getNome());
        dto.setData(p.getData());
        dto.setStatus(p.getStatus().name());
        dto.setValorTotal(p.getValorTotal());
        dto.setItens(p.getItens().stream().map(this::itemParaDTO).toList());
        return dto;
    }

    public ItemPedidoDTO itemParaDTO(ItemPedido i) {
        ItemPedidoDTO dto = new ItemPedidoDTO();
        dto.setId(i.getId());
        dto.setProdutoId(i.getProduto().getId());
        dto.setProdutoDescricao(i.getProduto().getDescricao());
        dto.setQuantidade(i.getQuantidade());
        dto.setValorUnitario(i.getValorUnitario());
        dto.setDesconto(i.getDesconto());
        dto.setSubtotal(i.getSubtotal());
        return dto;
    }
}
