import { Link, useSearchParams } from 'react-router-dom';

interface Props {
  rotulo: string;
  atual: string;
  abas: { valor: string; rotulo: string }[];
  /** Parametros do endereco que continuam valendo ao trocar de aba. */
  manter?: string[];
}

/** Abas sao links: cada uma tem endereco proprio e funciona com o botao voltar. */
export function Abas({ rotulo, atual, abas, manter = [] }: Props) {
  const [parametros] = useSearchParams();
  const endereco = (aba: string) => {
    const novos = new URLSearchParams({ aba });
    manter.forEach((nome) => parametros.has(nome) && novos.set(nome, parametros.get(nome)!));
    return `?${novos}`;
  };
  return (
    <nav className="abas" aria-label={rotulo}>
      {abas.map(({ valor, rotulo: texto }) => (
        <Link key={valor} to={endereco(valor)} aria-current={valor === atual ? 'page' : undefined}>{texto}</Link>
      ))}
    </nav>
  );
}
