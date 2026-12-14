import type { ModuloCatalogo } from '../api/tipos';
import { OPERACOES } from '../api/tipos';
import { ROTULO_OPERACAO, rotular } from '../utils/rotulos';

interface Props {
  catalogo: ModuloCatalogo[];
  marcadas: string[];
  aoMudar?: (marcadas: string[]) => void;
  /** Permissoes que quem edita possui: so elas podem ser concedidas. */
  concediveis: string[];
  /** Ja garantidas pelos perfis do usuario (na edicao de permissoes diretas). */
  herdadas?: string[];
}

/**
 * Marca ou desmarca uma permissao. Quem pode alterar precisa enxergar: marcar outra operacao inclui
 * VISUALIZAR, e desmarcar VISUALIZAR retira as demais do modulo.
 */
export function alternar(marcadas: string[], modulo: ModuloCatalogo, operacao: string, herdadas: string[] = []): string[] {
  const codigo = (nome: string) => `${modulo.modulo}:${nome}`;
  const proximas = new Set(marcadas);
  if (proximas.has(codigo(operacao))) {
    proximas.delete(codigo(operacao));
    if (operacao === 'VISUALIZAR' && !herdadas.includes(codigo('VISUALIZAR'))) {
      modulo.operacoes.forEach((nome) => proximas.delete(codigo(nome)));
    }
  } else {
    proximas.add(codigo(operacao));
    if (!herdadas.includes(codigo('VISUALIZAR'))) {
      proximas.add(codigo('VISUALIZAR'));
    }
  }
  return [...proximas];
}

/** Grade de modulos por operacoes; celulas sem operacao correspondente ficam vazias. */
export function MatrizPermissoes({ catalogo, marcadas, aoMudar, concediveis, herdadas = [] }: Props) {
  return (
    <div className="rolagem">
      <table className="matriz">
        <caption className="so-leitor">Permissões por módulo e operação</caption>
        <thead>
          <tr>
            <th scope="col">Módulo</th>
            {OPERACOES.map((operacao) => <th key={operacao} scope="col">{ROTULO_OPERACAO[operacao]}</th>)}
          </tr>
        </thead>
        <tbody>
          {catalogo.map((modulo) => (
            <tr key={modulo.modulo}>
              <th scope="row">{modulo.rotulo}</th>
              {OPERACOES.map((operacao) => {
                const codigo = `${modulo.modulo}:${operacao}`;
                if (!modulo.operacoes.includes(operacao)) {
                  return <td key={operacao}><span className="nao-se-aplica" title="Não se aplica">–</span></td>;
                }
                const herdada = herdadas.includes(codigo);
                const permitida = concediveis.includes(codigo);
                return (
                  <td key={operacao}>
                    <label title={aoMudar && !permitida ? 'Você não possui esta permissão' : undefined}>
                      <input
                        type="checkbox"
                        checked={marcadas.includes(codigo)}
                        disabled={!aoMudar || !permitida}
                        onChange={() =>
                          aoMudar?.(
                            alternar(marcadas, modulo, operacao, herdadas).filter(
                              (nova) => marcadas.includes(nova) || concediveis.includes(nova),
                            ),
                          )
                        }
                        aria-label={`${rotular(ROTULO_OPERACAO, operacao)} em ${modulo.rotulo}${herdada ? ' (já garantida pelo perfil)' : ''}`}
                      />
                      {herdada && <small>via perfil</small>}
                    </label>
                  </td>
                );
              })}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
