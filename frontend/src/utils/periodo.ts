export interface Periodo {
  dataInicio: string;
  dataFim: string;
}

export const DIAS_MAXIMO = 366;

/** Data civil local no formato da API, sem conversao para UTC. */
export function paraIso(data: Date): string {
  const doisDigitos = (n: number) => String(n).padStart(2, '0');
  return `${data.getFullYear()}-${doisDigitos(data.getMonth() + 1)}-${doisDigitos(data.getDate())}`;
}

export function deIso(texto: string): Date {
  const [ano = 1970, mes = 1, dia = 1] = texto.split('-').map(Number);
  return new Date(ano, mes - 1, dia);
}

function somarDias(data: Date, dias: number): Date {
  return new Date(data.getFullYear(), data.getMonth(), data.getDate() + dias);
}

export type Atalho = 'hoje' | '7' | '30' | '90' | 'mes';

export const ATALHOS: { valor: Atalho; rotulo: string }[] = [
  { valor: 'hoje', rotulo: 'Hoje' },
  { valor: '7', rotulo: 'Últimos 7 dias' },
  { valor: '30', rotulo: 'Últimos 30 dias' },
  { valor: '90', rotulo: 'Últimos 90 dias' },
  { valor: 'mes', rotulo: 'Este mês' },
];

export function periodoDoAtalho(atalho: Atalho, hoje = new Date()): Periodo {
  const dataFim = paraIso(hoje);
  if (atalho === 'mes') {
    return { dataInicio: `${dataFim.slice(0, 8)}01`, dataFim };
  }
  const dias = atalho === 'hoje' ? 1 : Number(atalho);
  return { dataInicio: paraIso(somarDias(hoje, 1 - dias)), dataFim };
}

/** Mensagem do problema, ou undefined se o periodo puder ser consultado. */
export function validarPeriodo({ dataInicio, dataFim }: Periodo): string | undefined {
  if (!dataInicio || !dataFim) {
    return 'Informe a data inicial e a final';
  }
  if (dataFim < dataInicio) {
    return 'A data final não pode ser anterior à inicial';
  }
  const dias = Math.round((deIso(dataFim).getTime() - deIso(dataInicio).getTime()) / 86_400_000) + 1;
  return dias > DIAS_MAXIMO ? `O período deve ter no máximo ${DIAS_MAXIMO} dias` : undefined;
}

export type Granularidade = 'dia' | 'semana' | 'mês';

export interface GrupoDeDias<T> {
  inicio: string;
  fim: string;
  dias: T[];
}

/** Agrupa a serie diaria para que periodos longos continuem legiveis no grafico. */
export function agruparDias<T extends { chave: string }>(
  serie: T[],
): { granularidade: Granularidade; grupos: GrupoDeDias<T>[] } {
  const granularidade: Granularidade = serie.length <= 45 ? 'dia' : serie.length <= 180 ? 'semana' : 'mês';
  const grupos = new Map<string, GrupoDeDias<T>>();
  for (const dia of serie) {
    const chave = chaveDoGrupo(dia.chave, granularidade);
    const grupo = grupos.get(chave);
    if (grupo) {
      grupo.dias.push(dia);
      grupo.fim = dia.chave;
    } else {
      grupos.set(chave, { inicio: dia.chave, fim: dia.chave, dias: [dia] });
    }
  }
  return { granularidade, grupos: [...grupos.values()] };
}

function chaveDoGrupo(dia: string, granularidade: Granularidade): string {
  if (granularidade === 'dia') {
    return dia;
  }
  if (granularidade === 'mês') {
    return dia.slice(0, 7);
  }
  const data = deIso(dia);
  return paraIso(somarDias(data, -((data.getDay() + 6) % 7)));
}
