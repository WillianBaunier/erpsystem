import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { App } from '../App';
import { SessaoProvider } from '../auth/SessaoContext';
import { NotificacoesProvider } from '../components/Notificacoes';

type Resposta = { status?: number; corpo?: unknown };
type Rotas = Record<string, Resposta | ((corpo: unknown) => Resposta)>;

const VENDEDOR = {
  id: 2, login: 'vendedor', nome: 'Vera Dias', perfis: ['VENDEDOR'], expiraEmSegundos: 3600,
  permissoes: ['CLIENTES:VISUALIZAR', 'PRODUTOS:VISUALIZAR', 'PEDIDOS:VISUALIZAR', 'PEDIDOS:INCLUIR'],
};
const pagina = (conteudo: unknown[]) => ({ conteudo, pagina: 0, tamanho: 20, totalElementos: conteudo.length, totalPaginas: 1 });

function servir(rotas: Rotas) {
  const chamadas: { rota: string; url: string; corpo: unknown }[] = [];
  vi.stubGlobal('fetch', vi.fn(async (url: string, { method, body }: RequestInit) => {
    const rota = `${method} ${url.split('?')[0]}`;
    const corpo: unknown = typeof body === 'string' ? JSON.parse(body) : undefined;
    chamadas.push({ rota, url, corpo });
    const definida = rotas[rota] ?? { status: 404, corpo: { mensagem: `sem rota de teste: ${rota}` } };
    const { status = 200, corpo: resposta } = typeof definida === 'function' ? definida(corpo) : definida;
    return new Response(resposta === undefined ? null : JSON.stringify(resposta), { status });
  }));
  return chamadas;
}

function abrir(endereco: string, sessao?: typeof VENDEDOR, segundos = 3600) {
  if (sessao) {
    const { expiraEmSegundos: _, ...usuario } = sessao;
    sessionStorage.setItem('erp.sessao', JSON.stringify({ token: 't1', expiraEm: Date.now() + segundos * 1000, usuario }));
  }
  render(
    <MemoryRouter initialEntries={[endereco]} future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
      <SessaoProvider><NotificacoesProvider><App /></NotificacoesProvider></SessaoProvider>
    </MemoryRouter>,
  );
}

const EDITOR = {
  ...VENDEDOR,
  permissoes: ['CLIENTES:VISUALIZAR', 'CLIENTES:EDITAR', 'CLIENTES:EXCLUIR', 'PRODUTOS:VISUALIZAR', 'PRODUTOS:EDITAR'],
};
const CONFLITO = { status: 409, corpo: { mensagem: 'O registro foi alterado por outra pessoa. Atualize a página e tente de novo.' } };

/** Imita a API: confere a versao do cadastro, e a versao do produto nao muda com o estoque. */
function servirRegistro<T extends { id: number; versao: number }>(caminho: string, inicial: T, outras: (atual: () => T, trocar: (novo: Partial<T>) => T) => Rotas = () => ({})) {
  let registro = inicial;
  const trocar = (novo: Partial<T>) => (registro = { ...registro, ...novo });
  const chamadas = servir({
    'GET /api/auth/me': { corpo: EDITOR },
    [`GET ${caminho}`]: () => ({ corpo: registro }),
    [`PUT ${caminho}`]: (corpo) => ((corpo as T).versao !== registro.versao ? CONFLITO : { corpo: trocar({ ...(corpo as T), versao: registro.versao + 1 }) }),
    ...outras(() => registro, trocar),
  });
  return { trocar, atual: () => registro, enviados: () => chamadas.filter(({ rota }) => rota.startsWith('PUT')).map(({ corpo }) => corpo as T) };
}

