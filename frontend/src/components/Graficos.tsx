import { useEffect, useRef, useState } from 'react';
import type { KeyboardEvent } from 'react';
import { marcasDoEixo } from '../utils/escala';
import { formatarEixo, formatarInteiro } from '../utils/formato';
import { Mensagem } from './Estados';
import { Tabela } from './Tabela';

export interface Serie {
  rotulo: string;
  /** Classe com a cor da serie (ver graficos.css). */
  cor: string;
}

export interface Ponto {
  chave: string;
  /** Texto curto, para o eixo. */
  rotulo: string;
  /** Texto completo, para a dica e para a tabela. */
  titulo: string;
  /** Um valor por serie, na mesma ordem. */
  valores: number[];
}

interface Props {
  descricao: string;
  /** Nome da dimensao, usado como cabecalho da tabela. */
  dimensao: string;
  series: Serie[];
  pontos: Ponto[];
  vazio: string;
}

const soma = (valores: number[]) => valores.reduce((total, valor) => total + valor, 0);

/** Colunas empilhadas ao longo do tempo. */
export function GraficoColunas(props: Props) {
  const { series, pontos } = props;
  const [largura, quadro] = useLargura();
  const { ativo, setAtivo, teclado } = useIndiceAtivo(pontos.length);

  if (pontos.every(({ valores }) => soma(valores) === 0)) {
    return <Mensagem titulo={props.vazio} />;
  }

  const altura = 230;
  const margem = { topo: 10, direita: 8, base: 26, esquerda: 44 };
  const marcas = marcasDoEixo(Math.max(...pontos.map(({ valores }) => soma(valores))));
  const teto = marcas[marcas.length - 1]!;
  const alturaUtil = altura - margem.topo - margem.base;
  const faixa = Math.max(1, largura - margem.esquerda - margem.direita) / pontos.length;
  const coluna = Math.max(2, Math.min(24, faixa * 0.68));
  const y = (valor: number) => margem.topo + alturaUtil * (1 - valor / teto);
  const meio = (indice: number) => margem.esquerda + faixa * (indice + 0.5);
  const salto = Math.max(1, Math.ceil(54 / faixa));

  return (
    <figure className="grafico">
      <Legenda series={series} />
      <div
        ref={quadro}
        className="grafico-area"
        tabIndex={0}
        role="group"
        aria-label={`${props.descricao}. Use as setas para percorrer os valores.`}
        onKeyDown={teclado}
        onBlur={() => setAtivo(undefined)}
        onPointerLeave={() => setAtivo(undefined)}
        onPointerMove={(e) => {
          const x = e.clientX - e.currentTarget.getBoundingClientRect().left - margem.esquerda;
          const indice = Math.floor(x / faixa);
          setAtivo(indice >= 0 && indice < pontos.length ? indice : undefined);
        }}
      >
        <svg width={largura} height={altura} aria-hidden="true">
          {marcas.map((marca) => (
            <g key={marca}>
              <line className={marca === 0 ? 'eixo' : 'grade'} x1={margem.esquerda} x2={largura - margem.direita} y1={y(marca)} y2={y(marca)} />
              <text className="marca" x={margem.esquerda - 8} y={y(marca) + 4} textAnchor="end">{formatarEixo(marca)}</text>
            </g>
          ))}
          {pontos.map(({ chave, rotulo, valores }, indice) => {
            let base = 0;
            const ultima = valores.reduce((maior, valor, i) => (valor > 0 ? i : maior), -1);
            return (
              <g key={chave} className={ativo !== undefined && ativo !== indice ? 'apagado' : undefined}>
                {valores.map((valor, i) => {
                  const inicio = base;
                  base += valor;
                  // o vao de 2px entre os segmentos sai do segmento de cima
                  const vao = inicio > 0 ? 2 : 0;
                  const alturaSegmento = y(inicio) - y(base) - vao;
                  return valor > 0 && (
                    <path
                      key={series[i]!.rotulo}
                      className={series[i]!.cor}
                      d={segmento(meio(indice) - coluna / 2, y(inicio) - vao, coluna, Math.max(1, alturaSegmento), i === ultima ? 4 : 0)}
                    />
                  );
                })}
                {indice % salto === 0 && (
                  <text className="marca" x={meio(indice)} y={altura - 8} textAnchor="middle">{rotulo}</text>
                )}
              </g>
            );
          })}
        </svg>
        {ativo !== undefined && pontos[ativo] && (
          <Dica series={series} ponto={pontos[ativo]!} posicao={meio(ativo)} largura={largura} />
        )}
      </div>
      <DadosEmTabela {...props} />
    </figure>
  );
}

