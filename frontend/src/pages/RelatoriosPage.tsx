import { useState } from 'react';
import { Link } from 'react-router-dom';
import { mensagemDe } from '../api/http';
import { relatorios } from '../api/recursos';
import type { Permissao } from '../api/tipos';
import { useSessao } from '../auth/SessaoContext';
import { Abas } from '../components/Abas';
import { Botao } from '../components/Botao';
import { Carregando, FalhaAoCarregar, Mensagem } from '../components/Estados';
import { Indicador } from '../components/Indicador';
import { useNotificar } from '../components/Notificacoes';
import { Cartao, Etiqueta, Pagina } from '../components/Pagina';
import { SeletorPeriodo } from '../components/SeletorPeriodo';
import { Tabela } from '../components/Tabela';
import { baixarArquivo } from '../utils/baixar';
import { formatarData, formatarInteiro, formatarMoeda, plural } from '../utils/formato';
import type { Periodo } from '../utils/periodo';
import { useDados } from '../utils/useDados';
import type { Dados } from '../utils/useDados';
import { useFiltros } from '../utils/useFiltros';
import { usePeriodo } from '../utils/usePeriodo';

const ABAS: { valor: string; rotulo: string; permissao: Permissao }[] = [
  { valor: 'produtos', rotulo: 'Produtos vendidos', permissao: 'RELATORIO_VENDAS:VISUALIZAR' },
  { valor: 'clientes', rotulo: 'Melhores clientes', permissao: 'RELATORIO_VENDAS:VISUALIZAR' },
  { valor: 'caixa', rotulo: 'Faturamento e caixa', permissao: 'RELATORIO_FINANCEIRO:VISUALIZAR' },
  { valor: 'estoque', rotulo: 'Estoque baixo', permissao: 'RELATORIO_ESTOQUE:VISUALIZAR' },
];

export function RelatoriosPage() {
  const { pode } = useSessao();
  const { filtros } = useFiltros(['aba']);
  const { periodo, mudarPeriodo } = usePeriodo();
  const abas = ABAS.filter(({ permissao }) => pode(permissao));
  const atual = abas.find(({ valor }) => valor === filtros.aba)?.valor ?? abas[0]!.valor;

  return (
    <Pagina titulo="Relatórios">
      <Abas rotulo="Relatórios" atual={atual} abas={abas} manter={['dataInicio', 'dataFim']} />
      {atual !== 'estoque' && <div className="filtros"><SeletorPeriodo periodo={periodo} aoMudar={mudarPeriodo} /></div>}
      {atual === 'produtos' && <ProdutosVendidos periodo={periodo} />}
      {atual === 'clientes' && <MelhoresClientes periodo={periodo} />}
      {atual === 'caixa' && <FaturamentoECaixa periodo={periodo} />}
      {atual === 'estoque' && <EstoqueBaixo />}
    </Pagina>
  );
}

function ProdutosVendidos({ periodo }: { periodo: Periodo }) {
  const consulta = useDados(JSON.stringify(periodo), (sinal) => relatorios.produtosVendidos(periodo, sinal));
  return (
    <Cartao
      titulo="Produtos vendidos"
      descricao={`Pedidos finalizados de ${descrever(periodo)}`}
      acoes={<div className="etiquetas"><Exportar relatorio="produtos-vendidos" formato="pdf" periodo={periodo} /><Exportar relatorio="produtos-vendidos" formato="excel" periodo={periodo} /></div>}
    >
      <Conteudo consulta={consulta}>
        {(linhas) => linhas.length === 0 ? <Mensagem titulo="Nenhuma venda neste período" /> : (
          <Tabela
            legenda="Produtos vendidos"
            linhas={linhas}
            chave={({ codigo }) => codigo}
            colunas={[
              { titulo: 'Código', celula: ({ codigo }) => codigo },
              { titulo: 'Descrição', celula: ({ descricao }) => descricao },
              { titulo: 'Quantidade', numerica: true, celula: ({ quantidadeVendida }) => formatarInteiro(quantidadeVendida) },
              { titulo: 'Total vendido', numerica: true, celula: ({ totalVendido }) => formatarMoeda(totalVendido) },
            ]}
          />
        )}
      </Conteudo>
    </Cartao>
  );
}

function MelhoresClientes({ periodo }: { periodo: Periodo }) {
  const { pode } = useSessao();
  const consulta = useDados(JSON.stringify(periodo), (sinal) => relatorios.topClientes(periodo, sinal));
  return (
    <Cartao titulo="Melhores clientes" descricao={`Por valor comprado, de ${descrever(periodo)}`}>
      <Conteudo consulta={consulta}>
        {(linhas) => linhas.length === 0 ? <Mensagem titulo="Nenhuma venda neste período" /> : (
          <Tabela
            legenda="Melhores clientes"
            linhas={linhas}
            chave={({ clienteId }) => clienteId}
            colunas={[
              { titulo: 'Cliente', celula: ({ clienteId, nome }) => (pode('CLIENTES:VISUALIZAR') ? <Link to={`/clientes/${clienteId}`}>{nome}</Link> : nome) },
              { titulo: 'Pedidos', numerica: true, celula: ({ totalPedidos }) => formatarInteiro(totalPedidos) },
              { titulo: 'Total comprado', numerica: true, celula: ({ totalComprado }) => formatarMoeda(totalComprado) },
            ]}
          />
        )}
      </Conteudo>
    </Cartao>
  );
}

