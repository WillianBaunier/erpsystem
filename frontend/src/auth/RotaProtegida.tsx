import type { ReactNode } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import type { Permissao } from '../api/tipos';
import { Botao } from '../components/Botao';
import { Carregando, Mensagem, SemAcesso } from '../components/Estados';
import { useSessao } from './SessaoContext';

export interface EstadoLogin {
  de?: string;
}

/** Exige sessao. Guarda o endereco pedido para voltar a ele depois do login. */
export function ExigeSessao({ children }: { children: ReactNode }) {
  const { usuario, conferindo, falhaAoConferir, motivoSaida, atualizar, sair } = useSessao();
  const { pathname, search } = useLocation();
  if (!usuario) {
    const estado: EstadoLogin = motivoSaida === 'saiu' ? {} : { de: pathname + search };
    return <Navigate to="/login" replace state={estado} />;
  }
  if (conferindo) {
    return <Carregando telaCheia texto="Abrindo sua sessão..." />;
  }
  if (falhaAoConferir) {
    return (
      <Mensagem
        telaCheia
        icone="alerta"
        titulo="Não foi possível abrir sua sessão"
        acoes={
          <>
            <Botao onClick={() => void atualizar()}>Tentar novamente</Botao>
            <Botao tipo="secundario" onClick={() => void sair()}>Sair</Botao>
          </>
        }
      >
        O servidor não respondeu. Verifique sua conexão.
      </Mensagem>
    );
  }
  return <>{children}</>;
}

/** Exige ao menos uma das permissoes. A API confere de novo em cada chamada. */
export function ExigePermissao({ alguma, children }: { alguma: Permissao[]; children: ReactNode }) {
  const { pode } = useSessao();
  return alguma.some(pode) ? <>{children}</> : <SemAcesso />;
}