/** Barras horizontais, na ordem recebida, para comparar categorias. */
export function GraficoBarras(props: Props) {
  const { series, pontos } = props;
  const { ativo, setAtivo, teclado } = useIndiceAtivo(pontos.length);
  if (pontos.length === 0) {
    return <Mensagem titulo={props.vazio} />;
  }
  const maximo = Math.max(1, ...pontos.map(({ valores }) => soma(valores)));

  return (
    <figure className="grafico">
      <Legenda series={series} />
      <div
        className="barras"
        tabIndex={0}
        role="group"
        aria-label={`${props.descricao}. Use as setas para percorrer os valores.`}
        onKeyDown={teclado}
        onBlur={() => setAtivo(undefined)}
        onPointerLeave={() => setAtivo(undefined)}
      >
        {pontos.map((ponto, indice) => {
          const total = soma(ponto.valores);
          return (
            <div key={ponto.chave} className={`barra ${ativo === indice ? 'barra-ativa' : ''}`} onPointerEnter={() => setAtivo(indice)}>
              <span className="barra-rotulo">{ponto.rotulo}</span>
              <span className="barra-trilho">
                <span className="barra-corpo" style={{ width: `${(total / maximo) * 100}%` }}>
                  {ponto.valores.map((valor, i) =>
                    valor > 0 && <span key={series[i]!.rotulo} className={`fundo-${series[i]!.cor}`} style={{ flexGrow: valor }} />,
                  )}
                </span>
                <span className="barra-valor">{formatarInteiro(total)}</span>
              </span>
              {ativo === indice && <Dica series={series} ponto={ponto} />}
            </div>
          );
        })}
      </div>
      <DadosEmTabela {...props} />
    </figure>
  );
}

function Legenda({ series }: { series: Serie[] }) {
  return series.length < 2 ? null : (
    <figcaption className="legenda">
      {series.map(({ rotulo, cor }) => (
        <span key={rotulo}><i className={`fundo-${cor}`} aria-hidden="true" />{rotulo}</span>
      ))}
    </figcaption>
  );
}

function Dica({ series, ponto, posicao, largura }: { series: Serie[]; ponto: Ponto; posicao?: number; largura?: number }) {
  const aEsquerda = posicao !== undefined && largura !== undefined && posicao > largura / 2;
  const lugar = posicao === undefined ? undefined : aEsquerda ? { right: largura! - posicao + 14 } : { left: posicao + 14 };
  return (
    <div className="dica" role="status" style={lugar}>
      <p>{ponto.titulo}</p>
      {series.map(({ rotulo, cor }, i) => (
        <div key={rotulo}>
          <i className={`fundo-${cor}`} aria-hidden="true" />
          <strong>{formatarInteiro(ponto.valores[i])}</strong>
          <span>{rotulo}</span>
        </div>
      ))}
      {series.length > 1 && <div className="dica-total"><strong>{formatarInteiro(soma(ponto.valores))}</strong><span>Total</span></div>}
    </div>
  );
}

function DadosEmTabela({ descricao, dimensao, series, pontos }: Props) {
  return (
    <details className="grafico-tabela">
      <summary>Ver dados em tabela</summary>
      <div className="rolagem">
        <Tabela
          legenda={descricao}
          linhas={pontos}
          chave={({ chave }) => chave}
          colunas={[
            { titulo: dimensao, celula: ({ titulo }) => titulo },
            ...series.map(({ rotulo }, i) => ({
              titulo: rotulo,
              numerica: true,
              celula: ({ valores }: Ponto) => formatarInteiro(valores[i]),
            })),
          ]}
        />
      </div>
    </details>
  );
}

/** Retangulo que cresce para cima a partir da base, com os cantos do topo arredondados. */
function segmento(x: number, base: number, largura: number, altura: number, raio: number): string {
  const r = Math.min(raio, largura / 2, altura);
  const topo = base - altura;
  return `M${x} ${base}V${topo + r}Q${x} ${topo} ${x + r} ${topo}H${x + largura - r}Q${x + largura} ${topo} ${x + largura} ${topo + r}V${base}Z`;
}

function useIndiceAtivo(quantidade: number) {
  const [ativo, setAtivo] = useState<number>();
  const teclado = (evento: KeyboardEvent) => {
    const passo = { ArrowRight: 1, ArrowDown: 1, ArrowLeft: -1, ArrowUp: -1 }[evento.key];
    if (passo) {
      evento.preventDefault();
      setAtivo((atual) => (atual === undefined ? (passo > 0 ? 0 : quantidade - 1) : (atual + passo + quantidade) % quantidade));
    } else if (evento.key === 'Escape') {
      setAtivo(undefined);
    }
  };
  return { ativo, setAtivo, teclado };
}

/** Largura real do quadro, para o texto do SVG nao ser esticado nem encolhido. */
function useLargura() {
  const [largura, setLargura] = useState(640);
  const observador = useRef<ResizeObserver>();
  const quadro = useRef((elemento: HTMLDivElement | null) => {
    observador.current?.disconnect();
    if (elemento && typeof ResizeObserver !== 'undefined') {
      observador.current = new ResizeObserver(([entrada]) => setLargura(Math.round(entrada!.contentRect.width)));
      observador.current.observe(elemento);
    }
  });
  useEffect(() => () => observador.current?.disconnect(), []);
  return [largura, quadro.current] as const;
}
