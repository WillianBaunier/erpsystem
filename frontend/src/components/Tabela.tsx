import type { ReactNode } from 'react';
import type { Pagina } from '../api/tipos';
import { formatarInteiro, plural } from '../utils/formato';
import type { Dados } from '../utils/useDados';
import { Botao } from './Botao';
import { Carregando, FalhaAoCarregar, Mensagem } from './Estados';

export interface Coluna<T> {
  titulo: string;
  celula: (linha: T) => ReactNode;
  numerica?: boolean;
  /** Coluna de botoes: no celular ocupa a linha toda, sem rotulo. */
  acoes?: boolean;
}

interface PropsTabela<T> {
  legenda: string;
  colunas: Coluna<T>[];
  linhas: T[];
  chave: (linha: T) => string | number;
}

/**
 * Em telas estreitas cada linha vira um bloco com os rotulos das colunas. Os papeis ARIA sao
 * explicitos porque mudar o `display` retira dos navegadores a semantica de tabela.
 */
export function Tabela<T>({ legenda, colunas, linhas, chave }: PropsTabela<T>) {
  const classe = (coluna: Coluna<T>) =>
    [coluna.numerica && 'numerica', coluna.acoes && 'celula-acoes'].filter(Boolean).join(' ') || undefined;
  return (
    <table className="tabela" role="table">
      <caption className="so-leitor">{legenda}</caption>
      <thead role="rowgroup">
        <tr role="row">
          {colunas.map((coluna) => (
            <th key={coluna.titulo} role="columnheader" scope="col" className={classe(coluna)}>
              {coluna.acoes ? <span className="so-leitor">{coluna.titulo}</span> : coluna.titulo}
            </th>
          ))}
        </tr>
      </thead>
      <tbody role="rowgroup">
        {linhas.map((linha) => (
          <tr key={chave(linha)} role="row">
            {colunas.map((coluna) => (
              <td
                key={coluna.titulo}
                role="cell"
                className={classe(coluna)}
                data-rotulo={coluna.acoes ? undefined : coluna.titulo}
              >
                {coluna.celula(linha)}
              </td>
            ))}
          </tr>
        ))}
      </tbody>
    </table>
  );
}

interface PropsLista<T> extends Omit<PropsTabela<T>, 'linhas'> {
  consulta: Dados<Pagina<T>>;
  aoPaginar: (pagina: number) => void;
  vazio: { titulo: string; texto?: string; acoes?: ReactNode };
}

/** Lista paginada com carregamento, erro e vazio. Ao recarregar, mantem as linhas na tela. */
export function ListaPaginada<T>({ consulta, aoPaginar, vazio, ...tabela }: PropsLista<T>) {
  const { dados, erro, carregando, recarregar } = consulta;
  if (erro) {
    return <FalhaAoCarregar erro={erro} aoTentar={recarregar} />;
  }
  if (!dados) {
    return <Carregando />;
  }
  if (dados.conteudo.length === 0) {
    return dados.totalElementos > 0 ? (
      <Mensagem
        titulo="Esta página não tem registros"
        acoes={<Botao tipo="secundario" onClick={() => aoPaginar(0)}>Ir para a primeira página</Botao>}
      />
    ) : (
      <Mensagem titulo={vazio.titulo} acoes={vazio.acoes}>{vazio.texto}</Mensagem>
    );
  }
  return (
    <div className={carregando ? 'recarregando' : undefined} aria-busy={carregando}>
      <Tabela {...tabela} linhas={dados.conteudo} />
      <Paginacao pagina={dados} aoPaginar={aoPaginar} />
    </div>
  );
}

function Paginacao({ pagina, aoPaginar }: { pagina: Pagina<unknown>; aoPaginar: (pagina: number) => void }) {
  const { pagina: atual, tamanho, totalElementos, totalPaginas, conteudo } = pagina;
  const primeiro = atual * tamanho + 1;
  const ultimo = primeiro + conteudo.length - 1;
  return (
    <nav className="paginacao" aria-label="Paginação">
      <p role="status">
        {totalPaginas > 1
          ? `${formatarInteiro(primeiro)} a ${formatarInteiro(ultimo)} de ${formatarInteiro(totalElementos)}`
          : plural(totalElementos, 'registro', 'registros')}
      </p>
      {totalPaginas > 1 && (
        <div>
          <Botao tipo="secundario" pequeno icone="voltar" disabled={atual === 0} onClick={() => aoPaginar(atual - 1)}>
            Anterior
          </Botao>
          <span className="paginacao-atual">{formatarInteiro(atual + 1)} / {formatarInteiro(totalPaginas)}</span>
          <Botao
            tipo="secundario"
            pequeno
            className="icone-depois"
            icone="avancar"
            disabled={atual + 1 >= totalPaginas}
            onClick={() => aoPaginar(atual + 1)}
          >
            Próxima
          </Botao>
        </div>
      )}
    </nav>
  );
}
