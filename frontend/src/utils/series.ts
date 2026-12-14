import type { Ponto } from '../components/Graficos';
import { formatarData } from './formato';
import { agruparDias } from './periodo';

const MESES = ['jan', 'fev', 'mar', 'abr', 'mai', 'jun', 'jul', 'ago', 'set', 'out', 'nov', 'dez'];

/** Pontos do grafico a partir da serie diaria, somando por semana ou mes nos periodos longos. */
export function pontosPorDia<T extends { chave: string }>(serie: T[], valores: (dia: T) => number[]): Ponto[] {
  const { granularidade, grupos } = agruparDias(serie);
  return grupos.map(({ inicio, fim, dias }) => ({
    chave: inicio,
    rotulo:
      granularidade === 'mês'
        ? `${MESES[Number(inicio.slice(5, 7)) - 1]}/${inicio.slice(2, 4)}`
        : formatarData(inicio).slice(0, 5),
    titulo: inicio === fim ? formatarData(inicio) : `${formatarData(inicio)} a ${formatarData(fim)}`,
    valores: dias.map(valores).reduce((total, dia) => total.map((valor, i) => valor + (dia[i] ?? 0))),
  }));
}
