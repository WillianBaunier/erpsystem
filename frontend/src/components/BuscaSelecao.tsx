import { useEffect, useId, useRef, useState } from 'react';
import type { KeyboardEvent } from 'react';
import { mensagemDe } from '../api/http';
import { MolduraCampo } from './Campo';

interface Props<T> {
  rotulo: string;
  placeholder?: string;
  erro?: string;
  dica?: string;
  obrigatorio?: boolean;
  /** Texto do item ja escolhido. */
  escolhido?: string;
  buscar: (texto: string, sinal: AbortSignal) => Promise<T[]>;
  descrever: (item: T) => { chave: number; titulo: string; detalhe?: string };
  /** Recebe `undefined` quando a pessoa altera o texto depois de ter escolhido. */
  aoEscolher: (item: T | undefined) => void;
  /** Para escolher varios itens em sequencia. */
  limparAoEscolher?: boolean;
}

/** Campo de busca com lista de resultados (padrao ARIA "combobox"). */
export function BuscaSelecao<T>({
  rotulo, placeholder, erro, dica, obrigatorio, escolhido, buscar, descrever, aoEscolher, limparAoEscolher,
}: Props<T>) {
  const idLista = useId();
  const [texto, setTexto] = useState(escolhido ?? '');
  const [aberta, setAberta] = useState(false);
  const [itens, setItens] = useState<T[]>();
  const [falha, setFalha] = useState<string>();
  const [marcado, setMarcado] = useState(0);
  const consulta = useRef(buscar);
  consulta.current = buscar;

  useEffect(() => setTexto(escolhido ?? ''), [escolhido]);

  useEffect(() => {
    if (!aberta) {
      return;
    }
    const controle = new AbortController();
    const espera = setTimeout(() => {
      consulta.current(escolhido ? '' : texto.trim(), controle.signal).then(
        (achados) => {
          if (!controle.signal.aborted) {
            setItens(achados);
            setFalha(undefined);
            setMarcado(0);
          }
        },
        (motivo: unknown) => {
          if (!controle.signal.aborted) {
            setItens(undefined);
            setFalha(mensagemDe(motivo));
          }
        },
      );
    }, 250);
    return () => {
      clearTimeout(espera);
      controle.abort();
    };
  }, [aberta, texto, escolhido]);

  const fechar = () => {
    setAberta(false);
    setItens(undefined);
    setFalha(undefined);
  };

  const escolher = (item: T) => {
    aoEscolher(item);
    setTexto(limparAoEscolher ? '' : descrever(item).titulo);
    fechar();
  };

  const teclado = (evento: KeyboardEvent) => {
    if (evento.key === 'ArrowDown' || evento.key === 'ArrowUp') {
      evento.preventDefault();
      if (!aberta) {
        setAberta(true);
      } else if (itens?.length) {
        setMarcado((atual) => (atual + (evento.key === 'ArrowDown' ? 1 : -1) + itens.length) % itens.length);
      }
    } else if (evento.key === 'Enter' && aberta) {
      evento.preventDefault();
      const item = itens?.[marcado];
      if (item) {
        escolher(item);
      }
    } else if (evento.key === 'Escape' && aberta) {
      evento.preventDefault();
      fechar();
    }
  };

  const idOpcao = (indice: number) => `${idLista}-${indice}`;

  return (
    <MolduraCampo rotulo={rotulo} erro={erro} dica={dica} obrigatorio={obrigatorio} classe="busca-selecao">
      {(ligacao) => (
        <>
          <input
            {...ligacao}
            type="text"
            role="combobox"
            aria-expanded={aberta}
            aria-controls={idLista}
            aria-autocomplete="list"
            aria-activedescendant={aberta && itens?.length ? idOpcao(marcado) : undefined}
            autoComplete="off"
            maxLength={100}
            placeholder={placeholder}
            value={texto}
            onClick={() => setAberta(true)}
            onKeyDown={teclado}
            onBlur={fechar}
            onChange={(e) => {
              setTexto(e.target.value);
              setAberta(true);
              if (escolhido) {
                aoEscolher(undefined);
              }
            }}
          />
          {aberta && (
            <ul id={idLista} className="busca-lista" role="listbox" aria-label={rotulo}>
              {itens?.map((item, indice) => {
                const { chave, titulo, detalhe } = descrever(item);
                return (
                  <li
                    key={chave}
                    id={idOpcao(indice)}
                    role="option"
                    aria-selected={indice === marcado}
                    onPointerMove={() => setMarcado(indice)}
                    // mousedown e anterior ao blur do campo, que fecharia a lista
                    onMouseDown={(e) => {
                      e.preventDefault();
                      escolher(item);
                    }}
                  >
                    <span>{titulo}</span>
                    {detalhe && <small>{detalhe}</small>}
                  </li>
                );
              })}
              {!itens?.length && (
                <li className="busca-aviso" role="presentation">
                  {falha ?? (itens ? 'Nenhum resultado' : 'Buscando...')}
                </li>
              )}
            </ul>
          )}
        </>
      )}
    </MolduraCampo>
  );
}
