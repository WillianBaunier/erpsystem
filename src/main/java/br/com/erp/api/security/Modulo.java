package br.com.erp.api.security;

import java.util.EnumSet;
import java.util.Set;

import static br.com.erp.api.security.Operacao.*;

/**
 * Modulos do sistema e as operacoes que existem em cada um (ex.: produtos nao sao excluidos, e sim
 * marcados como inativos pela edicao). Catalogo unico: o que nao estiver aqui nao pode ser concedido.
 * Ao incluir um modulo, conceda-o ao ADMINISTRADOR em um novo script de /sql.
 */
public enum Modulo {

    DASHBOARD("Dashboard geral", VISUALIZAR),
    CLIENTES("Clientes", VISUALIZAR, INCLUIR, EDITAR, EXCLUIR),
    PRODUTOS("Produtos e estoque", VISUALIZAR, INCLUIR, EDITAR),
    PEDIDOS("Pedidos", VISUALIZAR, INCLUIR, EDITAR, EXCLUIR),
    FINANCEIRO("Financeiro", VISUALIZAR, INCLUIR, EDITAR),
    RELATORIO_VENDAS("Relatórios de vendas", VISUALIZAR),
    RELATORIO_FINANCEIRO("Relatórios financeiros", VISUALIZAR),
    RELATORIO_ESTOQUE("Relatórios de estoque", VISUALIZAR),
    USUARIOS("Usuários", VISUALIZAR, INCLUIR, EDITAR, EXCLUIR),
    PERFIS("Perfis e permissões", VISUALIZAR, INCLUIR, EDITAR, EXCLUIR),
    AUDITORIA("Auditoria", VISUALIZAR);

    private final String rotulo;
    private final Set<Operacao> operacoes;

    Modulo(String rotulo, Operacao primeira, Operacao... demais) {
        this.rotulo = rotulo;
        this.operacoes = EnumSet.of(primeira, demais);
    }

    public String getRotulo() {
        return rotulo;
    }

    public Set<Operacao> getOperacoes() {
        return Set.copyOf(operacoes);
    }

    public boolean permite(Operacao operacao) {
        return operacoes.contains(operacao);
    }
}
