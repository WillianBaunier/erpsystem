import { Link } from 'react-router-dom';
import { clientes, pedidos } from '../api/recursos';
import type { StatusPedido } from '../api/tipos';
import { useSessao } from '../auth/SessaoContext';
import { Botao } from '../components/Botao';
import { BuscaSelecao } from '../components/BuscaSelecao';
import { Selecao } from '../components/Campo';
import { Cartao, Etiqueta, Pagina } from '../components/Pagina';
import type { Tom } from '../components/Pagina';
import { ListaPaginada } from '../components/Tabela';
import { formatarDataHora, formatarDocumento, formatarInteiro, formatarMoeda } from '../utils/formato';
import { opcoesDe } from '../utils/rotulos';
import { useDados } from '../utils/useDados';
import { useFiltros } from '../utils/useFiltros';

const ROTULO_STATUS: Record<StatusPedido, string> = { ABERTO: 'Aberto', FINALIZADO: 'Finalizado', CANCELADO: 'Cancelado' };
const TOM_STATUS: Record<StatusPedido, Tom> = { ABERTO: 'info', FINALIZADO: 'sucesso', CANCELADO: 'neutro' };

export function StatusDoPedido({ status }: { status: StatusPedido }) {
  return <Etiqueta tom={TOM_STATUS[status]}>{ROTULO_STATUS[status]}</Etiqueta>;
}

export function PedidosPage() {
  const { pode } = useSessao();
  const { filtros, pagina, filtrar, paginar, filtrado } = useFiltros(['clienteId', 'status']);
  const consulta = useDados(JSON.stringify([filtros, pagina]), (sinal) => pedidos.listar({ ...filtros, pagina }, sinal));
  const podeBuscarCliente = pode('CLIENTES:VISUALIZAR');
  const cliente = useDados(
    podeBuscarCliente && /^\d+$/.test(filtros.clienteId) ? filtros.clienteId : null,
    (sinal) => clientes.consultar(Number(filtros.clienteId), sinal),
  ).dados;
  const novo = pode('PEDIDOS:INCLUIR') && <Botao icone="mais" para="/pedidos/novo">Novo pedido</Botao>;

  return (
    <Pagina titulo="Pedidos" acoes={novo}>
      <Cartao>
        <div className="filtros">
          {podeBuscarCliente && (
            <BuscaSelecao
              rotulo="Cliente"
              placeholder="Todos"
              escolhido={filtros.clienteId ? cliente?.nome : undefined}
              buscar={async (busca, sinal) => (await clientes.listar({ busca, tamanho: 10 }, sinal)).conteudo}
              descrever={({ id, nome, cpfCnpj }) => ({ chave: id, titulo: nome, detalhe: formatarDocumento(cpfCnpj) })}
              aoEscolher={(escolhido) => filtrar({ clienteId: escolhido ? String(escolhido.id) : '' })}
            />
          )}
          <Selecao rotulo="Situação" value={filtros.status} opcoes={opcoesDe(ROTULO_STATUS, 'Todas')} onChange={(e) => filtrar({ status: e.target.value })} />
          {filtrado && <Botao tipo="discreto" onClick={() => filtrar({ clienteId: '', status: '' })}>Limpar filtros</Botao>}
        </div>
        <ListaPaginada
          legenda="Pedidos"
          consulta={consulta}
          aoPaginar={paginar}
          chave={({ numero }) => numero}
          vazio={filtrado ? { titulo: 'Nenhum pedido encontrado', texto: 'Mude os filtros.' } : { titulo: 'Nenhum pedido registrado', acoes: novo }}
          colunas={[
            { titulo: 'Número', celula: ({ numero }) => <Link to={`/pedidos/${numero}`}>Pedido {numero}</Link> },
            { titulo: 'Cliente', celula: ({ clienteNome }) => clienteNome },
            { titulo: 'Data', celula: ({ data }) => formatarDataHora(data) },
            { titulo: 'Itens', numerica: true, celula: ({ itens }) => formatarInteiro(itens.length) },
            { titulo: 'Total', numerica: true, celula: ({ valorTotal }) => formatarMoeda(valorTotal) },
            { titulo: 'Situação', celula: ({ status }) => <StatusDoPedido status={status} /> },
          ]}
        />
      </Cartao>
    </Pagina>
  );
}
