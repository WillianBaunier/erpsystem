import { periodoDoAtalho, validarPeriodo } from './periodo';
import type { Periodo } from './periodo';
import { useFiltros } from './useFiltros';

/** Periodo guardado no endereco; sem ele, ou se for invalido, os ultimos 30 dias. */
export function usePeriodo() {
  const { filtros, filtrar } = useFiltros(['dataInicio', 'dataFim']);
  const valido = /^\d{4}-\d{2}-\d{2}$/.test(filtros.dataInicio) && /^\d{4}-\d{2}-\d{2}$/.test(filtros.dataFim);
  const periodo = valido && !validarPeriodo(filtros) ? filtros : periodoDoAtalho('30');
  return { periodo, mudarPeriodo: (novo: Periodo) => filtrar({ ...novo }) };
}
