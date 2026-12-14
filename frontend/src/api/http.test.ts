import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { buscar, definirToken, enviarPost, ErroApi, lerCampos, ouvir } from './http';

const responder = (status: number, corpo?: unknown, tipo = 'application/json') =>
  vi.fn(async () => new Response(corpo === undefined ? null : typeof corpo === 'string' ? corpo : JSON.stringify(corpo), { status, headers: { 'Content-Type': tipo } }));

const aoExpirar = vi.fn();
const aoNegar = vi.fn();

beforeEach(() => {
  definirToken('abc');
  ouvir({ aoExpirar, aoNegar });
});
afterEach(() => {
  definirToken(undefined);
  ouvir(undefined);
  vi.clearAllMocks();
  vi.unstubAllGlobals();
});

const falhar = (chamada: Promise<unknown>) => chamada.then(() => { throw new Error('deveria falhar'); }, (erro: ErroApi) => erro);

describe('cliente HTTP', () => {
  it('envia o token e ignora filtros vazios', async () => {
    const fetch = responder(200, { ok: 1 });
    vi.stubGlobal('fetch', fetch);
    await buscar('/clientes', { consulta: { busca: 'ana & bia', status: '', pagina: 0, perfilId: undefined } });
    const [url, opcoes] = fetch.mock.calls[0] as unknown as [string, RequestInit];
    expect(url).toBe('/api/clientes?busca=ana+%26+bia&pagina=0');
    expect((opcoes.headers as Record<string, string>).Authorization).toBe('Bearer abc');
  });

  it('avisa que a sessao expirou no 401, mas nao no login recusado', async () => {
    vi.stubGlobal('fetch', responder(401, { mensagem: 'Token expirado' }));
    await falhar(buscar('/clientes'));
    expect(aoExpirar).toHaveBeenCalledTimes(1);
    definirToken(undefined);
    const erro = await falhar(enviarPost('/auth/login', {}));
    expect(erro.status).toBe(401);
    expect(aoExpirar).toHaveBeenCalledTimes(1);
  });

  it('ignora o 401 de um token que ja foi substituido', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => {
      definirToken('novo');
      return new Response('{}', { status: 401 });
    }));
    await falhar(buscar('/clientes'));
    expect(aoExpirar).not.toHaveBeenCalled();
  });

  it('informa o acesso negado para as permissoes serem revistas', async () => {
    vi.stubGlobal('fetch', responder(403, { mensagem: 'Você não tem permissão' }));
    await falhar(buscar('/usuarios'));
    expect(aoNegar).toHaveBeenCalledTimes(1);
    expect(aoExpirar).not.toHaveBeenCalled();
  });

  it.each([[429, /Aguarde/], [502, /indisponível/], [413, /arquivo/]])('traduz o erro %d que vem em HTML do Nginx', async (status, texto) => {
    vi.stubGlobal('fetch', responder(status, '<html>erro</html>', 'text/html'));
    expect((await falhar(buscar('/x'))).message).toMatch(texto);
  });

  it('mostra a mensagem de regra de negocio acentuada', async () => {
    vi.stubGlobal('fetch', responder(422, { mensagem: 'Pedido nao pode ser finalizado sem itens' }));
    expect((await falhar(enviarPost('/pedidos/1/finalizar'))).message).toBe('Pedido não pode ser finalizado sem itens');
  });

  it('trata a falta de rede', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => { throw new TypeError('Failed to fetch'); }));
    const erro = await falhar(buscar('/x'));
    expect([erro.status, erro.message]).toEqual([0, expect.stringMatching(/conexão/)]);
  });

  it('aceita resposta sem corpo', async () => {
    vi.stubGlobal('fetch', responder(204));
    await expect(enviarPost('/auth/logout')).resolves.toBeUndefined();
  });
});

describe('lerCampos', () => {
  it('distribui as mensagens pelos campos', () =>
    expect(lerCampos('cadastrar.dto.nome: nome e obrigatorio; cadastrar.dto.itens[0].quantidade: quantidade deve ser ao menos 1')).toEqual({
      nome: 'Nome é obrigatório',
      quantidade: 'Quantidade deve ser ao menos 1',
    }));
  it('mantem o texto depois dos dois-pontos da propria mensagem', () =>
    expect(lerCampos('cadastrar.dto.login: login deve ter: letras').login).toBe('Login deve ter: letras'));
  it('nao confunde mensagem comum com campo', () => expect(lerCampos('Cliente inativo nao pode realizar pedidos: Ana')).toEqual({}));
});
