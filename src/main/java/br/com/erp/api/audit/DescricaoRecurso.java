package br.com.erp.api.audit;

import br.com.erp.api.dto.*;

/**
 * Identifica o registro afetado a partir da resposta do endpoint, sem que cada endpoint precise faze-lo.
 * So usa dados de negocio pouco sensiveis: documentos, contatos e enderecos nao vao para a auditoria.
 */
public record DescricaoRecurso(String id, String nome, String detalhes) {

    private static final DescricaoRecurso VAZIA = new DescricaoRecurso(null, null, null);

    public static DescricaoRecurso de(Object resposta) {
        if (resposta instanceof ClienteDTO c) {
            return nova(c.getId(), c.getNome(), "Situação: " + c.getStatus());
        }
        if (resposta instanceof ProdutoDTO p) {
            return nova(p.getId(), p.getCodigo() + " - " + p.getDescricao(), "Preço: " + p.getPreco()
                    + "; Estoque: " + p.getQuantidade() + "; Estoque mínimo: " + p.getEstoqueMinimo()
                    + "; Ativo: " + (Boolean.TRUE.equals(p.getAtivo()) ? "sim" : "não"));
        }
        if (resposta instanceof PedidoDTO p) {
            return nova(p.getNumero(), "Pedido " + p.getNumero() + " - " + p.getClienteNome(),
                    "Situação: " + p.getStatus() + "; Itens: " + (p.getItens() == null ? 0 : p.getItens().size())
                            + "; Total: " + p.getValorTotal());
        }
        if (resposta instanceof FinanceiroDTO f) {
            String pessoa = f.getFornecedor() != null ? f.getFornecedor() : f.getClienteNome();
            return nova(f.getId(), ("A_PAGAR".equals(f.getTipo()) ? "Conta a pagar - " : "Conta a receber - ") + pessoa,
                    "Valor: " + f.getValor() + "; Vencimento: " + f.getVencimento() + "; Situação: " + f.getStatus());
        }
        if (resposta instanceof UsuarioDTO u) {
            return nova(u.getId(), u.getLogin(), null);
        }
        if (resposta instanceof PerfilDTO p) {
            return nova(p.getId(), p.getNome(), null);
        }
        if (resposta instanceof ErroDTO e) {
            return new DescricaoRecurso(null, null, e.getMensagem());
        }
        return VAZIA;
    }

    private static DescricaoRecurso nova(Long id, String nome, String detalhes) {
        return new DescricaoRecurso(id == null ? null : id.toString(), nome, detalhes);
    }
}
