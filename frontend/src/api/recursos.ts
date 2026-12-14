import { buscar, buscarArquivo, enviarPost, enviarPut, excluir } from './http';
import type {
  Cliente, Dashboard, Faturamento, FluxoCaixa, HistoricoCliente, IndicadoresAuditoria, Lancamento,
  ModuloCatalogo, Pagina, Pedido, Perfil, Produto, ProdutoSemEstoque, ProdutoVendido, RegistroAuditoria,
  RespostaLogin, Sessao, TopCliente, Usuario,
} from './tipos';
import type { Periodo } from '../utils/periodo';

type Filtros = Record<string, string | number | boolean | undefined>;
type Sinal = AbortSignal | undefined;

export interface NovoItem {
  produtoId: number;
  quantidade: number;
  valorUnitario: number;
  desconto: number;
}

export type DadosCliente = Omit<Cliente, 'id' | 'status' | 'dataCadastro' | 'versao'>;
export type DadosProduto = Omit<Produto, 'id' | 'quantidade' | 'estoqueBaixo' | 'imagemUrl' | 'versao'>;
export interface DadosUsuario {
  nome: string;
  perfis: number[];
  permissoes: string[];
}
export interface DadosPerfil {
  nome: string;
  descricao?: string;
  permissoes: string[];
  versao?: number;
}

export const autenticacao = {
  entrar: (login: string, senha: string) => enviarPost<RespostaLogin>('/auth/login', { login, senha }),
  consultar: (sinal?: Sinal) => buscar<Sessao>('/auth/me', { sinal }),
  sair: () => enviarPost<void>('/auth/logout'),
  trocarSenha: (senhaAtual: string, novaSenha: string) =>
    enviarPost<RespostaLogin>('/auth/senha', { senhaAtual, novaSenha }),
};

export const usuarios = {
  listar: (consulta: Filtros, sinal?: Sinal) => buscar<Pagina<Usuario>>('/usuarios', { consulta, sinal }),
  consultar: (id: number, sinal?: Sinal) => buscar<Usuario>(`/usuarios/${id}`, { sinal }),
  cadastrar: (dados: DadosUsuario & { login: string; senha: string }) => enviarPost<Usuario>('/usuarios', dados),
  editar: (id: number, dados: DadosUsuario & { versao: number }) => enviarPut<Usuario>(`/usuarios/${id}`, dados),
  desativar: (id: number) => excluir(`/usuarios/${id}`),
  reativar: (id: number) => enviarPost<Usuario>(`/usuarios/${id}/reativar`),
  redefinirSenha: (id: number, novaSenha: string) => enviarPost<void>(`/usuarios/${id}/senha`, { novaSenha }),
};

export const perfis = {
  listar: (sinal?: Sinal) => buscar<Perfil[]>('/perfis', { sinal }),
  consultar: (id: number, sinal?: Sinal) => buscar<Perfil>(`/perfis/${id}`, { sinal }),
  catalogo: (sinal?: Sinal) => buscar<ModuloCatalogo[]>('/perfis/catalogo', { sinal }),
  cadastrar: (dados: DadosPerfil) => enviarPost<Perfil>('/perfis', dados),
  editar: (id: number, dados: DadosPerfil) => enviarPut<Perfil>(`/perfis/${id}`, dados),
  excluir: (id: number) => excluir(`/perfis/${id}`),
};

export const auditoria = {
  listar: (consulta: Filtros, sinal?: Sinal) => buscar<Pagina<RegistroAuditoria>>('/auditoria', { consulta, sinal }),
  consultar: (id: number, sinal?: Sinal) => buscar<RegistroAuditoria>(`/auditoria/${id}`, { sinal }),
  indicadores: (consulta: Filtros, sinal?: Sinal) =>
    buscar<IndicadoresAuditoria>('/auditoria/indicadores', { consulta, sinal }),
};

export const dashboard = {
  consultar: (periodo: Periodo, sinal?: Sinal) => buscar<Dashboard>('/dashboard', { consulta: { ...periodo }, sinal }),
};

