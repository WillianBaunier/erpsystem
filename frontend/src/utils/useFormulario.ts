import { useCallback, useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { ErroApi, mensagemDe } from '../api/http';

export type Erros<T> = Partial<Record<keyof T & string, string>>;

interface Opcoes<T> {
  inicial: T;
  validar: (valores: T) => Erros<T>;
  enviar: (valores: T) => Promise<void>;
}

/**
 * Estado de formulario: valida antes de enviar, distribui pelos campos as mensagens da API e
 * leva o foco ao primeiro campo com problema.
 */
export function useFormulario<T extends object>({ inicial, validar, enviar }: Opcoes<T>) {
  const [valores, setValores] = useState(inicial);
  const [erros, setErros] = useState<Erros<T>>({});
  const [erroGeral, setErroGeral] = useState<string>();
  const [enviando, setEnviando] = useState(false);
  const emEnvio = useRef(false);

  const mudar = useCallback(<C extends keyof T & string>(campo: C, valor: T[C]) => {
    setValores((atuais) => ({ ...atuais, [campo]: valor }));
    setErros((atuais) => ({ ...atuais, [campo]: undefined }));
  }, []);

  const submeter = async (evento: FormEvent<HTMLFormElement>) => {
    evento.preventDefault();
    if (emEnvio.current) {
      return;
    }
    const formulario = evento.currentTarget;
    const encontrados = validar(valores);
    setErros(encontrados);
    setErroGeral(undefined);
    if (Object.values(encontrados).some(Boolean)) {
      focarErro(formulario);
      return;
    }
    emEnvio.current = true;
    setEnviando(true);
    try {
      await enviar(valores);
    } catch (erro) {
      const porCampo = erro instanceof ErroApi ? erro.campos : {};
      const foraDoFormulario = Object.entries(porCampo).filter(([campo]) => !(campo in valores));
      setErros(porCampo as Erros<T>);
      setErroGeral(
        foraDoFormulario.length > 0 ? foraDoFormulario.map(([, texto]) => texto).join('. ') : mensagemDe(erro),
      );
      focarErro(formulario);
    } finally {
      emEnvio.current = false;
      setEnviando(false);
    }
  };

  /** Propriedades de um campo de texto ou de selecao. */
  const campo = <C extends keyof T & string>(nome: C) => ({
    name: nome,
    value: valores[nome] as string,
    erro: erros[nome],
    onChange: (evento: { target: { value: string } }) => mudar(nome, evento.target.value as T[C]),
  });

  return { valores, erros, erroGeral, enviando, mudar, submeter, campo };
}

/** Espera a tela mostrar os erros para entao focar. */
function focarErro(formulario: HTMLFormElement): void {
  setTimeout(() => {
    const alvo =
      formulario.querySelector<HTMLElement>('[aria-invalid="true"]') ?? formulario.querySelector<HTMLElement>('.alerta');
    alvo?.focus();
  });
}
