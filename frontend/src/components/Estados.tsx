import type { ReactNode } from 'react';
import { ErroApi, mensagemDe } from '../api/http';
import { Botao } from './Botao';
import { Icone } from './Icone';
import type { NomeIcone } from './Icone';

export function Carregando({ texto = 'Carregando...', telaCheia }: { texto?: string; telaCheia?: boolean }) {
  return (
    <div className={`estado ${telaCheia ? 'estado-tela-cheia' : ''}`} role="status">
      <span className="giro giro-grande" aria-hidden="true" />
      <p>{texto}</p>
    </div>
  );
}

interface PropsMensagem {
  icone?: NomeIcone;
  titulo: string;
  /** A mensagem e a propria pagina: o titulo vira h1. */
  principal?: boolean;
  children?: ReactNode;
  acoes?: ReactNode;
  telaCheia?: boolean;
}

export function Mensagem({ icone = 'vazio', titulo, principal, children, acoes, telaCheia }: PropsMensagem) {
  const Titulo = principal || telaCheia ? 'h1' : 'p';
  return (
    <div className={`estado ${telaCheia ? 'estado-tela-cheia' : ''}`}>
      <span className="estado-icone"><Icone nome={icone} tamanho={28} /></span>
      <Titulo className="estado-titulo">{titulo}</Titulo>
      {children && <p>{children}</p>}
      {acoes && <div className="estado-acoes">{acoes}</div>}
    </div>
  );
}

export function SemAcesso() {
  return (
    <Mensagem icone="cadeado" titulo="Acesso não autorizado" principal acoes={<Botao para="/">Ir para o início</Botao>}>
      Seu usuário não tem permissão para abrir esta página. Se precisar dela, fale com um administrador.
    </Mensagem>
  );
}

export function FalhaAoCarregar({ erro, aoTentar }: { erro: unknown; aoTentar: () => void }) {
  if (erro instanceof ErroApi && erro.status === 403) {
    return <SemAcesso />;
  }
  if (erro instanceof ErroApi && erro.status === 404) {
    return <Mensagem icone="busca" titulo="Registro não encontrado">{erro.message}</Mensagem>;
  }
  return (
    <div role="alert">
      <Mensagem
        icone="alerta"
        titulo="Não foi possível carregar"
        acoes={<Botao tipo="secundario" onClick={aoTentar}>Tentar novamente</Botao>}
      >
        {mensagemDe(erro)}
      </Mensagem>
    </div>
  );
}

/** O registro mudou no servidor durante a edicao: o que foi digitado so e descartado se a pessoa pedir. */
export function AlertaConflito({ aoCarregar }: { aoCarregar: () => void }) {
  return (
    <Alerta>
      <p>Outra pessoa alterou este registro enquanto você editava. Nada foi salvo, e o que você digitou continua na tela.</p>
      <p>Para continuar, anote o que precisar e carregue os dados atuais: o que você digitou será descartado.</p>
      <Botao tipo="secundario" pequeno onClick={aoCarregar}>Carregar os dados atuais</Botao>
    </Alerta>
  );
}

export function Alerta({ tipo = 'erro', children }: { tipo?: 'erro' | 'info'; children: ReactNode }) {
  return (
    <div className={`alerta alerta-${tipo}`} role={tipo === 'erro' ? 'alert' : undefined} tabIndex={-1}>
      {tipo === 'erro' && <Icone nome="alerta" tamanho={18} />}
      <div>{children}</div>
    </div>
  );
}
