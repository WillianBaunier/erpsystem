import { Link } from 'react-router-dom';
import { clientes } from '../api/recursos';
import { useSessao } from '../auth/SessaoContext';
import { Botao } from '../components/Botao';
import { CampoBusca, Selecao } from '../components/Campo';
import { Cartao, Etiqueta, Pagina } from '../components/Pagina';
import { ListaPaginada } from '../components/Tabela';
import { formatarDocumento, VAZIO } from '../utils/formato';
import { useDados } from '../utils/useDados';
import { useFiltros } from '../utils/useFiltros';

const SITUACOES = [
  { valor: '', rotulo: 'Todas' },
  { valor: 'ATIVO', rotulo: 'Ativos' },
  { valor: 'INATIVO', rotulo: 'Inativos' },
];

export function ClientesPage() {
  const { pode } = useSessao();
  const { filtros, pagina, filtrar, paginar, filtrado } = useFiltros(['busca', 'status']);
  const consulta = useDados(JSON.stringify([filtros, pagina]), (sinal) => clientes.listar({ ...filtros, pagina }, sinal));
  const novo = pode('CLIENTES:INCLUIR') && <Botao icone="mais" para="/clientes/novo">Novo cliente</Botao>;
  return (
    <Pagina titulo="Clientes" acoes={novo}>
      <Cartao>
        <div className="filtros">
          <CampoBusca rotulo="Buscar" placeholder="Nome, CPF/CNPJ ou e-mail" valor={filtros.busca} aoBuscar={(busca) => filtrar({ busca })} />
          <Selecao rotulo="Situação" value={filtros.status} opcoes={SITUACOES} onChange={(e) => filtrar({ status: e.target.value })} />
        </div>
        <ListaPaginada
          legenda="Clientes"
          consulta={consulta}
          aoPaginar={paginar}
          chave={({ id }) => id}
          vazio={filtrado
            ? { titulo: 'Nenhum cliente encontrado', texto: 'Mude a busca ou os filtros.' }
            : { titulo: 'Nenhum cliente cadastrado', texto: 'Cadastre o primeiro cliente para registrar pedidos.', acoes: novo }}
          colunas={[
            { titulo: 'Nome', celula: ({ id, nome }) => <Link to={`/clientes/${id}`}>{nome}</Link> },
            { titulo: 'CPF/CNPJ', celula: ({ cpfCnpj }) => formatarDocumento(cpfCnpj) },
            { titulo: 'Contato', celula: ({ email, telefone }) => <span>{email}{telefone && <small>{telefone}</small>}</span> },
            { titulo: 'Cidade', celula: ({ cidade, estado }) => [cidade, estado].filter(Boolean).join(' / ') || VAZIO },
            { titulo: 'Situação', celula: ({ status }) => <Etiqueta tom={status === 'ATIVO' ? 'sucesso' : 'neutro'}>{status === 'ATIVO' ? 'Ativo' : 'Inativo'}</Etiqueta> },
          ]}
        />
      </Cartao>
    </Pagina>
  );
}
