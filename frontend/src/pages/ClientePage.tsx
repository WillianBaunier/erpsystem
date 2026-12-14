import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { clientes } from '../api/recursos';
import type { Cliente } from '../api/tipos';
import { useSessao } from '../auth/SessaoContext';
import { Botao } from '../components/Botao';
import { Campo, Selecao } from '../components/Campo';
import { Alerta, AlertaConflito, Carregando, FalhaAoCarregar, Mensagem } from '../components/Estados';
import { Confirmacao } from '../components/Modal';
import { useNotificar } from '../components/Notificacoes';
import { Cartao, Detalhes, Etiqueta, Pagina } from '../components/Pagina';
import { Tabela } from '../components/Tabela';
import { formatarDataHora, formatarDocumento } from '../utils/formato';
import { useDados } from '../utils/useDados';
import { useEdicao } from '../utils/useEdicao';
import { useFormulario } from '../utils/useFormulario';

const LISTA = { para: '/clientes', rotulo: 'Clientes' };
const ESTADOS = 'AC AL AM AP BA CE DF ES GO MA MG MS MT PA PB PE PI PR RJ RN RO RR RS SC SE SP TO'.split(' ');
const OPERACAO_HISTORICO: Record<string, string> = {
  CADASTRO: 'Cadastro',
  ALTERACAO: 'Alteração',
  EXCLUSAO_LOGICA: 'Inativação',
  REATIVACAO: 'Reativação',
};

export function ClientePage({ id }: { id?: number }) {
  const { pode } = useSessao();
  const notificar = useNotificar();
  const [inativando, setInativando] = useState(false);
  const [recargas, setRecargas] = useState(0);
  const consulta = useDados(id ? String(id) : null, (sinal) => clientes.consultar(id!, sinal));
  const { dados: cliente, erro, recarregar, substituir } = consulta;

  if (id && !cliente) {
    return (
      <Pagina titulo="Cliente" voltar={LISTA}>
        <Cartao>{erro ? <FalhaAoCarregar erro={erro} aoTentar={recarregar} /> : <Carregando />}</Cartao>
      </Pagina>
    );
  }
  const ativo = cliente?.status === 'ATIVO';
  return (
    <Pagina
      titulo={cliente?.nome ?? 'Novo cliente'}
      voltar={LISTA}
      acoes={cliente && ativo && (
        <>
          {pode('PEDIDOS:INCLUIR') && <Botao tipo="secundario" icone="pedidos" para={`/pedidos/novo?cliente=${cliente.id}`}>Novo pedido</Botao>}
          {pode('CLIENTES:EXCLUIR') && <Botao tipo="perigo" onClick={() => setInativando(true)}>Inativar</Botao>}
        </>
      )}
    >
      {cliente && (
        <Cartao>
          <Detalhes
            itens={[
              ['Situação', <Etiqueta key="s" tom={ativo ? 'sucesso' : 'neutro'}>{ativo ? 'Ativo' : 'Inativo'}</Etiqueta>],
              ['CPF/CNPJ', formatarDocumento(cliente.cpfCnpj)],
              ['Cadastrado em', formatarDataHora(cliente.dataCadastro)],
            ]}
          />
        </Cartao>
      )}
      <Formulario
        key={recargas}
        cliente={cliente}
        aoSalvar={substituir}
        aoDescartar={(atual) => { substituir(atual); setRecargas((n) => n + 1); }}
      />
      {cliente && pode('AUDITORIA:VISUALIZAR') && <Historico id={cliente.id} versao={JSON.stringify(cliente)} />}
      {cliente && inativando && (
        <Confirmacao
          titulo="Inativar cliente"
          acao="Inativar"
          perigo
          aoFechar={() => setInativando(false)}
          aoConfirmar={async () => {
            await clientes.inativar(cliente.id);
            setInativando(false);
            notificar.sucesso('Cliente inativado.');
            recarregar();
          }}
        >
          <p><strong>{cliente.nome}</strong> não poderá mais fazer pedidos. O cadastro e o histórico são mantidos, mas o sistema não oferece reativação.</p>
        </Confirmacao>
      )}
    </Pagina>
  );
}

interface PropsFormulario {
  cliente?: Cliente;
  aoSalvar: (cliente: Cliente) => void;
  /** Troca o que foi digitado pelos dados atuais do servidor. */
  aoDescartar: (atual: Cliente) => void;
}

