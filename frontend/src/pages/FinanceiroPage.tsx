import { useState } from 'react';
import { Link } from 'react-router-dom';
import { financeiro } from '../api/recursos';
import type { Lancamento, StatusFinanceiro } from '../api/tipos';
import { useSessao } from '../auth/SessaoContext';
import { Abas } from '../components/Abas';
import { Botao } from '../components/Botao';
import { Campo, CampoValor, Selecao } from '../components/Campo';
import { Alerta } from '../components/Estados';
import { Confirmacao, Modal } from '../components/Modal';
import { useNotificar } from '../components/Notificacoes';
import { Cartao, Etiqueta, Pagina } from '../components/Pagina';
import type { Tom } from '../components/Pagina';
import { ListaPaginada } from '../components/Tabela';
import type { Coluna } from '../components/Tabela';
import { formatarData, formatarMoeda, VAZIO } from '../utils/formato';
import { lerDecimal } from '../utils/numero';
import { opcoesDe } from '../utils/rotulos';
import { useDados } from '../utils/useDados';
import { useFiltros } from '../utils/useFiltros';
import { useFormulario } from '../utils/useFormulario';

const ROTULO_STATUS: Record<StatusFinanceiro, string> = { PENDENTE: 'Pendente', ATRASADO: 'Atrasado', PAGO: 'Pago', CANCELADO: 'Cancelado' };
const TOM_STATUS: Record<StatusFinanceiro, Tom> = { PENDENTE: 'info', ATRASADO: 'perigo', PAGO: 'sucesso', CANCELADO: 'neutro' };

export function FinanceiroPage() {
  const { filtros } = useFiltros(['aba']);
  const tipo = filtros.aba === 'pagar' ? 'pagar' : 'receber';
  // a chave impede que as linhas de uma aba aparecam na outra enquanto ela carrega
  return <Contas key={tipo} tipo={tipo} />;
}

function Contas({ tipo }: { tipo: 'receber' | 'pagar' }) {
  const { pode } = useSessao();
  const notificar = useNotificar();
  const { filtros, pagina, filtrar, paginar } = useFiltros(['aba', 'status']);
  const receber = tipo === 'receber';
  const consulta = useDados(`${tipo}#${filtros.status}#${pagina}`, (sinal) =>
    financeiro.listar(tipo, { status: filtros.status, pagina }, sinal),
  );
  const [cadastrando, setCadastrando] = useState(false);
  const [baixando, setBaixando] = useState<Lancamento>();

  const colunas: Coluna<Lancamento>[] = [
    receber
      ? {
          titulo: 'Cliente',
          celula: ({ clienteNome, pedidoNumero }) => (
            <span>
              {clienteNome ?? VAZIO}
              {pedidoNumero && (
                <small>
                  {pode('PEDIDOS:VISUALIZAR') ? <Link to={`/pedidos/${pedidoNumero}`}>Pedido {pedidoNumero}</Link> : `Pedido ${pedidoNumero}`}
                </small>
              )}
            </span>
          ),
        }
      : { titulo: 'Fornecedor', celula: ({ fornecedor }) => fornecedor ?? VAZIO },
    { titulo: 'Vencimento', celula: ({ vencimento }) => formatarData(vencimento) },
    { titulo: receber ? 'Recebido em' : 'Pago em', celula: ({ dataPagamento }) => formatarData(dataPagamento) },
    { titulo: 'Valor', numerica: true, celula: ({ valor }) => formatarMoeda(valor) },
    {
      titulo: 'Situação',
      celula: ({ status }) => (
        <Etiqueta tom={TOM_STATUS[status]}>{receber && status === 'PAGO' ? 'Recebido' : ROTULO_STATUS[status]}</Etiqueta>
      ),
    },
  ];
  if (pode('FINANCEIRO:EDITAR')) {
    colunas.push({
      titulo: 'Ações',
      acoes: true,
      celula: (lancamento) =>
        (lancamento.status === 'PENDENTE' || lancamento.status === 'ATRASADO') && (
          <Botao
            tipo="discreto"
            pequeno
            aria-label={`${receber ? 'Registrar recebimento' : 'Registrar pagamento'} de ${formatarMoeda(lancamento.valor)}, ${nomeDe(lancamento)}`}
            onClick={() => setBaixando(lancamento)}
          >
            {receber ? 'Receber' : 'Pagar'}
          </Botao>
        ),
    });
  }

  return (
    <Pagina
      titulo="Financeiro"
      acoes={pode('FINANCEIRO:INCLUIR') && <Botao icone="mais" onClick={() => setCadastrando(true)}>Nova conta a pagar</Botao>}
    >
      <Abas
        rotulo="Tipo de conta"
        atual={tipo}
        abas={[{ valor: 'receber', rotulo: 'Contas a receber' }, { valor: 'pagar', rotulo: 'Contas a pagar' }]}
      />
      <Cartao>
        <div className="filtros">
          <Selecao rotulo="Situação" value={filtros.status} opcoes={opcoesDe(ROTULO_STATUS, 'Todas')} onChange={(e) => filtrar({ status: e.target.value })} />
        </div>
        <ListaPaginada
          legenda={receber ? 'Contas a receber' : 'Contas a pagar'}
          consulta={consulta}
          aoPaginar={paginar}
          chave={({ id }) => id}
          colunas={colunas}
          vazio={{
            titulo: 'Nenhuma conta encontrada',
            texto: filtros.status
              ? 'Mude o filtro de situação.'
              : receber ? 'As contas a receber surgem quando um pedido é finalizado.' : undefined,
          }}
        />
      </Cartao>

      {baixando && (
        <Confirmacao
          titulo={receber ? 'Registrar recebimento' : 'Registrar pagamento'}
          acao="Registrar"
          aoFechar={() => setBaixando(undefined)}
          aoConfirmar={async () => {
            await financeiro.baixar(baixando.id);
            setBaixando(undefined);
            notificar.sucesso(receber ? 'Recebimento registrado.' : 'Pagamento registrado.');
            consulta.recarregar();
          }}
        >
          <p>
            <strong>{formatarMoeda(baixando.valor)}</strong> {receber ? 'de' : 'para'} <strong>{nomeDe(baixando)}</strong>, com
            vencimento em {formatarData(baixando.vencimento)}. Esta ação não pode ser desfeita.
          </p>
        </Confirmacao>
      )}
      {cadastrando && (
        <NovaContaPagar
          aoFechar={() => setCadastrando(false)}
          aoConcluir={() => {
            setCadastrando(false);
            notificar.sucesso('Conta a pagar cadastrada.');
            filtrar({ aba: 'pagar', status: '' });
            consulta.recarregar();
          }}
        />
      )}
    </Pagina>
  );
}

