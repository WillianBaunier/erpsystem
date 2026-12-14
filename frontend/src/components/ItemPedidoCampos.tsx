import type { NovoItem } from '../api/recursos';
import type { Produto } from '../api/tipos';
import { formatarInteiro, formatarMoeda, VAZIO } from '../utils/formato';
import { lerDecimal, lerInteiro, paraCampo, subtotalEmCentavos } from '../utils/numero';
import { Campo, CampoValor } from './Campo';
import { Icone } from './Icone';

export interface Rascunho {
  chave: number;
  produto: Produto;
  quantidade: string;
  valorUnitario: string;
  desconto: string;
}

export type ErrosItem = Partial<Record<'quantidade' | 'valorUnitario' | 'desconto', string>>;

/** O preco vem do cadastro e pode ser negociado pelo vendedor. */
export function novoRascunho(produto: Produto, chave = 0): Rascunho {
  return { chave, produto, quantidade: '1', valorUnitario: paraCampo(produto.preco), desconto: '0,00' };
}

export function subtotalDoRascunho({ quantidade, valorUnitario, desconto }: Rascunho): number | null {
  const [quantos, valor, menos] = [lerInteiro(quantidade), lerDecimal(valorUnitario), lerDecimal(desconto || '0')];
  return quantos === null || valor === null || menos === null ? null : subtotalEmCentavos(quantos, valor, menos);
}

export function validarRascunho(item: Rascunho): ErrosItem {
  const quantidade = lerInteiro(item.quantidade) ?? 0;
  const valor = lerDecimal(item.valorUnitario) ?? 0;
  const desconto = lerDecimal(item.desconto || '0');
  const erros: ErrosItem = {};
  if (quantidade < 1) {
    erros.quantidade = 'Mínimo 1';
  } else if (quantidade > item.produto.quantidade) {
    erros.quantidade = `Só há ${formatarInteiro(item.produto.quantidade)}`;
  }
  if (valor <= 0) {
    erros.valorUnitario = 'Valor inválido';
  }
  if (desconto === null) {
    erros.desconto = 'Valor inválido';
  } else if ((subtotalDoRascunho(item) ?? 0) < 0) {
    erros.desconto = 'Maior que o item';
  }
  return erros;
}

export function paraNovoItem({ produto, quantidade, valorUnitario, desconto }: Rascunho): NovoItem {
  return {
    produtoId: produto.id,
    quantidade: lerInteiro(quantidade)!,
    valorUnitario: lerDecimal(valorUnitario)!,
    desconto: lerDecimal(desconto || '0')!,
  };
}

interface Props {
  item: Rascunho;
  erros: ErrosItem;
  aoMudar: (item: Rascunho) => void;
  aoRemover: () => void;
}

export function ItemPedidoCampos({ item, erros, aoMudar, aoRemover }: Props) {
  const { produto } = item;
  const subtotal = subtotalDoRascunho(item);
  return (
    <div className="item-novo" role="group" aria-label={produto.descricao}>
      <div className="item-nome">
        <strong>{produto.descricao}</strong>
        <small>{produto.codigo}, {formatarInteiro(produto.quantidade)} em estoque, preço de cadastro {formatarMoeda(produto.preco)}</small>
      </div>
      <Campo
        rotulo="Quantidade" inputMode="numeric" maxLength={9} autoComplete="off" value={item.quantidade} erro={erros.quantidade}
        onChange={(e) => aoMudar({ ...item, quantidade: e.target.value })}
      />
      <CampoValor
        rotulo="Valor unitário" value={item.valorUnitario} erro={erros.valorUnitario}
        aoMudar={(valorUnitario) => aoMudar({ ...item, valorUnitario })}
      />
      <CampoValor
        rotulo="Desconto (R$)" value={item.desconto} erro={erros.desconto}
        aoMudar={(desconto) => aoMudar({ ...item, desconto })}
      />
      <div className="item-subtotal">
        <span>Subtotal</span>
        <strong>{subtotal === null ? VAZIO : formatarMoeda(subtotal / 100)}</strong>
      </div>
      <button type="button" className="botao-icone" aria-label={`Remover ${produto.descricao}`} onClick={aoRemover}>
        <Icone nome="lixeira" tamanho={18} />
      </button>
    </div>
  );
}
