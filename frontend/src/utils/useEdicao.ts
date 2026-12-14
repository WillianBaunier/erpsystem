import { useState } from 'react';
import { ErroApi } from '../api/http';

interface Versionado {
  versao: number;
}

/**
 * Edicao com conferencia de versao. Guarda o registro que preencheu o formulario: outros cartoes da
 * tela podem trazer dados mais novos, e usar a versao deles esconderia a alteracao de outra pessoa.
 */
export function useEdicao<T extends Versionado>(registro: T | undefined, consultar: () => Promise<T>) {
  const [base, setBase] = useState(registro);
  /** Registro atual no servidor, quando a API recusou a edicao por ele ter mudado. */
  const [conflito, setConflito] = useState<T>();

  const salvar = async (versao: number | undefined, enviar: () => Promise<T>): Promise<T> => {
    setConflito(undefined);
    try {
      const salvo = await enviar();
      setBase(salvo);
      return salvo;
    } catch (erro) {
      // 409 tambem indica codigo ou documento repetido: so ha conflito se a versao mudou
      if (erro instanceof ErroApi && erro.status === 409) {
        const atual = await consultar().catch(() => undefined);
        if (atual && atual.versao !== versao) {
          setConflito(atual);
        }
      }
      throw erro;
    }
  };

  return { base, conflito, salvar };
}