const PRODUTO = { id: 7, codigo: 'P7', descricao: 'Porca', categoria: 'A', fornecedor: '', preco: 10, quantidade: 10, estoqueMinimo: 0, ativo: true, estoqueBaixo: false, versao: 4 };
const CLIENTE = { id: 3, nome: 'Ana', cpfCnpj: '12345678901', email: 'a@b.c', telefone: '1', cidade: '', status: 'ATIVO', dataCadastro: '2026-01-02T10:00:00', versao: 4 };
const escrever = async (rotulo: RegExp, texto: string) => {
  await userEvent.clear(await screen.findByLabelText(rotulo));
  await userEvent.type(screen.getByLabelText(rotulo), texto);
};
const salvar = () => userEvent.click(screen.getByRole('button', { name: 'Salvar alterações' }));

afterEach(() => vi.unstubAllGlobals());

describe('sessao e rotas', () => {
  it('sem sessao, leva ao login e depois volta a pagina pedida', async () => {
    servir({
      'POST /api/auth/login': { corpo: { ...VENDEDOR, token: 't1' } },
      'GET /api/clientes': { corpo: pagina([]) },
    });
    abrir('/clientes');
    expect(await screen.findByRole('heading', { name: 'Entrar' })).toBeVisible();
    expect(screen.getByText(/Made by Willian/)).toBeVisible();
    await userEvent.type(screen.getByLabelText('Usuário'), 'vendedor');
    await userEvent.type(screen.getByLabelText('Senha'), 'segredo');
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }));
    expect(await screen.findByRole('heading', { name: 'Clientes', level: 1 })).toBeVisible();
  });

  it('mostra a recusa do login sem dizer que a sessao expirou', async () => {
    servir({ 'POST /api/auth/login': { status: 401, corpo: { mensagem: 'Login ou senha invalidos' } } });
    abrir('/login');
    await userEvent.type(screen.getByLabelText('Usuário'), 'x');
    await userEvent.type(screen.getByLabelText('Senha'), 'y');
    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Login ou senha inválidos');
    expect(screen.getByLabelText('Senha')).toHaveValue('');
  });

  it('o menu mostra so o permitido e a URL direta e barrada', async () => {
    const chamadas = servir({ 'GET /api/auth/me': { corpo: VENDEDOR } });
    abrir('/usuarios', VENDEDOR);
    expect(await screen.findByRole('heading', { name: 'Acesso não autorizado' })).toBeVisible();
    const menu = within(screen.getByRole('navigation', { name: 'Menu principal' }));
    expect(menu.getAllByRole('link').map((link) => link.textContent)).toEqual(['Início', 'Clientes', 'Produtos', 'Pedidos']);
    expect(chamadas.map(({ rota }) => rota)).toEqual(['GET /api/auth/me']);
  });

  it('usa as permissoes atuais da API, e nao as guardadas no navegador', async () => {
    servir({ 'GET /api/auth/me': { corpo: { ...VENDEDOR, permissoes: ['PEDIDOS:VISUALIZAR'] } } });
    abrir('/', { ...VENDEDOR, permissoes: [...VENDEDOR.permissoes, 'USUARIOS:VISUALIZAR'] });
    const menu = within(await screen.findByRole('navigation', { name: 'Menu principal' }));
    expect(menu.getAllByRole('link').map((link) => link.textContent)).toEqual(['Início', 'Pedidos']);
  });

  it('um 401 durante o uso encerra a sessao com aviso', async () => {
    servir({ 'GET /api/auth/me': { corpo: VENDEDOR }, 'GET /api/clientes': { status: 401, corpo: { mensagem: 'Sessão encerrada.' } } });
    abrir('/clientes', VENDEDOR);
    expect(await screen.findByText(/Sua sessão expirou/)).toBeVisible();
    expect(sessionStorage.getItem('erp.sessao')).toBeNull();
  });

  it('perto do fim, avisa e renova com a senha', async () => {
    let prazo = 120;
    servir({
      'GET /api/auth/me': () => ({ corpo: { ...VENDEDOR, expiraEmSegundos: prazo } }),
      'POST /api/auth/login': () => {
        prazo = 3600;
        return { corpo: { ...VENDEDOR, token: 't2' } };
      },
    });
    abrir('/', VENDEDOR, 120);
    expect(await screen.findByText(/termina em 2 minutos/)).toBeVisible();
    await userEvent.click(screen.getByRole('button', { name: 'Continuar conectado' }));
    await userEvent.type(screen.getByLabelText(/Senha/), 'segredo');
    await userEvent.click(screen.getByRole('button', { name: 'Renovar sessão' }));
    await waitFor(() => expect(screen.queryByText(/termina em/)).not.toBeInTheDocument());
    expect(sessionStorage.getItem('erp.sessao')).toContain('"token":"t2"');
  });

  it('sair encerra a sessao na API e no navegador', async () => {
    const chamadas = servir({ 'GET /api/auth/me': { corpo: VENDEDOR }, 'POST /api/auth/logout': { status: 204 } });
    abrir('/', VENDEDOR);
    await userEvent.click(await screen.findByRole('button', { name: 'Sair' }));
    expect(await screen.findByRole('heading', { name: 'Entrar' })).toBeVisible();
    expect(chamadas.at(-1)?.rota).toBe('POST /api/auth/logout');
    expect(sessionStorage.getItem('erp.sessao')).toBeNull();
  });
});

