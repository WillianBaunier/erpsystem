import { describe, expect, it } from 'vitest';
import { acentuar } from './acentuar';
import { marcasDoEixo } from './escala';
import { formatarData, formatarDataHora, formatarDocumento, formatarMoeda, iniciais } from './formato';
import { lerDecimal, lerInteiro, paraCampo, subtotalEmCentavos } from './numero';
import { agruparDias, periodoDoAtalho, validarPeriodo } from './periodo';
import { validarSenha } from './senha';
import { pontosPorDia } from './series';

const dias = (inicio: string, quantidade: number) =>
  Array.from({ length: quantidade }, (_, i) => {
    const data = new Date(`${inicio}T12:00:00Z`);
    data.setUTCDate(data.getUTCDate() + i);
    return { chave: data.toISOString().slice(0, 10), total: 1 };
  });

describe('lerDecimal', () => {
  it.each([
    ['1234,56', 1234.56], ['1.234,56', 1234.56], ['10.5', 10.5], ['1.234', 1234], ['R$ 9,9', 9.9], [' 7 ', 7],
    ['9.999.999.999,99', 9999999999.99], ['0', 0],
  ])('le %s como %d', (texto, valor) => expect(lerDecimal(texto)).toBe(valor));

  it.each(['', 'abc', '1,234', '1.23,4', '12.34,5', '-5', '1e3', '1,2,3', '1.2345'])('recusa "%s"', (texto) =>
    expect(lerDecimal(texto)).toBeNull());
});

describe('numeros', () => {
  it('le somente inteiros sem sinal', () => {
    expect(lerInteiro(' 12 ')).toBe(12);
    expect(['1,5', '-1', '', '1.000', '12345678901'].map(lerInteiro)).toEqual([null, null, null, null, null]);
  });
  it('mostra o valor com virgula para edicao', () => expect([paraCampo(1234.5), paraCampo(undefined)]).toEqual(['1234,50', '']));
  it('soma em centavos, sem erro de ponto flutuante', () => expect(subtotalEmCentavos(3, 0.1, 0.2)).toBe(10));
});

describe('formatacao', () => {
  it('nao desloca a data pelo fuso do navegador', () => {
    expect(formatarData('2026-12-13')).toBe('13/12/2026');
    expect(formatarDataHora('2026-12-13T23:59:58.123-03:00')).toBe('13/12/2026 23:59');
    expect(formatarDataHora('2026-01-01T00:00:05', true)).toBe('01/01/2026 00:00:05');
    // o LocalDateTime omite os segundos quando sao zero
    expect(formatarDataHora('2026-01-01T10:00', true)).toBe('01/01/2026 10:00:00');
  });
  it('mostra traco quando nao ha valor', () => expect([formatarData(undefined), formatarMoeda(undefined)]).toEqual(['—', '—']));
  it('formata moeda', () => expect(formatarMoeda(1234.5).replace(/\s/g, ' ')).toBe('R$ 1.234,50'));
  it('formata CPF e CNPJ', () => {
    expect(formatarDocumento('12345678901')).toBe('123.456.789-01');
    expect(formatarDocumento('12345678000199')).toBe('12.345.678/0001-99');
  });
  it('monta as iniciais', () => expect([iniciais('Ana Maria Souza'), iniciais('Bia')]).toEqual(['AS', 'B']));
});

describe('acentuar', () => {
  it.each([
    ['nome e obrigatorio', 'nome é obrigatório'],
    ['Nao e possivel finalizar um pedido', 'Não é possível finalizar um pedido'],
    ['Desconto deve estar entre zero e o valor bruto do item', 'Desconto deve estar entre zero e o valor bruto do item'],
    ['Ja existe um cliente cadastrado com este CPF/CNPJ', 'Já existe um cliente cadastrado com este CPF/CNPJ'],
    ["produto 'Cafe nao moido' (disponivel: 2)", "produto 'Cafe nao moido' (disponível: 2)"],
    ['Lancamento ja esta pago', 'Lançamento já está pago'],
    ['Você não tem permissão para esta operação', 'Você não tem permissão para esta operação'],
    ['cpfCnpj e obrigatorio', 'CPF/CNPJ é obrigatório'],
    ['A senha não pode conter o login', 'A senha não pode conter o login'],
  ])('%s', (original, esperado) => expect(acentuar(original)).toBe(esperado));
});

describe('periodo', () => {
  const hoje = new Date(2026, 11, 13, 23, 30);
  it('conta o dia de hoje nos atalhos, pela data local', () => {
    expect(periodoDoAtalho('7', hoje)).toEqual({ dataInicio: '2026-12-07', dataFim: '2026-12-13' });
    expect(periodoDoAtalho('hoje', hoje)).toEqual({ dataInicio: '2026-12-13', dataFim: '2026-12-13' });
    expect(periodoDoAtalho('mes', hoje)).toEqual({ dataInicio: '2026-12-01', dataFim: '2026-12-13' });
  });
  it('valida ordem, preenchimento e tamanho', () => {
    expect(validarPeriodo({ dataInicio: '2026-01-02', dataFim: '2026-01-01' })).toMatch(/anterior/);
    expect(validarPeriodo({ dataInicio: '', dataFim: '2026-01-01' })).toMatch(/Informe/);
    expect(validarPeriodo({ dataInicio: '2025-01-01', dataFim: '2026-01-01' })).toBeUndefined();
    expect(validarPeriodo({ dataInicio: '2024-12-31', dataFim: '2026-01-01' })).toMatch(/366/);
  });
  it('agrupa por dia, semana ou mes sem perder nenhum dia', () => {
    for (const [quantidade, granularidade] of [[30, 'dia'], [90, 'semana'], [366, 'mês']] as const) {
      const resultado = agruparDias(dias('2026-01-01', quantidade));
      expect(resultado.granularidade).toBe(granularidade);
      expect(resultado.grupos.flatMap((grupo) => grupo.dias)).toHaveLength(quantidade);
    }
  });
  it('comeca as semanas na segunda-feira e limita ao periodo', () => {
    const { grupos } = agruparDias(dias('2026-01-01', 60)); // 01/01/2026 foi uma quinta-feira
    expect(grupos.slice(0, 2).map(({ inicio, fim }) => [inicio, fim])).toEqual([['2026-01-01', '2026-01-04'], ['2026-01-05', '2026-01-11']]);
  });
  it('soma os valores de cada grupo no grafico', () => {
    const pontos = pontosPorDia(dias('2026-01-01', 200), ({ total }) => [total, 2 * total]);
    expect(pontos[0]).toMatchObject({ rotulo: 'jan/26', titulo: '01/01/2026 a 31/01/2026', valores: [31, 62] });
  });
});

describe('marcasDoEixo', () => {
  it.each([[0, [0, 1]], [1, [0, 1]], [3, [0, 1, 2, 3]], [290, [0, 100, 200, 300]], [1000, [0, 500, 1000]]])('ate %d', (maximo, marcas) =>
    expect(marcasDoEixo(maximo)).toEqual(marcas));
});

describe('validarSenha', () => {
  it('segue os requisitos da API', () => {
    expect(validarSenha('curta1')).toMatch(/8/);
    expect(validarSenha('somenteletras')).toMatch(/número/);
    expect(validarSenha('Maria2026x', 'maria')).toMatch(/login/);
    expect(validarSenha('Trocar#2026', 'maria')).toBeUndefined();
  });
});
