import { acentuar, maiuscula } from '../utils/acentuar';

/** Unico ponto de comunicacao com a API: token, erros e formatos sao tratados aqui. */
export class ErroApi extends Error {
  constructor(
    readonly status: number,
    mensagem: string,
    /** Mensagens por campo do formulario, quando a API recusou a validacao. */
    readonly campos: Record<string, string> = {},
  ) {
    super(mensagem);
    this.name = 'ErroApi';
  }
}

type Valor = string | number | boolean | undefined | null;

interface Opcoes {
  consulta?: Record<string, Valor>;
  corpo?: unknown;
  sinal?: AbortSignal;
}

interface Ouvintes {
  /** A API recusou o token da sessao atual. */
  aoExpirar: () => void;
  /** A API negou uma operacao: as permissoes da tela podem estar desatualizadas. */
  aoNegar: () => void;
}

let token: string | undefined;
let ouvintes: Ouvintes | undefined;

export function definirToken(novo: string | undefined): void {
  token = novo;
}

export function ouvir(novos: Ouvintes | undefined): void {
  ouvintes = novos;
}

export async function buscar<T>(caminho: string, opcoes?: Opcoes): Promise<T> {
  return lerJson<T>(await enviar('GET', caminho, opcoes));
}

export async function enviarPost<T>(caminho: string, corpo?: unknown, opcoes?: Opcoes): Promise<T> {
  return lerJson<T>(await enviar('POST', caminho, { ...opcoes, corpo }));
}

export async function enviarPut<T>(caminho: string, corpo: unknown): Promise<T> {
  return lerJson<T>(await enviar('PUT', caminho, { corpo }));
}

export async function excluir<T = void>(caminho: string): Promise<T> {
  return lerJson<T>(await enviar('DELETE', caminho));
}

export async function buscarArquivo(caminho: string, opcoes?: Opcoes): Promise<{ conteudo: Blob }> {
  return { conteudo: await (await enviar('GET', caminho, opcoes)).blob() };
}

async function enviar(metodo: string, caminho: string, { consulta, corpo, sinal }: Opcoes = {}): Promise<Response> {
  const usado = token;
  const cabecalhos: Record<string, string> = { Accept: 'application/json, */*' };
  if (usado) {
    cabecalhos.Authorization = `Bearer ${usado}`;
  }
  let conteudo: BodyInit | undefined;
  if (corpo instanceof Blob) {
    conteudo = corpo;
    cabecalhos['Content-Type'] = corpo.type || 'application/octet-stream';
  } else if (corpo !== undefined) {
    conteudo = JSON.stringify(corpo);
    cabecalhos['Content-Type'] = 'application/json';
  }

  let resposta: Response;
  try {
    resposta = await fetch(`/api${caminho}${montarConsulta(consulta)}`, {
      method: metodo,
      headers: cabecalhos,
      body: conteudo,
      signal: sinal,
      cache: 'no-store',
    });
  } catch (erro) {
    if (sinal?.aborted) {
      throw erro;
    }
    throw new ErroApi(0, 'Não foi possível falar com o servidor. Verifique sua conexão e tente novamente.');
  }
  if (resposta.ok) {
    return resposta;
  }
  const erro = await lerErro(resposta);
  // um 401 de requisicao antiga nao pode derrubar a sessao que acabou de ser renovada
  if (resposta.status === 401 && usado && usado === token) {
    ouvintes?.aoExpirar();
  } else if (resposta.status === 403) {
    ouvintes?.aoNegar();
  }
  throw erro;
}

function montarConsulta(consulta: Opcoes['consulta']): string {
  const parametros = new URLSearchParams();
  for (const [nome, valor] of Object.entries(consulta ?? {})) {
    if (valor !== undefined && valor !== null && valor !== '') {
      parametros.set(nome, String(valor));
    }
  }
  const texto = parametros.toString();
  return texto && `?${texto}`;
}

async function lerJson<T>(resposta: Response): Promise<T> {
  if (resposta.status === 204) {
    return undefined as T;
  }
  try {
    return (await resposta.json()) as T;
  } catch {
    throw new ErroApi(resposta.status, 'O servidor enviou uma resposta que não pôde ser lida. Tente novamente.');
  }
}

const MENSAGENS: Record<number, string> = {
  401: 'Sua sessão expirou. Entre novamente.',
  403: 'Você não tem permissão para esta operação.',
  404: 'Registro não encontrado.',
  409: 'O registro foi alterado por outra pessoa. Atualize a página e tente de novo.',
  413: 'O arquivo enviado é maior que o permitido.',
  429: 'Muitas requisições em pouco tempo. Aguarde alguns instantes e tente novamente.',
  502: 'O sistema está temporariamente indisponível. Tente novamente em instantes.',
  503: 'O sistema está temporariamente indisponível. Tente novamente em instantes.',
  504: 'O servidor demorou para responder. Tente novamente em instantes.',
};

async function lerErro(resposta: Response): Promise<ErroApi> {
  const padrao = MENSAGENS[resposta.status] ?? 'Não foi possível concluir a operação. Tente novamente.';
  // o Nginx responde em HTML quando recusa a requisicao ou nao alcanca a API
  const corpo: unknown = await resposta.json().catch(() => undefined);
  const mensagem = (corpo as { mensagem?: unknown } | undefined)?.mensagem;
  if (typeof mensagem !== 'string' || !mensagem) {
    return new ErroApi(resposta.status, padrao);
  }
  const campos = lerCampos(mensagem);
  return Object.keys(campos).length > 0
    ? new ErroApi(resposta.status, 'Verifique os campos destacados.', campos)
    : new ErroApi(resposta.status, maiuscula(acentuar(mensagem)));
}

/** "cadastrar.dto.nome: nome e obrigatorio; cadastrar.dto.email: email invalido" por campo. */
export function lerCampos(mensagem: string): Record<string, string> {
  const campos: Record<string, string> = {};
  for (const parte of mensagem.split('; ')) {
    const achado = /^(\w+(?:\.[\w[\]<> ]+)+): (.+)$/s.exec(parte);
    const campo = achado?.[1]?.split('.').filter((trecho) => !trecho.startsWith('<')).pop()?.replace(/\[.*$/, '');
    if (achado && campo) {
      campos[campo] ??= maiuscula(acentuar(achado[2]!));
    }
  }
  return campos;
}

/** Mensagem para exibir, qualquer que seja a falha. */
export function mensagemDe(erro: unknown): string {
  return erro instanceof ErroApi ? erro.message : 'Ocorreu um erro inesperado. Tente novamente.';
}