describe('telas', () => {
  it('esconde as acoes sem permissao', async () => {
    servir({ 'GET /api/auth/me': { corpo: VENDEDOR }, 'GET /api/clientes': { corpo: pagina([]) } });
    abrir('/clientes', VENDEDOR);
    expect(await screen.findByText('Nenhum cliente cadastrado')).toBeVisible();
    expect(screen.queryByRole('link', { name: 'Novo cliente' })).not.toBeInTheDocument();
  });

  it('mostra as mensagens da API nos campos do formulario', async () => {
    const sessao = { ...VENDEDOR, permissoes: [...VENDEDOR.permissoes, 'CLIENTES:INCLUIR'] };
    const chamadas = servir({
      'GET /api/auth/me': { corpo: sessao },
      'POST /api/clientes': { status: 400, corpo: { mensagem: 'cadastrar.dto.email: email invalido' } },
    });
    abrir('/clientes/novo', sessao);
    await userEvent.click(await screen.findByRole('button', { name: 'Cadastrar cliente' }));
    expect(screen.getByLabelText(/Nome ou razão/)).toHaveAccessibleDescription('Informe o nome');
    expect(chamadas).toHaveLength(1);
    await userEvent.type(screen.getByLabelText(/Nome ou razão/), 'Ana');
    await userEvent.type(screen.getByLabelText(/CPF ou CNPJ/), '123.456.789-01');
    await userEvent.type(screen.getByLabelText(/E-mail/), 'a@b');
    await userEvent.click(screen.getByRole('button', { name: 'Cadastrar cliente' }));
    await waitFor(() => expect(screen.getByLabelText(/E-mail/)).toHaveAccessibleDescription('E-mail inválido'));
    expect(chamadas.at(-1)?.corpo).toEqual({ nome: 'Ana', cpfCnpj: '12345678901', email: 'a@b' });
  });

  it('o preco do item vem do cadastro e pode ser alterado', async () => {
    const produto = { id: 7, codigo: 'P7', descricao: 'Porca', preco: 10.5, quantidade: 8, estoqueMinimo: 0, ativo: true, estoqueBaixo: false };
    const cliente = { id: 3, nome: 'Ana', cpfCnpj: '12345678901', status: 'ATIVO' };
    const chamadas = servir({
      'GET /api/auth/me': { corpo: VENDEDOR },
      'GET /api/clientes/3': { corpo: cliente },
      'GET /api/produtos': { corpo: pagina([produto]) },
      'POST /api/pedidos': { status: 201, corpo: { numero: 5 } },
    });
    abrir('/pedidos/novo?cliente=3', VENDEDOR);
    await waitFor(() => expect(screen.getByLabelText(/^Cliente/)).toHaveValue('Ana'));
    await userEvent.type(screen.getByLabelText('Adicionar produto'), 'por');
    await userEvent.click(await screen.findByRole('option', { name: /Porca/ }));
    const valor = screen.getByLabelText('Valor unitário');
    expect(valor).toHaveValue('10,50');
    await userEvent.clear(valor);
    await userEvent.type(valor, '9,9');
    await userEvent.clear(screen.getByLabelText('Quantidade'));
    await userEvent.type(screen.getByLabelText('Quantidade'), '3');
    expect(valor).toHaveValue('9,90');
    await userEvent.click(screen.getByRole('button', { name: 'Criar pedido' }));
    await waitFor(() => expect(chamadas.find(({ rota }) => rota === 'POST /api/pedidos')?.corpo).toEqual({
      clienteId: 3, itens: [{ produtoId: 7, quantidade: 3, valorUnitario: 9.9, desconto: 0 }],
    }));
  });

  it('confirma antes de desativar e mantem o erro no dialogo', async () => {
    const admin = { ...VENDEDOR, id: 1, permissoes: ['USUARIOS:VISUALIZAR', 'USUARIOS:EXCLUIR', 'USUARIOS:EDITAR'] };
    const chamadas = servir({
      'GET /api/auth/me': { corpo: admin },
      'GET /api/perfis': { corpo: [] },
      'GET /api/perfis/catalogo': { corpo: [] },
      'GET /api/usuarios/9': { corpo: { id: 9, nome: 'Leo', login: 'leo', ativo: true, versao: 1, perfis: [], permissoesDiretas: [], permissoesEfetivas: [], gerenciavel: true } },
      'DELETE /api/usuarios/9': { status: 409, corpo: { mensagem: 'O sistema precisa ter ao menos um administrador ativo' } },
    });
    abrir('/usuarios/9', admin);
    await userEvent.click(await screen.findByRole('button', { name: 'Desativar' }));
    expect(chamadas.some(({ rota }) => rota.startsWith('DELETE'))).toBe(false);
    const dialogo = within(screen.getByRole('dialog'));
    await userEvent.click(dialogo.getByRole('button', { name: 'Desativar' }));
    expect(await dialogo.findByRole('alert')).toHaveTextContent('ao menos um administrador ativo');
  });
});

