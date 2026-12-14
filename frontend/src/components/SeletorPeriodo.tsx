import { useEffect, useState } from 'react';
import { ATALHOS, periodoDoAtalho, validarPeriodo } from '../utils/periodo';
import type { Atalho, Periodo } from '../utils/periodo';
import { Campo, Selecao } from './Campo';

const PERSONALIZADO = 'personalizado';

/** Periodos prontos ou datas livres. So informa `aoMudar` quando o periodo e valido. */
export function SeletorPeriodo({ periodo, aoMudar }: { periodo: Periodo; aoMudar: (periodo: Periodo) => void }) {
  const { dataInicio, dataFim } = periodo;
  const correspondente = ATALHOS.find(({ valor }) => {
    const atalho = periodoDoAtalho(valor);
    return atalho.dataInicio === dataInicio && atalho.dataFim === dataFim;
  })?.valor;
  const [livre, setLivre] = useState(correspondente === undefined);
  const [escolhido, setEscolhido] = useState<Atalho>();
  const [rascunho, setRascunho] = useState(periodo);
  const erro = validarPeriodo(rascunho);

  useEffect(() => setRascunho({ dataInicio, dataFim }), [dataInicio, dataFim]);

  const editar = (parte: Partial<Periodo>) => {
    const novo = { ...rascunho, ...parte };
    setRascunho(novo);
    if (!validarPeriodo(novo)) {
      aoMudar(novo);
    }
  };

  // "Hoje" e "Este mes" podem ser o mesmo intervalo: vale o que a pessoa escolheu
  const atalhoEscolhido = escolhido && periodoDoAtalho(escolhido);
  const atual =
    atalhoEscolhido?.dataInicio === dataInicio && atalhoEscolhido.dataFim === dataFim ? escolhido : correspondente;

  return (
    <>
      <Selecao
        rotulo="Período"
        value={livre || !atual ? PERSONALIZADO : atual}
        opcoes={[...ATALHOS, { valor: PERSONALIZADO, rotulo: 'Escolher datas' }]}
        onChange={({ target: { value } }) => {
          setLivre(value === PERSONALIZADO);
          if (value !== PERSONALIZADO) {
            setEscolhido(value as Atalho);
            aoMudar(periodoDoAtalho(value as Atalho));
          }
        }}
      />
      {(livre || !atual) && (
        <>
          <Campo rotulo="De" type="date" value={rascunho.dataInicio} onChange={(e) => editar({ dataInicio: e.target.value })} erro={erro} />
          <Campo rotulo="Até" type="date" value={rascunho.dataFim} onChange={(e) => editar({ dataFim: e.target.value })} />
        </>
      )}
    </>
  );
}