function nomeDe({ clienteNome, fornecedor }: Lancamento): string {
  return clienteNome ?? fornecedor ?? 'sem identificação';
}

function NovaContaPagar({ aoFechar, aoConcluir }: { aoFechar: () => void; aoConcluir: () => void }) {
  const { campo, mudar, submeter, erroGeral, enviando } = useFormulario({
    inicial: { fornecedor: '', valor: '', vencimento: '' },
    validar: ({ fornecedor, valor, vencimento }) => ({
      fornecedor: fornecedor.trim() ? undefined : 'Informe o fornecedor',
      valor: (lerDecimal(valor) ?? 0) > 0 ? undefined : 'Informe um valor maior que zero, como 1.234,56',
      vencimento: /^\d{4}-\d{2}-\d{2}$/.test(vencimento) ? undefined : 'Informe uma data válida',
    }),
    enviar: async ({ fornecedor, valor, vencimento }) => {
      await financeiro.cadastrarContaPagar({ fornecedor: fornecedor.trim(), valor: lerDecimal(valor)!, vencimento });
      aoConcluir();
    },
  });
  return (
    <Modal titulo="Nova conta a pagar" aoFechar={aoFechar}>
      <form className="formulario" onSubmit={submeter} noValidate>
        {erroGeral && <Alerta>{erroGeral}</Alerta>}
        <Campo rotulo="Fornecedor" required maxLength={150} autoComplete="off" {...campo('fornecedor')} />
        <CampoValor rotulo="Valor (R$)" classe="c6" required {...campo('valor')} aoMudar={(texto) => mudar('valor', texto)} />
        <Campo rotulo="Vencimento" classe="c6" type="date" required {...campo('vencimento')} />
        <div className="formulario-acoes">
          <Botao tipo="secundario" onClick={aoFechar}>Voltar</Botao>
          <Botao submete ocupado={enviando}>Cadastrar conta</Botao>
        </div>
      </form>
    </Modal>
  );
}
