import { useCallback } from 'react';
import { useSearchParams } from 'react-router-dom';

/**
 * Filtros e pagina ficam no endereco: atualizar, voltar e compartilhar o link preservam a consulta.
 * Mudar um filtro volta para a primeira pagina.
 */
export function useFiltros<N extends string>(nomes: readonly N[]) {
  const [parametros, setParametros] = useSearchParams();
  const filtros = Object.fromEntries(nomes.map((nome) => [nome, parametros.get(nome) ?? ''])) as Record<N, string>;
  const paginaLida = Number(parametros.get('pagina') ?? 1);
  const pagina = Number.isInteger(paginaLida) && paginaLida > 0 ? paginaLida - 1 : 0;

  const mudar = useCallback(
    (novos: Record<string, string | undefined>, substituir: boolean) =>
      setParametros(
        (atuais) => {
          const proximos = new URLSearchParams(atuais);
          for (const [nome, valor] of Object.entries(novos)) {
            if (valor) {
              proximos.set(nome, valor);
            } else {
              proximos.delete(nome);
            }
          }
          return proximos;
        },
        { replace: substituir },
      ),
    [setParametros],
  );

  const filtrar = useCallback(
    (novos: Partial<Record<N, string>>) => mudar({ ...novos, pagina: undefined }, true),
    [mudar],
  );
  const paginar = useCallback(
    (nova: number) => {
      mudar({ pagina: nova > 0 ? String(nova + 1) : undefined }, false);
      window.scrollTo({ top: 0 });
    },
    [mudar],
  );

  return { filtros, pagina, filtrar, paginar, filtrado: nomes.some((nome) => filtros[nome] !== '') };
}
