import { produtos } from '../api/recursos';
import type { Produto } from '../api/tipos';
import { formatarInteiro, formatarMoeda } from '../utils/formato';
import { BuscaSelecao } from './BuscaSelecao';

/** Somente produtos ativos: os inativos nao podem entrar em pedidos. */
export function BuscaProduto({ aoEscolher }: { aoEscolher: (produto: Produto) => void }) {
  return (
    <BuscaSelecao
      rotulo="Adicionar produto"
      placeholder="Código ou descrição"
      buscar={async (busca, sinal) => (await produtos.listar({ busca, ativo: true, tamanho: 10 }, sinal)).conteudo}
      descrever={({ id, codigo, descricao, preco, quantidade }) => ({
        chave: id,
        titulo: descricao,
        detalhe: `${codigo}, ${formatarMoeda(preco)}, ${quantidade > 0 ? `${formatarInteiro(quantidade)} em estoque` : 'sem estoque'}`,
      })}
      aoEscolher={(produto) => produto && aoEscolher(produto)}
      limparAoEscolher
    />
  );
}
