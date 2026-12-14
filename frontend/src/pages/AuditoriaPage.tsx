import { useState } from 'react';
import { auditoria } from '../api/recursos';
import type { Contagem, IndicadoresAuditoria, RegistroAuditoria } from '../api/tipos';
import { Botao } from '../components/Botao';
import { CampoBusca, Selecao } from '../components/Campo';
import { Carregando, FalhaAoCarregar } from '../components/Estados';
import { GraficoBarras, GraficoColunas } from '../components/Graficos';
import type { Serie } from '../components/Graficos';
import { Indicador } from '../components/Indicador';
import { Modal } from '../components/Modal';
import { Cartao, Detalhes, Etiqueta, Pagina } from '../components/Pagina';
import type { Tom } from '../components/Pagina';
import { SeletorPeriodo } from '../components/SeletorPeriodo';
import { ListaPaginada } from '../components/Tabela';
import type { Coluna } from '../components/Tabela';
import { formatarDataHora, formatarInteiro, plural } from '../utils/formato';
import { agruparDias } from '../utils/periodo';
import { opcoesDe, ROTULO_MODULO, ROTULO_OPERACAO, ROTULO_RESULTADO, rotular } from '../utils/rotulos';
import { pontosPorDia } from '../utils/series';
import { useDados } from '../utils/useDados';
import type { Dados } from '../utils/useDados';
import { useFiltros } from '../utils/useFiltros';
import { usePeriodo } from '../utils/usePeriodo';

const SERIES: Serie[] = [
  { rotulo: 'Sucesso', cor: 'azul' },
  { rotulo: 'Falha', cor: 'ambar' },
  { rotulo: 'Acesso negado', cor: 'vermelho' },
];
const TOM_RESULTADO: Record<string, Tom> = { SUCESSO: 'sucesso', FALHA: 'aviso', NEGADO: 'perigo' };
const valoresDe = ({ sucesso, falha, negado }: Contagem) => [sucesso, falha, negado];

export function AuditoriaPage() {
  const { filtros, pagina, filtrar, paginar, filtrado } = useFiltros(['usuario', 'operacao', 'modulo', 'resultado']);
  const { periodo, mudarPeriodo } = usePeriodo();
  const [aberto, setAberto] = useState<number>();

  const consulta = { ...filtros, ...periodo };
  const chave = JSON.stringify(consulta);
  const registros = useDados(`${chave}#${pagina}`, (sinal) => auditoria.listar({ ...consulta, pagina }, sinal));
  const indicadores = useDados(chave, (sinal) => auditoria.indicadores(consulta, sinal));

  return (
    <Pagina
      titulo="Auditoria"
      descricao="Histórico do que foi feito no sistema, por quem e de onde. Somente leitura."
      acoes={
        <Botao tipo="secundario" onClick={() => { registros.recarregar(); indicadores.recarregar(); }} ocupado={registros.carregando}>
          Atualizar
        </Botao>
      }
    >
      <div className="filtros">
        <SeletorPeriodo periodo={periodo} aoMudar={mudarPeriodo} />
        <CampoBusca rotulo="Usuário" placeholder="Login ou parte dele" valor={filtros.usuario} aoBuscar={(usuario) => filtrar({ usuario })} />
        <Selecao rotulo="Operação" value={filtros.operacao} opcoes={opcoesDe(ROTULO_OPERACAO, 'Todas')} onChange={(e) => filtrar({ operacao: e.target.value })} />
        <Selecao rotulo="Módulo" value={filtros.modulo} opcoes={opcoesDe(ROTULO_MODULO, 'Todos')} onChange={(e) => filtrar({ modulo: e.target.value })} />
        <Selecao rotulo="Resultado" value={filtros.resultado} opcoes={opcoesDe(ROTULO_RESULTADO, 'Todos')} onChange={(e) => filtrar({ resultado: e.target.value })} />
        {filtrado && (
          <Botao tipo="discreto" onClick={() => filtrar({ usuario: '', operacao: '', modulo: '', resultado: '' })}>Limpar filtros</Botao>
        )}
      </div>

      <Indicadores consulta={indicadores} />

      <Cartao titulo="Registros" descricao="Do mais recente para o mais antigo">
        <ListaPaginada
          legenda="Registros de auditoria"
          consulta={registros}
          aoPaginar={paginar}
          chave={({ id }) => id}
          colunas={colunas(setAberto)}
          vazio={{ titulo: 'Nenhum registro encontrado', texto: 'Amplie o período ou mude os filtros.' }}
        />
      </Cartao>
      {aberto !== undefined && <Registro id={aberto} aoFechar={() => setAberto(undefined)} />}
    </Pagina>
  );
}