function FaturamentoECaixa({ periodo }: { periodo: Periodo }) {
  const consulta = useDados(JSON.stringify(periodo), async (sinal) => {
    const [faturamento, caixa] = await Promise.all([relatorios.faturamento(periodo, sinal), relatorios.fluxoCaixa(periodo, sinal)]);
    return { faturamento, caixa };
  });
  return (
    <Cartao
      titulo="Faturamento e fluxo de caixa"
      descricao={`De ${descrever(periodo)}`}
      acoes={<Exportar relatorio="fluxo-caixa" formato="pdf" periodo={periodo} rotulo="Fluxo de caixa em PDF" />}
    >
      <Conteudo consulta={consulta}>
        {({ faturamento, caixa }) => (
          <div className="indicadores sem-margem">
            <Indicador rotulo="Faturamento" valor={formatarMoeda(faturamento.totalFaturado)}>
              {plural(faturamento.totalPedidos, 'pedido finalizado', 'pedidos finalizados')}
            </Indicador>
            <Indicador rotulo="Entradas" valor={formatarMoeda(caixa.totalEntradas)}>Contas recebidas</Indicador>
            <Indicador rotulo="Saídas" valor={formatarMoeda(caixa.totalSaidas)}>Contas pagas</Indicador>
            <Indicador rotulo="Saldo" valor={formatarMoeda(caixa.saldo)}>{caixa.saldo < 0 ? 'Saiu mais do que entrou' : 'Entradas menos saídas'}</Indicador>
          </div>
        )}
      </Conteudo>
    </Cartao>
  );
}

function EstoqueBaixo() {
  const { pode } = useSessao();
  const consulta = useDados('estoque', relatorios.semEstoque);
  return (
    <Cartao titulo="Estoque baixo" descricao="Produtos sem estoque, ou com quantidade igual ou menor que o mínimo">
      <Conteudo consulta={consulta}>
        {(linhas) => linhas.length === 0 ? <Mensagem icone="certo" titulo="Nenhum produto com estoque baixo" /> : (
          <Tabela
            legenda="Produtos com estoque baixo"
            linhas={linhas}
            chave={({ id }) => id}
            colunas={[
              { titulo: 'Código', celula: ({ codigo }) => codigo },
              { titulo: 'Descrição', celula: ({ id, descricao }) => (pode('PRODUTOS:VISUALIZAR') ? <Link to={`/produtos/${id}`}>{descricao}</Link> : descricao) },
              { titulo: 'Em estoque', numerica: true, celula: ({ quantidade }) => formatarInteiro(quantidade) },
              { titulo: 'Mínimo', numerica: true, celula: ({ estoqueMinimo }) => formatarInteiro(estoqueMinimo) },
              { titulo: 'Situação', celula: ({ quantidade }) => <Etiqueta tom={quantidade === 0 ? 'perigo' : 'aviso'}>{quantidade === 0 ? 'Sem estoque' : 'Estoque baixo'}</Etiqueta> },
            ]}
          />
        )}
      </Conteudo>
    </Cartao>
  );
}

function Conteudo<T>({ consulta, children }: { consulta: Dados<T>; children: (dados: T) => JSX.Element }) {
  const { dados, erro, carregando, recarregar } = consulta;
  if (erro) {
    return <FalhaAoCarregar erro={erro} aoTentar={recarregar} />;
  }
  return dados === undefined ? <Carregando /> : <div className={carregando ? 'recarregando' : undefined} aria-busy={carregando}>{children(dados)}</div>;
}

interface PropsExportar {
  relatorio: 'produtos-vendidos' | 'fluxo-caixa';
  formato: 'pdf' | 'excel';
  periodo: Periodo;
  rotulo?: string;
}

function Exportar({ relatorio, formato, periodo, rotulo }: PropsExportar) {
  const notificar = useNotificar();
  const [ocupado, setOcupado] = useState(false);
  const exportar = async () => {
    setOcupado(true);
    try {
      const { conteudo } = await relatorios.exportar(relatorio, formato, periodo);
      baixarArquivo(conteudo, `${relatorio}-${periodo.dataInicio}-a-${periodo.dataFim}.${formato === 'pdf' ? 'pdf' : 'xlsx'}`);
    } catch (erro) {
      notificar.erro(mensagemDe(erro));
    } finally {
      setOcupado(false);
    }
  };
  return (
    <Botao tipo="secundario" pequeno icone="baixar" ocupado={ocupado} onClick={() => void exportar()}>
      {rotulo ?? (formato === 'pdf' ? 'PDF' : 'Excel')}
    </Botao>
  );
}

function descrever({ dataInicio, dataFim }: Periodo): string {
  return dataInicio === dataFim ? formatarData(dataInicio) : `${formatarData(dataInicio)} a ${formatarData(dataFim)}`;
}
