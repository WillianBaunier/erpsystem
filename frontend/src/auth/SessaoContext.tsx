import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import type { ReactNode } from 'react';
import { autenticacao } from '../api/recursos';
import { definirToken, ErroApi, ouvir } from '../api/http';
import type { Permissao, RespostaLogin, Sessao } from '../api/tipos';

/**
 * O token fica em sessionStorage: sobrevive ao F5 e some ao fechar a aba. As permissoes guardadas
 * aqui servem so para montar a tela; quem autoriza cada operacao e sempre a API.
 */
const CHAVE = 'erp.sessao';
const INTERVALO_RELOGIO = 5_000;
const INTERVALO_MINIMO_REVISAO = 5_000;

type Identidade = Omit<Sessao, 'expiraEmSegundos'>;

interface SessaoAtiva {
  token: string;
  expiraEm: number;
  usuario: Identidade;
}

export type MotivoSaida = 'expirada' | 'saiu';

interface Contexto {
  usuario?: Identidade;
  /** Verdadeiro enquanto a sessao guardada e conferida com a API. */
  conferindo: boolean;
  falhaAoConferir: boolean;
  segundosRestantes: number;
  motivoSaida?: MotivoSaida;
  entrar(login: string, senha: string): Promise<void>;
  /** Adota o token novo emitido pela API (renovacao ou troca de senha). */
  assumir(resposta: RespostaLogin): void;
  sair(): Promise<void>;
  /** Consulta de novo nome, perfis e permissoes. */
  atualizar(): Promise<void>;
  pode(permissao: Permissao): boolean;
}

const SessaoContext = createContext<Contexto | undefined>(undefined);

function lerGuardada(): SessaoAtiva | undefined {
  try {
    const lida = JSON.parse(sessionStorage.getItem(CHAVE) ?? 'null') as SessaoAtiva | null;
    return lida?.token && lida.usuario?.id && lida.expiraEm > Date.now() ? lida : undefined;
  } catch {
    return undefined;
  }
}

function montar(token: string, { expiraEmSegundos, ...dados }: Sessao): SessaoAtiva {
  const { id, login, nome, perfis, permissoes } = dados;
  return { token, expiraEm: Date.now() + expiraEmSegundos * 1000, usuario: { id, login, nome, perfis, permissoes } };
}

export function SessaoProvider({ children }: { children: ReactNode }) {
  const [sessao, setSessao] = useState<SessaoAtiva | undefined>(() => {
    const guardada = lerGuardada();
    definirToken(guardada?.token);
    return guardada;
  });
  const [conferindo, setConferindo] = useState(sessao !== undefined);
  const [falhaAoConferir, setFalhaAoConferir] = useState(false);
  const [motivoSaida, setMotivoSaida] = useState<MotivoSaida>();
  const [agora, setAgora] = useState(Date.now);
  const atual = useRef(sessao);
  const ultimaRevisao = useRef(0);

  const guardar = useCallback((nova: SessaoAtiva | undefined) => {
    atual.current = nova;
    definirToken(nova?.token);
    if (nova) {
      sessionStorage.setItem(CHAVE, JSON.stringify(nova));
    } else {
      sessionStorage.removeItem(CHAVE);
    }
    setAgora(Date.now());
    setSessao(nova);
  }, []);

  const encerrar = useCallback(
    (motivo: MotivoSaida) => {
      setMotivoSaida(motivo);
      guardar(undefined);
    },
    [guardar],
  );

  const assumir = useCallback(
    (resposta: RespostaLogin) => {
      setMotivoSaida(undefined);
      guardar(montar(resposta.token, resposta));
    },
    [guardar],
  );

  const atualizar = useCallback(async () => {
    const token = atual.current?.token;
    if (!token) {
      return;
    }
    ultimaRevisao.current = Date.now();
    const dados = await autenticacao.consultar();
    if (atual.current?.token === token) {
      guardar(montar(token, dados));
    }
  }, [guardar]);

  const conferir = useCallback(async () => {
    setConferindo(true);
    setFalhaAoConferir(false);
    try {
      await atualizar();
    } catch (erro) {
      setFalhaAoConferir(!(erro instanceof ErroApi && erro.status === 401));
    } finally {
      setConferindo(false);
    }
  }, [atualizar]);

  useEffect(() => {
    ouvir({
      aoExpirar: () => encerrar('expirada'),
      aoNegar: () => {
        if (Date.now() - ultimaRevisao.current > INTERVALO_MINIMO_REVISAO) {
          atualizar().catch(() => undefined);
        }
      },
    });
    return () => ouvir(undefined);
  }, [encerrar, atualizar]);

  useEffect(() => {
    if (atual.current) {
      void conferir();
    }
  }, [conferir]);

  // relogio em vez de temporizador unico: continua certo se o computador suspender
  const ativa = sessao !== undefined;
  useEffect(() => {
    if (!ativa) {
      return;
    }
    const conferirPrazo = () => {
      setAgora(Date.now());
      if (atual.current && atual.current.expiraEm <= Date.now()) {
        encerrar('expirada');
      }
    };
    const relogio = setInterval(conferirPrazo, INTERVALO_RELOGIO);
    document.addEventListener('visibilitychange', conferirPrazo);
    return () => {
      clearInterval(relogio);
      document.removeEventListener('visibilitychange', conferirPrazo);
    };
  }, [ativa, encerrar]);

  const valor = useMemo<Contexto>(() => {
    const permissoes = new Set(sessao?.usuario.permissoes);
    return {
      usuario: sessao?.usuario,
      conferindo,
      falhaAoConferir,
      segundosRestantes: sessao ? Math.max(0, Math.round((sessao.expiraEm - agora) / 1000)) : 0,
      motivoSaida,
      entrar: async (login, senha) => assumir(await autenticacao.entrar(login, senha)),
      assumir,
      sair: async () => {
        try {
          await autenticacao.sair();
        } catch {
          // sem rede ou token ja invalido: a sessao local termina do mesmo jeito
        } finally {
          encerrar('saiu');
        }
      },
      atualizar: falhaAoConferir ? conferir : atualizar,
      pode: (permissao) => permissoes.has(permissao),
    };
  }, [sessao, conferindo, falhaAoConferir, agora, motivoSaida, assumir, encerrar, atualizar, conferir]);

  return <SessaoContext.Provider value={valor}>{children}</SessaoContext.Provider>;
}

export function useSessao(): Contexto {
  const contexto = useContext(SessaoContext);
  if (!contexto) {
    throw new Error('useSessao fora de SessaoProvider');
  }
  return contexto;
}

/** Usuario da sessao, para telas que so existem depois do login. */
export function useUsuario(): Identidade {
  const { usuario } = useSessao();
  if (!usuario) {
    throw new Error('Tela restrita sem sessao');
  }
  return usuario;
}
