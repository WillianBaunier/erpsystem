import { useEffect, useId, useRef, useState } from 'react';
import type { InputHTMLAttributes, ReactNode, SelectHTMLAttributes } from 'react';
import { lerDecimal, paraCampo } from '../utils/numero';
import { Icone } from './Icone';

interface Moldura {
  rotulo: string;
  erro?: string;
  dica?: ReactNode;
  classe?: string;
}

interface Ligacao {
  id: string;
  'aria-invalid'?: true;
  'aria-describedby'?: string;
}

/** Rotulo, dica e erro ligados ao controle para leitores de tela. */
export function MolduraCampo({
  rotulo, erro, dica, classe = '', obrigatorio, children,
}: Moldura & { obrigatorio?: boolean; children: (ligacao: Ligacao) => ReactNode }) {
  const id = useId();
  const descricao = [erro && `${id}-erro`, dica && `${id}-dica`].filter(Boolean).join(' ');
  return (
    <div className={`campo ${erro ? 'campo-invalido' : ''} ${classe}`}>
      <label htmlFor={id}>
        {rotulo}
        {obrigatorio && <span className="obrigatorio" aria-hidden="true"> *</span>}
      </label>
      {children({ id, 'aria-invalid': erro ? true : undefined, 'aria-describedby': descricao || undefined })}
      {dica && <p className="campo-dica" id={`${id}-dica`}>{dica}</p>}
      {erro && <p className="campo-erro" id={`${id}-erro`}>{erro}</p>}
    </div>
  );
}

export function Campo({ rotulo, erro, dica, classe, ...entrada }: Moldura & InputHTMLAttributes<HTMLInputElement>) {
  return (
    <MolduraCampo rotulo={rotulo} erro={erro} dica={dica} classe={classe} obrigatorio={entrada.required}>
      {(ligacao) => <input type="text" {...entrada} {...ligacao} />}
    </MolduraCampo>
  );
}

interface PropsSelecao extends Moldura, SelectHTMLAttributes<HTMLSelectElement> {
  opcoes: { valor: string; rotulo: string }[];
}

export function Selecao({ rotulo, erro, dica, classe, opcoes, ...selecao }: PropsSelecao) {
  return (
    <MolduraCampo rotulo={rotulo} erro={erro} dica={dica} classe={classe} obrigatorio={selecao.required}>
      {(ligacao) => (
        <select {...selecao} {...ligacao}>
          {opcoes.map(({ valor, rotulo: texto }) => <option key={valor} value={valor}>{texto}</option>)}
        </select>
      )}
    </MolduraCampo>
  );
}

/** Valor com virgula decimal; ao sair do campo, o texto e reescrito como foi entendido. */
export function CampoValor({
  aoMudar, ...resto
}: Omit<Moldura & InputHTMLAttributes<HTMLInputElement>, 'onChange'> & { aoMudar: (texto: string) => void }) {
  return (
    <Campo
      {...resto}
      inputMode="decimal"
      autoComplete="off"
      maxLength={16}
      onChange={(e) => aoMudar(e.target.value)}
      onBlur={(e) => {
        const lido = lerDecimal(e.target.value);
        if (lido !== null) {
          aoMudar(paraCampo(lido));
        }
      }}
    />
  );
}

/** Busca que so consulta a API quando a digitacao para. */
export function CampoBusca({
  rotulo, valor, aoBuscar, placeholder, classe,
}: { rotulo: string; valor: string; aoBuscar: (texto: string) => void; placeholder?: string; classe?: string }) {
  const [texto, setTexto] = useState(valor);
  const informado = useRef(valor);
  const aoBuscarAtual = useRef(aoBuscar);
  aoBuscarAtual.current = aoBuscar;

  useEffect(() => {
    if (valor !== informado.current) {
      informado.current = valor;
      setTexto(valor);
    }
  }, [valor]);

  useEffect(() => {
    const limpo = texto.trim();
    if (limpo === informado.current) {
      return;
    }
    const espera = setTimeout(() => {
      informado.current = limpo;
      aoBuscarAtual.current(limpo);
    }, 400);
    return () => clearTimeout(espera);
  }, [texto]);

  return (
    <MolduraCampo rotulo={rotulo} classe={`campo-busca ${classe ?? ''}`}>
      {(ligacao) => (
        <div className="entrada-com-icone">
          <Icone nome="busca" tamanho={18} />
          <input
            {...ligacao}
            type="search"
            value={texto}
            placeholder={placeholder}
            maxLength={100}
            autoComplete="off"
            onChange={(e) => setTexto(e.target.value)}
          />
        </div>
      )}
    </MolduraCampo>
  );
}
