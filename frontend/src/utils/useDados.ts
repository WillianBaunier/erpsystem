import { useCallback, useEffect, useRef, useState } from 'react';

export interface Dados<T> {
  dados?: T;
  erro?: unknown;
  carregando: boolean;
  recarregar: () => void;
  /** Troca os dados pela resposta de uma operacao, sem nova consulta. */
  substituir: (dados: T) => void;
}

/**
 * Consulta a API sempre que `chave` muda, cancelando a consulta anterior. Enquanto recarrega, os
 * dados anteriores continuam disponiveis. Com chave `null`, nao consulta.
 */
export function useDados<T>(chave: string | null, consultar: (sinal: AbortSignal) => Promise<T>): Dados<T> {
  const [estado, setEstado] = useState<{ dados?: T; erro?: unknown; carregando: boolean }>({ carregando: chave !== null });
  const [tentativa, setTentativa] = useState(0);
  const consulta = useRef(consultar);
  consulta.current = consultar;

  useEffect(() => {
    if (chave === null) {
      setEstado({ carregando: false });
      return;
    }
    const controle = new AbortController();
    setEstado(({ dados }) => ({ dados, carregando: true }));
    consulta.current(controle.signal).then(
      (dados) => {
        if (!controle.signal.aborted) {
          setEstado({ dados, carregando: false });
        }
      },
      (erro: unknown) => {
        if (!controle.signal.aborted) {
          setEstado({ erro, carregando: false });
        }
      },
    );
    return () => controle.abort();
  }, [chave, tentativa]);

  const recarregar = useCallback(() => setTentativa((n) => n + 1), []);
  const substituir = useCallback((dados: T) => setEstado({ dados, carregando: false }), []);
  return { ...estado, recarregar, substituir };
}
