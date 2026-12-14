/** Contratos da API. Campos nulos sao omitidos do JSON, por isso os opcionais usam "?". */
export const MODULOS = [
  'DASHBOARD', 'CLIENTES', 'PRODUTOS', 'PEDIDOS', 'FINANCEIRO', 'RELATORIO_VENDAS',
  'RELATORIO_FINANCEIRO', 'RELATORIO_ESTOQUE', 'USUARIOS', 'PERFIS', 'AUDITORIA',
] as const;
export type Modulo = (typeof MODULOS)[number];

export const OPERACOES = ['VISUALIZAR', 'INCLUIR', 'EDITAR', 'EXCLUIR'] as const;
export type Operacao = (typeof OPERACOES)[number];

export type Permissao = `${Modulo}:${Operacao}`;

export interface Pagina<T> {
  conteudo: T[];
  pagina: number;
  tamanho: number;
  totalElementos: number;
  totalPaginas: number;
}

export interface Sessao {
  id: number;
  login: string;
  nome: string;
  perfis: string[];
  permissoes: string[];
  expiraEmSegundos: number;
}

export interface RespostaLogin extends Sessao {
  token: string;
}

export interface PerfilResumo {
  id: number;
  nome: string;
}

export interface Usuario {
  id: number;
  nome: string;
  login: string;
  ativo: boolean;
  dataCadastro?: string;
  versao: number;
  perfis: PerfilResumo[];
  permissoesDiretas?: string[];
  permissoesEfetivas?: string[];
  ultimoAcesso?: string;
  gerenciavel?: boolean;
}

export interface Perfil {
  id: number;
  nome: string;
  descricao?: string;
  permissoes: string[];
  sistema: boolean;
  totalUsuarios: number;
  gerenciavel: boolean;
  versao: number;
}

export interface ModuloCatalogo {
  modulo: string;
  rotulo: string;
  operacoes: string[];
}

export interface RegistroAuditoria {
  id: number;
  dataHora: string;
  usuarioId?: number;
  usuarioLogin?: string;
  operacao: string;
  modulo: string;
  acao: string;
  recursoId?: string;
  recurso?: string;
  resultado: string;
  statusHttp: number;
  metodo: string;
  caminho: string;
  ip?: string;
  detalhes?: string;
}

export interface Contagem {
  chave: string;
  total: number;
  sucesso: number;
  falha: number;
  negado: number;
}

export interface IndicadoresAuditoria {
  periodoInicio: string;
  periodoFim: string;
  total: Omit<Contagem, 'chave'>;
  usuarios: number;
  enderecosIp: number;
  loginsRecusados: number;
  porOperacao: Contagem[];
  porModulo: Contagem[];
  porUsuario: Contagem[];
  porDia: Contagem[];
}

export interface Uso {
  chave: string;
  consultas: number;
  alteracoes: number;
  total: number;
  usuarios: number;
}

export interface Dashboard {
  periodoInicio: string;
  periodoFim: string;
  usuarios: { ativos: number; inativos: number; comAtividade: number };
  operacoes: {
    total: number;
    consultas: number;
    alteracoes: number;
    totalPeriodoAnterior: number;
    logins: number;
    falhas: number;
    negados: number;
  };
  porModulo: Uso[];
  porDia: Uso[];
  negocio: {
    clientesAtivos?: number;
    produtosAtivos?: number;
    produtosEstoqueBaixo?: number;
    pedidosFinalizados?: number;
    totalFaturado?: number;
    entradasCaixa?: number;
    saidasCaixa?: number;
  };
}

export interface Cliente {
  id: number;
  nome: string;
  cpfCnpj: string;
  telefone?: string;
  email: string;
  endereco?: string;
  cidade?: string;
  estado?: string;
  cep?: string;
  status: 'ATIVO' | 'INATIVO';
  dataCadastro: string;
  versao: number;
}

export interface HistoricoCliente {
  id: number;
  operacao: string;
  usuarioResponsavel: string;
  dataHora: string;
  detalhes?: string;
}

export interface Produto {
  id: number;
  codigo: string;
  descricao: string;
  categoria?: string;
  preco: number;
  quantidade: number;
  estoqueMinimo: number;
  fornecedor?: string;
  ativo: boolean;
  estoqueBaixo: boolean;
  imagemUrl?: string;
  /** Muda com os dados cadastrais, e nao com o estoque. */
  versao: number;
}

export interface ItemPedido {
  id: number;
  produtoId: number;
  produtoDescricao: string;
  quantidade: number;
  valorUnitario: number;
  desconto: number;
  subtotal: number;
}

export type StatusPedido = 'ABERTO' | 'FINALIZADO' | 'CANCELADO';

export interface Pedido {
  numero: number;
  clienteId: number;
  clienteNome: string;
  data: string;
  status: StatusPedido;
  valorTotal: number;
  itens: ItemPedido[];
}

export type StatusFinanceiro = 'PENDENTE' | 'PAGO' | 'ATRASADO' | 'CANCELADO';

export interface Lancamento {
  id: number;
  tipo: 'A_RECEBER' | 'A_PAGAR';
  clienteId?: number;
  clienteNome?: string;
  pedidoNumero?: number;
  fornecedor?: string;
  valor: number;
  vencimento: string;
  status: StatusFinanceiro;
  dataLancamento: string;
  dataPagamento?: string;
}

export interface ProdutoVendido {
  codigo: string;
  descricao: string;
  quantidadeVendida: number;
  totalVendido: number;
}

export interface TopCliente {
  clienteId: number;
  nome: string;
  totalPedidos: number;
  totalComprado: number;
}

export interface Faturamento {
  totalPedidos: number;
  totalFaturado: number;
}

export interface FluxoCaixa {
  totalEntradas: number;
  totalSaidas: number;
  saldo: number;
}

export interface ProdutoSemEstoque {
  id: number;
  codigo: string;
  descricao: string;
  quantidade: number;
  estoqueMinimo: number;
}
