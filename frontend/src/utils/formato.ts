/**
 * Formatacao para exibicao. Datas da API sao formatadas pelo texto recebido, sem passar por
 * `Date`: assim o fuso do navegador nunca desloca o dia ou a hora registrados no servidor.
 */
const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
const inteiro = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 0 });
const compacto = new Intl.NumberFormat('pt-BR', { notation: 'compact', maximumFractionDigits: 1 });

export const VAZIO = '—';

export function formatarMoeda(valor?: number | null): string {
  return valor == null ? VAZIO : moeda.format(valor);
}

export function formatarInteiro(valor?: number | null): string {
  return valor == null ? VAZIO : inteiro.format(valor);
}

/** Numero de eixo de grafico: por extenso ate 9.999 e compacto a partir dai. */
export function formatarEixo(valor: number): string {
  return valor < 10000 ? inteiro.format(valor) : compacto.format(valor);
}

/** "2026-12-13" ou "2026-12-13T10:20:30..." para "13/12/2026". */
export function formatarData(texto?: string | null): string {
  const partes = /^(\d{4,})-(\d{2})-(\d{2})/.exec(texto ?? '');
  return partes ? `${partes[3]}/${partes[2]}/${partes[1]}` : VAZIO;
}

/** "2026-12-13T10:20:30.123-03:00" para "13/12/2026 10:20" (ou com os segundos). */
export function formatarDataHora(texto?: string | null, comSegundos = false): string {
  const hora = /T(\d{2}:\d{2})(?::(\d{2}))?/.exec(texto ?? '');
  if (!hora) {
    return formatarData(texto);
  }
  return `${formatarData(texto)} ${hora[1]}${comSegundos ? `:${hora[2] ?? '00'}` : ''}`;
}

export function formatarDocumento(documento?: string | null): string {
  if (!documento) {
    return VAZIO;
  }
  if (/^\d{11}$/.test(documento)) {
    return documento.replace(/(\d{3})(\d{3})(\d{3})(\d{2})/, '$1.$2.$3-$4');
  }
  if (/^\d{14}$/.test(documento)) {
    return documento.replace(/(\d{2})(\d{3})(\d{3})(\d{4})(\d{2})/, '$1.$2.$3/$4-$5');
  }
  return documento;
}

export function plural(quantidade: number, singular: string, varios: string): string {
  return `${formatarInteiro(quantidade)} ${quantidade === 1 ? singular : varios}`;
}

export function iniciais(nome: string): string {
  const palavras = nome.trim().split(/\s+/);
  const primeira = palavras[0]?.[0] ?? '?';
  const ultima = palavras.length > 1 ? (palavras[palavras.length - 1]?.[0] ?? '') : '';
  return (primeira + ultima).toUpperCase();
}
