import { useEffect, useId, useRef, useState } from 'react';
import type { ReactNode } from 'react';
import { mensagemDe } from '../api/http';
import { Botao } from './Botao';
import { Alerta } from './Estados';
import { Icone } from './Icone';

interface PropsModal {
  titulo: string;
  aoFechar: () => void;
  children: ReactNode;
  largo?: boolean;
}

/** Dialogo nativo: o navegador prende o foco e trata o Esc. */
export function Modal({ titulo, aoFechar, children, largo }: PropsModal) {
  const dialogo = useRef<HTMLDialogElement>(null);
  const idTitulo = useId();

  useEffect(() => {
    const elemento = dialogo.current;
    const anterior = document.activeElement;
    if (elemento && !elemento.open) {
      elemento.showModal();
    }
    return () => {
      elemento?.close();
      if (anterior instanceof HTMLElement && anterior.isConnected) {
        anterior.focus();
      }
    };
  }, []);

  return (
    <dialog
      ref={dialogo}
      className={`modal ${largo ? 'modal-largo' : ''}`}
      aria-labelledby={idTitulo}
      onCancel={(e) => {
        e.preventDefault();
        aoFechar();
      }}
    >
      <header className="modal-topo">
        <h2 id={idTitulo}>{titulo}</h2>
        <button type="button" className="botao-icone" aria-label="Fechar" onClick={aoFechar}>
          <Icone nome="fechar" />
        </button>
      </header>
      <div className="modal-corpo">{children}</div>
    </dialog>
  );
}

interface PropsConfirmacao {
  titulo: string;
  acao: string;
  perigo?: boolean;
  children: ReactNode;
  /** Executa a acao; em caso de erro, a mensagem aparece aqui e a pessoa decide o que fazer. */
  aoConfirmar: () => Promise<void>;
  aoFechar: () => void;
}

export function Confirmacao({ titulo, acao, perigo, children, aoConfirmar, aoFechar }: PropsConfirmacao) {
  const [ocupado, setOcupado] = useState(false);
  const [erro, setErro] = useState<string>();

  const confirmar = async () => {
    setErro(undefined);
    setOcupado(true);
    try {
      await aoConfirmar();
    } catch (falha) {
      setErro(mensagemDe(falha));
      setOcupado(false);
    }
  };

  return (
    <Modal titulo={titulo} aoFechar={ocupado ? () => undefined : aoFechar}>
      {children}
      {erro && <Alerta>{erro}</Alerta>}
      <div className="modal-acoes">
        <Botao tipo="secundario" onClick={aoFechar} disabled={ocupado}>Voltar</Botao>
        <Botao tipo={perigo ? 'perigo' : 'primario'} onClick={() => void confirmar()} ocupado={ocupado}>{acao}</Botao>
      </div>
    </Modal>
  );
}
