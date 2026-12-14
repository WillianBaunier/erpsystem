import { Link } from 'react-router-dom';
import type { ReactNode } from 'react';
import { dashboard } from '../api/recursos';
import type { Dashboard, Permissao, Uso } from '../api/tipos';
import { useSessao } from '../auth/SessaoContext';
import { Carregando, FalhaAoCarregar } from '../components/Estados';
import { GraficoBarras, GraficoColunas } from '../components/Graficos';
import type { Serie } from '../components/Graficos';
import { Indicador } from '../components/Indicador';
import { Cartao, Pagina } from '../components/Pagina';
import { SeletorPeriodo } from '../components/SeletorPeriodo';
import { formatarInteiro, formatarMoeda, plural } from '../utils/formato';
import { agruparDias } from '../utils/periodo';
import { ROTULO_MODULO, rotular } from '../utils/rotulos';
import { pontosPorDia } from '../utils/series';
import { useDados } from '../utils/useDados';
import { usePeriodo } from '../utils/usePeriodo';

const SERIES: Serie[] = [{ rotulo: 'Consultas', cor: 'azul' }, { rotulo: 'Alterações', cor: 'laranja' }];

export function DashboardPage() {
  const { periodo, mudarPeriodo } = usePeriodo();
  const { dados, erro, carregando, recarregar } = useDados(JSON.stringify(periodo), (sinal) => dashboard.consultar(periodo, sinal));

  return (
    <Pagina titulo="Dashboard" descricao="Uso do sistema e números do negócio.">
      <div className="filtros"><SeletorPeriodo periodo={periodo} aoMudar={mudarPeriodo} /></div>
      {erro ? <FalhaAoCarregar erro={erro} aoTentar={recarregar} /> : !dados ? <Carregando /> : (
        <div className={carregando ? 'recarregando' : undefined} aria-busy={carregando}><Conteudo dados={dados} /></div>
      )}
    </Pagina>
  );
}

function Conteudo({ dados }: { dados: Dashboard }) {
  const { usuarios, operacoes, porDia, porModulo, negocio } = dados;
  const { granularidade } = agruparDias(porDia);
  return (
    <>
      <div className="indicadores">
        <Indicador rotulo="Operações no período" valor={formatarInteiro(operacoes.total)}>
          {comparar(operacoes.total, operacoes.totalPeriodoAnterior)}
        </Indicador>
        <Indicador rotulo="Usuários que usaram o sistema" valor={formatarInteiro(usuarios.comAtividade)}>
          {plural(operacoes.logins, 'login', 'logins')} no período
        </Indicador>
        <Indicador rotulo="Usuários ativos" valor={formatarInteiro(usuarios.ativos)}>
          {plural(usuarios.inativos, 'inativo', 'inativos')}
        </Indicador>
        <Indicador rotulo="Operações não concluídas" valor={formatarInteiro(operacoes.falhas + operacoes.negados)}>
          {plural(operacoes.falhas, 'falha', 'falhas')} e {plural(operacoes.negados, 'acesso negado', 'acessos negados')}
        </Indicador>
      </div>

      <Cartao titulo="Evolução das atividades" descricao={`Operações concluídas por ${granularidade}`}>
        <GraficoColunas
          descricao={`Operações concluídas por ${granularidade}`}
          dimensao={granularidade === 'dia' ? 'Dia' : 'Período'}
          series={SERIES}
          pontos={pontosPorDia(porDia, valoresDeUso)}
          vazio="Nenhuma atividade neste período"
        />
      </Cartao>

      <div className="colunas">
        <Cartao titulo="Uso dos módulos" descricao="Operações concluídas em cada módulo">
          <GraficoBarras
            descricao="Operações concluídas por módulo"
            dimensao="Módulo"
            series={SERIES}
            pontos={porModulo.map((uso) => {
              const rotulo = rotular(ROTULO_MODULO, uso.chave);
              return {
                chave: uso.chave,
                rotulo,
                titulo: `${rotulo} (${plural(uso.usuarios, 'usuário', 'usuários')})`,
                valores: valoresDeUso(uso),
              };
            })}
            vazio="Nenhum módulo usado neste período"
          />
        </Cartao>
        <Negocio negocio={negocio} />
      </div>
      <p className="secundario pequeno">
        Os números de uso vêm da trilha de auditoria. Consultas repetidas da mesma tela pelo mesmo usuário em poucos minutos contam uma vez.
      </p>
    </>
  );
}

function Negocio({ negocio }: { negocio: Dashboard['negocio'] }) {
  const { pode } = useSessao();
  const ligar = (permissao: Permissao, para: string, texto: string): ReactNode =>
    pode(permissao) && <Link to={para}>{texto}</Link>;
  const linhas: [string, ReactNode, ReactNode][] = [];
  if (negocio.totalFaturado !== undefined) {
    linhas.push(['Faturamento', formatarMoeda(negocio.totalFaturado), `${plural(negocio.pedidosFinalizados ?? 0, 'pedido finalizado', 'pedidos finalizados')} no período`]);
  }
  if (negocio.entradasCaixa !== undefined) {
    linhas.push(['Recebimentos', formatarMoeda(negocio.entradasCaixa), 'no período']);
    linhas.push(['Pagamentos', formatarMoeda(negocio.saidasCaixa), 'no período']);
  }
  if (negocio.clientesAtivos !== undefined) {
    linhas.push([
      'Clientes ativos', formatarInteiro(negocio.clientesAtivos), ligar('CLIENTES:VISUALIZAR', '/clientes?status=ATIVO', 'ver lista'),
    ]);
  }
  if (negocio.produtosAtivos !== undefined) {
    linhas.push(['Produtos ativos', formatarInteiro(negocio.produtosAtivos), ligar('PRODUTOS:VISUALIZAR', '/produtos?ativo=true', 'ver lista')]);
  }
  if (negocio.produtosEstoqueBaixo !== undefined) {
    linhas.push([
      'Produtos com estoque baixo', formatarInteiro(negocio.produtosEstoqueBaixo),
      ligar('RELATORIO_ESTOQUE:VISUALIZAR', '/relatorios?aba=estoque', 'ver lista'),
    ]);
  }
  if (linhas.length === 0) {
    return null;
  }
  return (
    <Cartao titulo="Números do negócio">
      <dl className="lista-valores">
        {linhas.map(([rotulo, valor, nota]) => (
          <div key={rotulo}>
            <dt>{rotulo}<small>{nota}</small></dt>
            <dd>{valor}</dd>
          </div>
        ))}
      </dl>
    </Cartao>
  );
}

const valoresDeUso = ({ consultas, alteracoes }: Uso) => [consultas, alteracoes];

function comparar(atual: number, anterior: number): string {
  if (anterior === 0) {
    return 'Sem atividade no período anterior';
  }
  const variacao = Math.round(((atual - anterior) / anterior) * 100);
  if (variacao === 0) {
    return 'Igual ao período anterior';
  }
  return `${formatarInteiro(Math.abs(variacao))}% ${variacao > 0 ? 'a mais' : 'a menos'} que no período anterior`;
}
