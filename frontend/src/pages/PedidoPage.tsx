import { useState } from 'react';
import type { FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { mensagemDe } from '../api/http';
import { pedidos } from '../api/recursos';
import type { ItemPedido, Pedido } from '../api/tipos';
import { useSessao } from '../auth/SessaoContext';
import { Botao } from '../components/Botao';
import { BuscaProduto } from '../components/BuscaProduto';
import { Alerta, Carregando, FalhaAoCarregar, Mensagem } from '../components/Estados';
import { ItemPedidoCampos, novoRascunho, paraNovoItem, validarRascunho } from '../components/ItemPedidoCampos';
import type { ErrosItem, Rascunho } from '../components/ItemPedidoCampos';
import { Confirmacao } from '../components/Modal';
import { useNotificar } from '../components/Notificacoes';
import { Cartao, Detalhes, Pagina } from '../components/Pagina';
import { Tabela } from '../components/Tabela';
import type { Coluna } from '../components/Tabela';
import { formatarDataHora, formatarInteiro, formatarMoeda } from '../utils/formato';
import { useDados } from '../utils/useDados';
import { StatusDoPedido } from './PedidosPage';

const LISTA = { para: '/pedidos', rotulo: 'Pedidos' };

export function PedidoPage({ numero }: { numero: number }) {
  const { pode } = useSessao();
  const notificar = useNotificar();
  const [dialogo, setDialogo] = useState<'finalizar' | 'cancelar' | ItemPedido>();
  const { dados: pedido, erro, recarregar, substituir } = useDados(String(numero), (sinal) => pedidos.consultar(numero, sinal));

  if (!pedido) {
    return (
      <Pagina titulo={`Pedido ${numero}`} voltar={LISTA}>
        <Cartao>{erro ? <FalhaAoCarregar erro={erro} aoTentar={recarregar} /> : <Carregando />}</Cartao>
      </Pagina>
    );
  }

  const aberto = pedido.status === 'ABERTO';
  const editavel = aberto && pode('PEDIDOS:EDITAR');
  const fechar = () => setDialogo(undefined);
  const executar = (acao: () => Promise<Pedido>, aviso: string) => async () => {
    substituir(await acao());
    fechar();
    notificar.sucesso(aviso);
  };

  return (
    <Pagina
      titulo={`Pedido ${pedido.numero}`}
      voltar={LISTA}
      acoes={aberto && (
        <>
          {pode('PEDIDOS:EXCLUIR') && <Botao tipo="secundario" onClick={() => setDialogo('cancelar')}>Cancelar pedido</Botao>}
          {editavel && (
            <Botao icone="certo" disabled={pedido.itens.length === 0} onClick={() => setDialogo('finalizar')}>Finalizar pedido</Botao>
          )}
        </>
      )}
    >
      <Cartao>
        <Detalhes
          itens={[
            ['Cliente', pode('CLIENTES:VISUALIZAR') ? <Link to={`/clientes/${pedido.clienteId}`}>{pedido.clienteNome}</Link> : pedido.clienteNome],
            ['Data', formatarDataHora(pedido.data)],
            ['Situação', <StatusDoPedido key="s" status={pedido.status} />],
          ]}
        />
      </Cartao>
      <Cartao titulo="Itens">
        {pedido.itens.length === 0 ? <Mensagem titulo="Este pedido não tem itens" /> : (
          <>
            <Tabela legenda="Itens do pedido" linhas={pedido.itens} chave={({ id }) => id} colunas={colunas(editavel ? setDialogo : undefined)} />
            <p className="total"><span>Total</span><strong>{formatarMoeda(pedido.valorTotal)}</strong></p>
          </>
        )}
        {editavel && pode('PRODUTOS:VISUALIZAR') && <NovoItemDoPedido pedido={pedido} aoAdicionar={substituir} />}
      </Cartao>

      {dialogo === 'finalizar' && (
        <Confirmacao titulo="Finalizar pedido" acao="Finalizar" aoFechar={fechar} aoConfirmar={executar(() => pedidos.finalizar(numero), 'Pedido finalizado.')}>
          <p>
            O estoque será baixado e uma conta a receber de <strong>{formatarMoeda(pedido.valorTotal)}</strong> será gerada.
            O pedido não poderá mais ser alterado.
          </p>
        </Confirmacao>
      )}
      {dialogo === 'cancelar' && (
        <Confirmacao titulo="Cancelar pedido" acao="Cancelar pedido" perigo aoFechar={fechar} aoConfirmar={executar(() => pedidos.cancelar(numero), 'Pedido cancelado.')}>
          <p>O pedido {numero} não poderá ser reaberto.</p>
        </Confirmacao>
      )}
      {typeof dialogo === 'object' && (
        <Confirmacao titulo="Remover item" acao="Remover" perigo aoFechar={fechar} aoConfirmar={executar(() => pedidos.removerItem(numero, dialogo.id), 'Item removido.')}>
          <p>Remover <strong>{dialogo.produtoDescricao}</strong> do pedido {numero}?</p>
        </Confirmacao>
      )}
    </Pagina>
  );
}

function colunas(remover?: (item: ItemPedido) => void): Coluna<ItemPedido>[] {
  const lista: Coluna<ItemPedido>[] = [
    { titulo: 'Produto', celula: ({ produtoDescricao }) => produtoDescricao },
    { titulo: 'Quantidade', numerica: true, celula: ({ quantidade }) => formatarInteiro(quantidade) },
    { titulo: 'Valor unitário', numerica: true, celula: ({ valorUnitario }) => formatarMoeda(valorUnitario) },
    { titulo: 'Desconto', numerica: true, celula: ({ desconto }) => formatarMoeda(desconto) },
    { titulo: 'Subtotal', numerica: true, celula: ({ subtotal }) => formatarMoeda(subtotal) },
  ];
  if (remover) {
    lista.push({
      titulo: 'Ações',
      acoes: true,
      celula: (item) => (
        <Botao tipo="discreto" pequeno className="texto-perigo" aria-label={`Remover ${item.produtoDescricao}`} onClick={() => remover(item)}>
          Remover
        </Botao>
      ),
    });
  }
  return lista;
}

function NovoItemDoPedido({ pedido, aoAdicionar }: { pedido: Pedido; aoAdicionar: (pedido: Pedido) => void }) {
  const notificar = useNotificar();
  const [item, setItem] = useState<Rascunho>();
  const [erros, setErros] = useState<ErrosItem>({});
  const [erro, setErro] = useState<string>();
  const [enviando, setEnviando] = useState(false);

  const trocar = (novo?: Rascunho) => {
    setItem(novo);
    setErros({});
    setErro(undefined);
  };

  if (!item) {
    return <div className="adicionar-item"><BuscaProduto aoEscolher={(produto) => trocar(novoRascunho(produto))} /></div>;
  }

  const submeter = async (evento: FormEvent) => {
    evento.preventDefault();
    const encontrados = validarRascunho(item);
    setErros(encontrados);
    if (Object.keys(encontrados).length > 0) {
      return;
    }
    setErro(undefined);
    setEnviando(true);
    try {
      aoAdicionar(await pedidos.adicionarItem(pedido.numero, paraNovoItem(item)));
      trocar();
      notificar.sucesso('Item adicionado.');
    } catch (falha) {
      setErro(mensagemDe(falha));
    } finally {
      setEnviando(false);
    }
  };

  return (
    <form className="adicionar-item" noValidate onSubmit={submeter}>
      {erro && <Alerta>{erro}</Alerta>}
      <ItemPedidoCampos item={item} erros={erros} aoMudar={trocar} aoRemover={() => trocar()} />
      <div className="formulario-acoes"><Botao submete ocupado={enviando}>Adicionar ao pedido</Botao></div>
    </form>
  );
}
