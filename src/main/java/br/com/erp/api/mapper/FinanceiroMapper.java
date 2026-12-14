package br.com.erp.api.mapper;

import java.time.LocalDate;
import br.com.erp.api.dto.FinanceiroDTO;
import br.com.erp.api.entity.Financeiro;

import javax.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class FinanceiroMapper {

    public FinanceiroDTO paraDTO(Financeiro f) {
        if (f == null) {
            return null;
        }
        FinanceiroDTO dto = new FinanceiroDTO();
        dto.setId(f.getId());
        dto.setTipo(f.getTipo().name());
        if (f.getCliente() != null) {
            dto.setClienteId(f.getCliente().getId());
            dto.setClienteNome(f.getCliente().getNome());
        }
        if (f.getPedido() != null) {
            dto.setPedidoNumero(f.getPedido().getNumero());
        }
        dto.setFornecedor(f.getFornecedor());
        dto.setValor(f.getValor());
        dto.setVencimento(f.getVencimento());
        dto.setStatus(f.statusEm(LocalDate.now()).name());
        dto.setDataLancamento(f.getDataLancamento());
        dto.setDataPagamento(f.getDataPagamento());
        return dto;
    }
}
