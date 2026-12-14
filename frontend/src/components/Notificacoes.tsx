import { createContext, useCallback, useContext, useMemo, useRef, useState } from 'react';
import type { ReactNode } from 'react';
import { Icone } from './Icone';

interface Notificacao {
  id: number;
  tipo: 'sucesso' | 'erro';
  texto: string;
}

interface Notificador {
  sucesso(texto: string): void;
  erro(texto: string): void;
}

const DURACAO = { sucesso: 5_000, erro: 9_000 };
const NotificacoesContext = createContext<Notificador | undefined>(undefined);

export function NotificacoesProvider({ children }: { children: ReactNode }) {
  const [lista, setLista] = useState<Notificacao[]>([]);
  const proximo = useRef(1);

  const fechar = useCallback((id: number) => setLista((atual) => atual.filter((n) => n.id !== id)), []);

  const notificador = useMemo<Notificador>(() => {
    const mostrar = (tipo: Notificacao['tipo']) => (texto: string) => {
      const id = proximo.current++;
      setLista((atual) => [...atual.slice(-2), { id, tipo, texto }]);
      setTimeout(() => fechar(id), DURACAO[tipo]);
    };
    return { sucesso: mostrar('sucesso'), erro: mostrar('erro') };
  }, [fechar]);

  return (
    <NotificacoesContext.Provider value={notificador}>
      {children}
      <div className="notificacoes" role="status" aria-live="polite">
        {lista.map(({ id, tipo, texto }) => (
          <div key={id} className={`notificacao notificacao-${tipo}`}>
            <Icone nome={tipo === 'sucesso' ? 'certo' : 'alerta'} tamanho={18} />
            <span>{texto}</span>
            <button type="button" className="botao-icone" aria-label="Dispensar aviso" onClick={() => fechar(id)}>
              <Icone nome="fechar" tamanho={16} />
            </button>
          </div>
        ))}
      </div>
    </NotificacoesContext.Provider>
  );
}

export function useNotificar(): Notificador {
  const contexto = useContext(NotificacoesContext);
  if (!contexto) {
    throw new Error('useNotificar fora de NotificacoesProvider');
  }
  return contexto;
}
