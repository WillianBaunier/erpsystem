import { useEffect } from 'react';
import type { ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { Icone } from './Icone';

interface Props {
  titulo: string;
  descricao?: ReactNode;
  voltar?: { para: string; rotulo: string };
  acoes?: ReactNode;
  children: ReactNode;
}

/** Cabecalho padrao das telas; tambem define o titulo da aba. */
export function Pagina({ titulo, descricao, voltar, acoes, children }: Props) {
  useEffect(() => {
    document.title = `${titulo} | ERP Simplificado`;
  }, [titulo]);

  return (
    <>
      <header className="pagina-topo">
        <div>
          {voltar && (
            <Link to={voltar.para} className="pagina-voltar">
              <Icone nome="voltar" tamanho={16} />
              {voltar.rotulo}
            </Link>
          )}
          <h1>{titulo}</h1>
          {descricao && <p className="pagina-descricao">{descricao}</p>}
        </div>
        {acoes && <div className="pagina-acoes">{acoes}</div>}
      </header>
      {children}
    </>
  );
}

interface PropsCartao {
  titulo?: string;
  descricao?: ReactNode;
  acoes?: ReactNode;
  children: ReactNode;
  classe?: string;
}

export function Cartao({ titulo, descricao, acoes, children, classe = '' }: PropsCartao) {
  return (
    <section className={`cartao ${classe}`}>
      {(titulo || acoes) && (
        <header className="cartao-topo">
          <div>
            {titulo && <h2>{titulo}</h2>}
            {descricao && <p>{descricao}</p>}
          </div>
          {acoes}
        </header>
      )}
      {children}
    </section>
  );
}

/** Pares de rotulo e valor das telas de consulta. Linhas sem valor sao omitidas. */
export function Detalhes({ itens }: { itens: [string, ReactNode][] }) {
  return (
    <dl className="detalhes">
      {itens
        .filter(([, valor]) => valor !== undefined && valor !== null && valor !== '')
        .map(([rotulo, valor]) => (
          <div key={rotulo}>
            <dt>{rotulo}</dt>
            <dd>{valor}</dd>
          </div>
        ))}
    </dl>
  );
}

export type Tom = 'sucesso' | 'aviso' | 'perigo' | 'neutro' | 'info';

export function Etiqueta({ tom = 'neutro', children }: { tom?: Tom; children: ReactNode }) {
  return <span className={`etiqueta etiqueta-${tom}`}>{children}</span>;
}