export const clientes = {
  listar: (consulta: Filtros, sinal?: Sinal) => buscar<Pagina<Cliente>>('/clientes', { consulta, sinal }),
  consultar: (id: number, sinal?: Sinal) => buscar<Cliente>(`/clientes/${id}`, { sinal }),
  historico: (id: number, sinal?: Sinal) => buscar<HistoricoCliente[]>(`/clientes/${id}/historico`, { sinal }),
  cadastrar: (dados: DadosCliente) => enviarPost<Cliente>('/clientes', dados),
  editar: (id: number, dados: DadosCliente & { versao: number }) => enviarPut<Cliente>(`/clientes/${id}`, dados),
  inativar: (id: number) => excluir(`/clientes/${id}`),
};

export const produtos = {
  listar: (consulta: Filtros, sinal?: Sinal) => buscar<Pagina<Produto>>('/produtos', { consulta, sinal }),
  consultar: (id: number, sinal?: Sinal) => buscar<Produto>(`/produtos/${id}`, { sinal }),
  cadastrar: (dados: DadosProduto & { quantidade: number }) => enviarPost<Produto>('/produtos', dados),
  editar: (id: number, dados: DadosProduto & { versao: number }) => enviarPut<Produto>(`/produtos/${id}`, dados),
  movimentar: (id: number, tipo: 'entrada' | 'saida', quantidade: number) =>
    enviarPost<Produto>(`/produtos/${id}/${tipo}`, undefined, { consulta: { quantidade } }),
  imagem: (id: number, sinal?: Sinal) => buscarArquivo(`/produtos/${id}/imagem`, { sinal }),
  enviarImagem: (id: number, arquivo: Blob) => enviarPost<Produto>(`/produtos/${id}/imagem`, arquivo),
};

export const pedidos = {
  listar: (consulta: Filtros, sinal?: Sinal) => buscar<Pagina<Pedido>>('/pedidos', { consulta, sinal }),
  consultar: (numero: number, sinal?: Sinal) => buscar<Pedido>(`/pedidos/${numero}`, { sinal }),
  criar: (clienteId: number, itens: NovoItem[]) => enviarPost<Pedido>('/pedidos', { clienteId, itens }),
  adicionarItem: (numero: number, item: NovoItem) => enviarPost<Pedido>(`/pedidos/${numero}/itens`, item),
  removerItem: (numero: number, itemId: number) => excluir<Pedido>(`/pedidos/${numero}/itens/${itemId}`),
  finalizar: (numero: number) => enviarPost<Pedido>(`/pedidos/${numero}/finalizar`),
  cancelar: (numero: number) => enviarPost<Pedido>(`/pedidos/${numero}/cancelar`),
};

export const financeiro = {
  listar: (tipo: 'receber' | 'pagar', consulta: Filtros, sinal?: Sinal) =>
    buscar<Pagina<Lancamento>>(`/financeiro/contas-${tipo}`, { consulta, sinal }),
  cadastrarContaPagar: (dados: { fornecedor: string; valor: number; vencimento: string }) =>
    enviarPost<Lancamento>('/financeiro/contas-pagar', dados),
  baixar: (id: number) => enviarPost<Lancamento>(`/financeiro/${id}/pagar`),
};

const doPeriodo = <T>(caminho: string) => (periodo: Periodo, sinal?: Sinal) =>
  buscar<T>(`/relatorios/${caminho}`, { consulta: { ...periodo }, sinal });

export const relatorios = {
  produtosVendidos: doPeriodo<ProdutoVendido[]>('produtos-vendidos'),
  topClientes: doPeriodo<TopCliente[]>('clientes'),
  faturamento: doPeriodo<Faturamento>('faturamento'),
  fluxoCaixa: doPeriodo<FluxoCaixa>('fluxo-caixa'),
  semEstoque: (sinal?: Sinal) => buscar<ProdutoSemEstoque[]>('/relatorios/produtos-sem-estoque', { sinal }),
  exportar: (relatorio: 'produtos-vendidos' | 'fluxo-caixa', formato: 'pdf' | 'excel', periodo: Periodo) =>
    buscarArquivo(`/relatorios/${relatorio}/${formato}`, { consulta: { ...periodo } }),
};
