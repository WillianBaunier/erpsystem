/** Marcas do eixo, de zero a um teto "redondo" (passos 1, 2 ou 5 x 10^n), sempre inteiras. */
export function marcasDoEixo(maximo: number, divisoes = 4): number[] {
  const bruto = Math.max(1, maximo) / divisoes;
  const potencia = 10 ** Math.floor(Math.log10(bruto));
  const passo = Math.max(1, [1, 2, 5, 10].map((n) => n * potencia).find((candidato) => candidato >= bruto) ?? 1);
  const quantidade = Math.max(1, Math.ceil(maximo / passo));
  return Array.from({ length: quantidade + 1 }, (_, i) => i * passo);
}
