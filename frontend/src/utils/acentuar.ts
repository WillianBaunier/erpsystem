/**
 * As mensagens mais antigas da API nao tem acentos e fazem parte do contrato com outros clientes.
 * A correcao e feita so na exibicao, e nunca dentro de aspas (onde ha dados, como a descricao do produto).
 */
const PALAVRAS: Record<string, string> = {
  nao: 'não',
  ja: 'já',
  obrigatorio: 'obrigatório',
  obrigatoria: 'obrigatória',
  minimo: 'mínimo',
  maximo: 'máximo',
  invalido: 'inválido',
  invalida: 'inválida',
  invalidos: 'inválidos',
  possivel: 'possível',
  disponivel: 'disponível',
  saida: 'saída',
  edicao: 'edição',
  codigo: 'código',
  descricao: 'descrição',
  preco: 'preço',
  unitario: 'unitário',
  negocio: 'negócio',
  requisicao: 'requisição',
  operacao: 'operação',
  usuario: 'usuário',
  digitos: 'dígitos',
  numericos: 'numéricos',
  numero: 'número',
  lancamento: 'lançamento',
  historico: 'histórico',
  parametro: 'parâmetro',
  parametros: 'parâmetros',
  periodo: 'período',
  valida: 'válida',
  metodo: 'método',
};

const CAMPOS: Record<string, string> = {
  cpfCnpj: 'CPF/CNPJ',
  cep: 'CEP',
  email: 'e-mail',
  estoqueMinimo: 'estoque mínimo',
  valorUnitario: 'valor unitário',
  clienteId: 'cliente',
  produtoId: 'produto',
  dataInicio: 'data inicial',
  dataFim: 'data final',
};

export function acentuar(mensagem: string): string {
  return mensagem
    .split(/('[^']*')/)
    .map((trecho) =>
      trecho.startsWith("'")
        ? trecho
        : trecho
            // "e" e "esta" so sao verbos nestas construcoes
            .replace(/\bja esta\b/gi, 'ja está')
            .replace(/(\bnao) e\b|\be(?= obrigatori)/gi, (_, nao?: string) => (nao ? `${nao} é` : 'é'))
            .replace(/\p{L}+/gu, corrigir),
    )
    .join('');
}

function corrigir(palavra: string): string {
  if (Object.hasOwn(CAMPOS, palavra)) {
    return CAMPOS[palavra]!;
  }
  const minuscula = palavra.toLowerCase();
  if (!Object.hasOwn(PALAVRAS, minuscula)) {
    return palavra;
  }
  const certa = PALAVRAS[minuscula]!;
  return palavra[0] === minuscula[0] ? certa : certa[0]!.toUpperCase() + certa.slice(1);
}

export function maiuscula(texto: string): string {
  return texto.charAt(0).toUpperCase() + texto.slice(1);
}
