import type { Permissao } from '../api/tipos';
import type { NomeIcone } from '../components/Icone';

export interface ItemMenu {
  para: string;
  rotulo: string;
  descricao: string;
  icone: NomeIcone;
  /** Basta uma delas para o item aparecer e a rota abrir. */
  alguma: Permissao[];
}

export const RELATORIOS: Permissao[] = [
  'RELATORIO_VENDAS:VISUALIZAR', 'RELATORIO_FINANCEIRO:VISUALIZAR', 'RELATORIO_ESTOQUE:VISUALIZAR',
];

export const MENU: { titulo: string; itens: ItemMenu[] }[] = [
  {
    titulo: 'Vendas',
    itens: [
      { para: '/clientes', rotulo: 'Clientes', descricao: 'Cadastro e contatos', icone: 'clientes', alguma: ['CLIENTES:VISUALIZAR'] },
      { para: '/produtos', rotulo: 'Produtos', descricao: 'Catálogo e estoque', icone: 'produtos', alguma: ['PRODUTOS:VISUALIZAR'] },
      { para: '/pedidos', rotulo: 'Pedidos', descricao: 'Vendas em andamento e concluídas', icone: 'pedidos', alguma: ['PEDIDOS:VISUALIZAR'] },
    ],
  },
  {
    titulo: 'Gestão',
    itens: [
      { para: '/financeiro', rotulo: 'Financeiro', descricao: 'Contas a receber e a pagar', icone: 'financeiro', alguma: ['FINANCEIRO:VISUALIZAR'] },
      { para: '/relatorios', rotulo: 'Relatórios', descricao: 'Vendas, caixa e estoque', icone: 'relatorios', alguma: RELATORIOS },
    ],
  },
  {
    titulo: 'Administração',
    itens: [
      { para: '/usuarios', rotulo: 'Usuários', descricao: 'Pessoas com acesso ao sistema', icone: 'usuarios', alguma: ['USUARIOS:VISUALIZAR'] },
      { para: '/perfis', rotulo: 'Perfis e permissões', descricao: 'O que cada perfil pode fazer', icone: 'perfis', alguma: ['PERFIS:VISUALIZAR'] },
      { para: '/auditoria', rotulo: 'Auditoria', descricao: 'Histórico de atividades', icone: 'auditoria', alguma: ['AUDITORIA:VISUALIZAR'] },
    ],
  },
];
