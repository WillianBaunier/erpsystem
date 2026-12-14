/** Textos exibidos para os codigos da API. */
export const ROTULO_MODULO: Record<string, string> = {
  DASHBOARD: 'Dashboard geral',
  CLIENTES: 'Clientes',
  PRODUTOS: 'Produtos e estoque',
  PEDIDOS: 'Pedidos',
  FINANCEIRO: 'Financeiro',
  RELATORIO_VENDAS: 'Relatórios de vendas',
  RELATORIO_FINANCEIRO: 'Relatórios financeiros',
  RELATORIO_ESTOQUE: 'Relatórios de estoque',
  USUARIOS: 'Usuários',
  PERFIS: 'Perfis e permissões',
  AUDITORIA: 'Auditoria',
  AUTENTICACAO: 'Autenticação',
};

export const ROTULO_OPERACAO: Record<string, string> = {
  LOGIN: 'Login',
  LOGOUT: 'Logout',
  VISUALIZAR: 'Visualizar',
  EXPORTAR: 'Exportar',
  INCLUIR: 'Incluir',
  EDITAR: 'Editar',
  EXCLUIR: 'Excluir',
};

export const ROTULO_RESULTADO: Record<string, string> = {
  SUCESSO: 'Sucesso',
  FALHA: 'Falha',
  NEGADO: 'Acesso negado',
};

export function rotular(rotulos: Record<string, string>, codigo: string): string {
  return rotulos[codigo] ?? codigo;
}

export function opcoesDe(rotulos: Record<string, string>, todos: string): { valor: string; rotulo: string }[] {
  return [{ valor: '', rotulo: todos }, ...Object.entries(rotulos).map(([valor, rotulo]) => ({ valor, rotulo }))];
}