describe('edicao simultanea', () => {
  it('produto alterado por outra pessoa: avisa, mantem o digitado e so descarta a pedido', async () => {
    const api = servirRegistro('/api/produtos/7', PRODUTO);
    abrir('/produtos/7', EDITOR);
    await escrever(/^Fornecedor/, 'Forn B');
    api.trocar({ preco: 99.9, versao: 5 });
    await salvar();
    expect(await screen.findByRole('alert')).toHaveTextContent('Outra pessoa alterou este registro');
    expect(screen.getByLabelText(/^Fornecedor/)).toHaveValue('Forn B');
    expect(api.atual().preco).toBe(99.9);
    await userEvent.click(screen.getByRole('button', { name: /carregar os dados atuais/i }));
    expect(screen.getByLabelText(/^Preço/)).toHaveValue('99,90');
    expect(screen.getByLabelText(/^Fornecedor/)).toHaveValue('');
    await escrever(/^Fornecedor/, 'Forn B');
    await salvar();
    expect(await screen.findByText('Produto atualizado.')).toBeVisible();
    expect(api.atual()).toMatchObject({ preco: 99.9, fornecedor: 'Forn B', versao: 6 });
  });

  it('produto salva quando so o estoque mudou, sem enviar a quantidade, e mostra o estoque atual', async () => {
    const api = servirRegistro('/api/produtos/7', PRODUTO);
    abrir('/produtos/7', EDITOR);
    await escrever(/^Categoria/, 'B');
    api.trocar({ quantidade: 9 });
    await salvar();
    expect(await screen.findByText('Produto atualizado.')).toBeVisible();
    expect(api.enviados()[0]).not.toHaveProperty('quantidade');
    expect(screen.getByText('Disponível').parentElement).toHaveTextContent('9');
    await escrever(/^Categoria/, 'C');
    await salvar();
    await waitFor(() => expect(api.atual()).toMatchObject({ categoria: 'C', versao: 6 }));
  });

  it('movimentar o estoque na tela nao esconde a alteracao cadastral de outra pessoa', async () => {
    const api = servirRegistro('/api/produtos/7', PRODUTO, (atual, trocar) => ({
      'POST /api/produtos/7/entrada': () => ({ corpo: trocar({ quantidade: atual().quantidade + 1 }) }),
    }));
    abrir('/produtos/7', EDITOR);
    await screen.findByLabelText(/^Categoria/);
    api.trocar({ preco: 99.9, versao: 5 });
    await userEvent.click(screen.getByRole('button', { name: 'Registrar entrada' }));
    const dialogo = within(screen.getByRole('dialog'));
    await userEvent.type(dialogo.getByLabelText(/Quantidade/), '1');
    await userEvent.click(dialogo.getByRole('button', { name: 'Registrar entrada' }));
    expect(await screen.findByText(/Entrada registrada/)).toBeVisible();
    await salvar();
    expect(await screen.findByRole('alert')).toHaveTextContent('Outra pessoa alterou este registro');
    expect(api.enviados()[0]?.versao).toBe(4);
  });

  it('um 409 por codigo repetido continua mostrando a mensagem da API', async () => {
    servirRegistro('/api/produtos/7', PRODUTO, () => ({
      'PUT /api/produtos/7': { status: 409, corpo: { mensagem: 'Ja existe outro produto cadastrado com este codigo' } },
    }));
    abrir('/produtos/7', EDITOR);
    await screen.findByLabelText(/^Categoria/);
    await salvar();
    expect(await screen.findByRole('alert')).toHaveTextContent(/existe outro produto/);
    expect(screen.queryByRole('button', { name: /carregar os dados atuais/i })).not.toBeInTheDocument();
  });

  it('cliente alterado por outra pessoa gera aviso; inativar na propria tela, nao', async () => {
    const api = servirRegistro('/api/clientes/3', CLIENTE, (atual, trocar) => ({
      'DELETE /api/clientes/3': () => {
        trocar({ status: 'INATIVO', versao: atual().versao + 1 });
        return { status: 204 };
      },
    }));
    abrir('/clientes/3', EDITOR);
    await escrever(/^Cidade/, 'Recife');
    await userEvent.click(screen.getByRole('button', { name: 'Inativar' }));
    await userEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Inativar' }));
    expect(await screen.findByText('Inativo')).toBeVisible();
    await salvar();
    expect(await screen.findByText('Cliente atualizado.')).toBeVisible();
    expect(api.atual()).toMatchObject({ cidade: 'Recife', versao: 6 });

    await escrever(/^Cidade/, 'Olinda');
    api.trocar({ telefone: '999', versao: 7 });
    await salvar();
    expect(await screen.findByRole('alert')).toHaveTextContent('Outra pessoa alterou este registro');
    expect(screen.getByLabelText(/^Cidade/)).toHaveValue('Olinda');
    expect(api.atual()).toMatchObject({ cidade: 'Recife', telefone: '999' });
  });
});

it('editar o proprio usuario atualiza o nome no cabecalho', async () => {
  let nome = 'Vera Dias';
  const permissoes = ['USUARIOS:VISUALIZAR', 'USUARIOS:EDITAR'];
  const registro = () => ({ corpo: { id: 2, nome, login: 'vendedor', ativo: true, versao: 1, perfis: [], permissoesDiretas: [], permissoesEfetivas: [], gerenciavel: true } });
  servir({
    'GET /api/auth/me': () => ({ corpo: { ...VENDEDOR, nome, permissoes } }),
    'GET /api/perfis': { corpo: [] },
    'GET /api/perfis/catalogo': { corpo: [] },
    'GET /api/usuarios/2': registro,
    'PUT /api/usuarios/2': (corpo) => {
      nome = (corpo as { nome: string }).nome;
      return registro();
    },
  });
  abrir('/usuarios/2', { ...VENDEDOR, permissoes });
  await escrever(/^Nome/, 'Vera Nova');
  await salvar();
  expect(await screen.findByRole('link', { name: 'Minha conta: Vera Nova' })).toBeVisible();
});