function Formulario({ cliente, aoSalvar, aoDescartar }: PropsFormulario) {
  const { pode } = useSessao();
  const navegar = useNavigate();
  const notificar = useNotificar();
  const editavel = pode(cliente ? 'CLIENTES:EDITAR' : 'CLIENTES:INCLUIR');
  const { base, conflito, salvar } = useEdicao(cliente, () => clientes.consultar(cliente!.id));

  const { campo, submeter, erroGeral, enviando } = useFormulario({
    inicial: {
      nome: cliente?.nome ?? '',
      cpfCnpj: cliente ? formatarDocumento(cliente.cpfCnpj) : '',
      email: cliente?.email ?? '',
      telefone: cliente?.telefone ?? '',
      cep: cliente?.cep ?? '',
      endereco: cliente?.endereco ?? '',
      cidade: cliente?.cidade ?? '',
      estado: cliente?.estado ?? '',
    },
    validar: ({ nome, cpfCnpj, email, cep }) => ({
      nome: nome.trim() ? undefined : 'Informe o nome',
      cpfCnpj: /^(\d{11}|\d{14})$/.test(somenteDigitos(cpfCnpj)) ? undefined : 'Informe os 11 dígitos do CPF ou os 14 do CNPJ',
      email: /^[^\s@]+@[^\s@]+$/.test(email.trim()) ? undefined : 'Informe um e-mail válido',
      cep: !cep.trim() || /^\d{5}-?\d{3}$/.test(cep.trim()) ? undefined : 'Use o formato 00000-000',
    }),
    enviar: async (valores) => {
      // campos opcionais vazios nao sao enviados
      const opcional = (texto: string) => texto.trim() || undefined;
      const dados = {
        nome: valores.nome.trim(),
        cpfCnpj: somenteDigitos(valores.cpfCnpj),
        email: valores.email.trim(),
        telefone: opcional(valores.telefone),
        cep: opcional(valores.cep),
        endereco: opcional(valores.endereco),
        cidade: opcional(valores.cidade),
        estado: opcional(valores.estado),
      };
      if (cliente && base) {
        // inativar nesta tela muda a versao, mas nao os dados do formulario: nao e conflito
        const { versao } = mesmosDados(cliente, base) ? cliente : base;
        const salvo = await salvar(versao, () => clientes.editar(cliente.id, { ...dados, versao }));
        notificar.sucesso('Cliente atualizado.');
        aoSalvar(salvo);
      } else {
        const criado = await clientes.cadastrar(dados);
        notificar.sucesso('Cliente cadastrado.');
        navegar(`/clientes/${criado.id}`, { replace: true });
      }
    },
  });
  const leitura = { readOnly: !editavel, autoComplete: 'off' };

  return (
    <form onSubmit={submeter} noValidate>
      <Cartao titulo="Dados cadastrais">
        <div className="formulario">
          {erroGeral && (conflito ? <AlertaConflito aoCarregar={() => aoDescartar(conflito)} /> : <Alerta>{erroGeral}</Alerta>)}
          <Campo rotulo="Nome ou razão social" classe="c8" required maxLength={150} {...leitura} {...campo('nome')} />
          <Campo rotulo="CPF ou CNPJ" classe="c4" required maxLength={18} inputMode="numeric" {...leitura} {...campo('cpfCnpj')} />
          <Campo rotulo="E-mail" classe="c8" type="email" required maxLength={150} {...leitura} {...campo('email')} />
          <Campo rotulo="Telefone" classe="c4" type="tel" maxLength={20} {...leitura} {...campo('telefone')} />
          <Campo rotulo="CEP" classe="c4" maxLength={9} inputMode="numeric" placeholder="00000-000" {...leitura} {...campo('cep')} />
          <Campo rotulo="Endereço" classe="c8" maxLength={200} {...leitura} {...campo('endereco')} />
          <Campo rotulo="Cidade" classe="c8" maxLength={100} {...leitura} {...campo('cidade')} />
          <Selecao
            rotulo="Estado" classe="c4" disabled={!editavel}
            opcoes={[{ valor: '', rotulo: 'Não informado' }, ...listarEstados(cliente?.estado)]}
            {...campo('estado')}
          />
          {editavel && (
            <div className="formulario-acoes">
              <Botao tipo="secundario" para="/clientes">Cancelar</Botao>
              <Botao submete ocupado={enviando}>{cliente ? 'Salvar alterações' : 'Cadastrar cliente'}</Botao>
            </div>
          )}
        </div>
      </Cartao>
    </form>
  );
}

/** A API aceita qualquer sigla de 2 letras: uma ja gravada fora da lista e mantida como opcao. */
function listarEstados(atual?: string) {
  const siglas = atual && !ESTADOS.includes(atual) ? [atual, ...ESTADOS] : ESTADOS;
  return siglas.map((sigla) => ({ valor: sigla, rotulo: sigla }));
}

function mesmosDados(um: Cliente, outro: Cliente): boolean {
  const cadastro = ({ nome, cpfCnpj, email, telefone, cep, endereco, cidade, estado }: Cliente) =>
    JSON.stringify([nome, cpfCnpj, email, telefone, cep, endereco, cidade, estado]);
  return cadastro(um) === cadastro(outro);
}

function somenteDigitos(texto: string): string {
  return texto.replace(/[\s./-]/g, '');
}

function Historico({ id, versao }: { id: number; versao: string }) {
  const { dados, erro, recarregar } = useDados(versao, (sinal) => clientes.historico(id, sinal));
  return (
    <Cartao titulo="Histórico de alterações">
      {erro ? <FalhaAoCarregar erro={erro} aoTentar={recarregar} /> : !dados ? <Carregando /> : dados.length === 0 ? (
        <Mensagem titulo="Nenhuma alteração registrada" />
      ) : (
        <Tabela
          legenda="Histórico de alterações do cliente"
          linhas={dados}
          chave={(registro) => registro.id}
          colunas={[
            { titulo: 'Data e hora', celula: ({ dataHora }) => formatarDataHora(dataHora) },
            { titulo: 'Responsável', celula: ({ usuarioResponsavel }) => usuarioResponsavel },
            { titulo: 'Operação', celula: ({ operacao }) => OPERACAO_HISTORICO[operacao] ?? operacao },
            { titulo: 'Detalhes', celula: ({ detalhes }) => <span className="pequeno">{detalhes}</span> },
          ]}
        />
      )}
    </Cartao>
  );
}
