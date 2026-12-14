/**
 * Le um valor digitado no padrao brasileiro, com no maximo 2 casas decimais.
 * Com virgula, os pontos so podem ser separadores de milhar ("1.234,56"). Sem virgula, "10.5" e
 * decimal e "1.234" e milhar. Retorna null se o texto estiver vazio ou nao for um valor valido.
 */
export function lerDecimal(texto: string): number | null {
  const limpo = texto.trim().replace(/^R\$\s*/, '');
  if (/^\d+(,\d{1,2})?$/.test(limpo) || /^\d{1,3}(\.\d{3})+(,\d{1,2})?$/.test(limpo)) {
    return Number(limpo.replace(/\./g, '').replace(',', '.'));
  }
  return /^\d+\.\d{1,2}$/.test(limpo) ? Number(limpo) : null;
}

/** Somente inteiros sem sinal. */
export function lerInteiro(texto: string): number | null {
  return /^\d{1,10}$/.test(texto.trim()) ? Number(texto.trim()) : null;
}

/** Valor para edicao em campo de texto: 1234.5 vira "1234,50". */
export function paraCampo(valor?: number | null): string {
  return valor == null ? '' : valor.toFixed(2).replace('.', ',');
}

export function paraCentavos(valor: number): number {
  return Math.round(valor * 100);
}

/** Subtotal em centavos, para a soma nao acumular erro de ponto flutuante. */
export function subtotalEmCentavos(quantidade: number, valorUnitario: number, desconto: number): number {
  return quantidade * paraCentavos(valorUnitario) - paraCentavos(desconto);
}