function colunas(abrir: (id: number) => void): Coluna<RegistroAuditoria>[] {
  return [
    { titulo: 'Data e hora', celula: ({ dataHora }) => formatarDataHora(dataHora, true) },
    { titulo: 'Usuário', celula: ({ usuarioLogin }) => usuarioLogin ?? <span className="secundario">Não identificado</span> },
    { titulo: 'Operação', celula: ({ operacao }) => rotular(ROTULO_OPERACAO, operacao) },
    { titulo: 'Módulo e ação', celula: ({ modulo, acao }) => <span>{rotular(ROTULO_MODULO, modulo)}<small>{acao}</small></span> },
    { titulo: 'Resultado', celula: ({ resultado }) => <Resultado codigo={resultado} /> },
    { titulo: 'IP', celula: ({ ip }) => ip ?? <span className="secundario">Não disponível</span> },
    {
      titulo: 'Ações',
      acoes: true,
      celula: ({ id, dataHora }) => (
        <Botao tipo="discreto" pequeno aria-label={`Ver detalhes do registro de ${formatarDataHora(dataHora, true)}`} onClick={() => abrir(id)}>
          Detalhes
        </Botao>
      ),
    },
  ];
}

function Resultado({ codigo }: { codigo: string }) {
  return <Etiqueta tom={TOM_RESULTADO[codigo]}>{rotular(ROTULO_RESULTADO, codigo)}</Etiqueta>;
}

function Indicadores({ consulta }: { consulta: Dados<IndicadoresAuditoria> }) {
  const { dados, erro, carregando, recarregar } = consulta;
  if (erro) {
    return <Cartao><FalhaAoCarregar erro={erro} aoTentar={recarregar} /></Cartao>;
  }
  if (!dados) {
    return <Carregando />;
  }
  const { granularidade } = agruparDias(dados.porDia);
  return (
    <div className={carregando ? 'recarregando' : undefined} aria-busy={carregando}>
      <div className="indicadores">
        <Indicador rotulo="Registros" valor={formatarInteiro(dados.total.total)}>{formatarInteiro(dados.total.sucesso)} com sucesso</Indicador>
        <Indicador rotulo="Falhas" valor={formatarInteiro(dados.total.falha)}>{formatarInteiro(dados.loginsRecusados)} em tentativas de login</Indicador>
        <Indicador rotulo="Acessos negados" valor={formatarInteiro(dados.total.negado)}>Sem sessão ou sem permissão</Indicador>
        <Indicador rotulo="Usuários" valor={formatarInteiro(dados.usuarios)}>em {plural(dados.enderecosIp, 'endereço IP', 'endereços IP')}</Indicador>
      </div>
      <Cartao titulo="Registros ao longo do tempo" descricao={`Por ${granularidade}, conforme o resultado`}>
        <GraficoColunas
          descricao={`Registros de auditoria por ${granularidade}`}
          dimensao={granularidade === 'dia' ? 'Dia' : 'Período'}
          series={SERIES}
          pontos={pontosPorDia(dados.porDia, valoresDe)}
          vazio="Nenhum registro neste período"
        />
      </Cartao>
      <div className="colunas">
        <Cartao titulo="Por módulo">
          <GraficoBarras
            descricao="Registros por módulo"
            dimensao="Módulo"
            series={SERIES}
            pontos={dados.porModulo.map((contagem) => ponto(contagem, rotular(ROTULO_MODULO, contagem.chave)))}
            vazio="Nenhum registro neste período"
          />
        </Cartao>
        <Cartao titulo="Usuários com mais registros">
          <GraficoBarras
            descricao="Registros por usuário"
            dimensao="Usuário"
            series={SERIES}
            pontos={dados.porUsuario.map((contagem) => ponto(contagem, contagem.chave || 'Não identificado'))}
            vazio="Nenhum registro neste período"
          />
        </Cartao>
      </div>
    </div>
  );
}

function ponto(contagem: Contagem, rotulo: string) {
  return { chave: contagem.chave, rotulo, titulo: rotulo, valores: valoresDe(contagem) };
}

function Registro({ id, aoFechar }: { id: number; aoFechar: () => void }) {
  const { dados, erro, recarregar } = useDados(String(id), (sinal) => auditoria.consultar(id, sinal));
  return (
    <Modal titulo="Detalhes do registro" aoFechar={aoFechar} largo>
      {erro ? <FalhaAoCarregar erro={erro} aoTentar={recarregar} /> : !dados ? <Carregando /> : (
        <Detalhes
          itens={[
            ['Ação', dados.acao],
            ['Resultado', <Resultado key="r" codigo={dados.resultado} />],
            ['Data e hora', formatarDataHora(dados.dataHora, true)],
            ['Usuário', dados.usuarioLogin ?? 'Não identificado'],
            ['Operação', rotular(ROTULO_OPERACAO, dados.operacao)],
            ['Módulo', rotular(ROTULO_MODULO, dados.modulo)],
            ['Recurso', dados.recurso ?? dados.recursoId],
            ['Endereço IP', dados.ip ?? 'Não disponível'],
            ['Requisição', `${dados.metodo} ${dados.caminho}`],
            ['Código de resposta', dados.statusHttp],
            ['Registro nº', dados.id],
            ['Informações', dados.detalhes && <pre key="d">{dados.detalhes}</pre>],
          ]}
        />
      )}
    </Modal>
  );
}
