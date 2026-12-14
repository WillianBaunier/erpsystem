import type { ButtonHTMLAttributes, ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { Icone } from './Icone';
import type { NomeIcone } from './Icone';

interface Props extends Omit<ButtonHTMLAttributes<HTMLButtonElement>, 'type'> {
  tipo?: 'primario' | 'secundario' | 'perigo' | 'discreto';
  icone?: NomeIcone;
  pequeno?: boolean;
  /** Bloqueia novos cliques e informa que a acao esta em andamento. */
  ocupado?: boolean;
  submete?: boolean;
  /** Quando informado, navega em vez de executar uma acao. */
  para?: string;
  children: ReactNode;
}

export function Botao({
  tipo = 'primario', icone, pequeno, ocupado, submete, para, children, className = '', disabled, ...resto
}: Props) {
  const classe = `botao botao-${tipo} ${pequeno ? 'botao-pequeno' : ''} ${className}`;
  const conteudo = (
    <>
      {ocupado ? <span className="giro" aria-hidden="true" /> : icone && <Icone nome={icone} tamanho={pequeno ? 16 : 18} />}
      <span>{children}</span>
    </>
  );
  if (para) {
    return <Link to={para} className={classe}>{conteudo}</Link>;
  }
  return (
    <button {...resto} type={submete ? 'submit' : 'button'} className={classe} disabled={disabled || ocupado} aria-busy={ocupado}>
      {conteudo}
    </button>
  );
}
