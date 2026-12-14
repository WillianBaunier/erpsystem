import { Link } from 'react-router-dom';
import { produtos } from '../api/recursos';
import { useSessao } from '../auth/SessaoContext';
import { Botao } from '../components/Botao';
import { CampoBusca, Selecao } from '../components/Campo';
import { Cartao, Etiqueta, Pagina } from '../components/Pagina';
import { ListaPaginada } from '../components/Tabela';
import { formatarInteiro, formatarMoeda, VAZIO } from '../utils/formato';
import { useDados } from '../utils/useDados';
import { useFiltros } from '../utils/useFiltros';

const SITUACOES = [
  { valor: '', rotulo: 'Todas' },
  { valor: 'true', rotulo: 'Ativos' },
  { valor: 'false', rotulo: 'Inativos' },
];

export function ProdutosPage() {
  const { pode } = useSessao();
  const { filtros, pagina, filtrar, paginar, filtrado } = useFiltros(['busca', 'categoria', 'ativo']);
  const consulta = useDados(JSON.stringify([filtros, pagina]), (sinal) => produtos.listar({ ...filtros, pagina }, sinal));
  const novo = pode('PRODUTOS:INCLUIR') && <Botao icone="mais" para="/produtos/novo">Novo produto</Botao>;
  return (
    <Pagina titulo="Produtos" acoes={novo}>
      <Cartao>
        <div className="filtros">
          <CampoBusca rotulo="Buscar" placeholder="Código ou descrição" valor={filtros.busca} aoBuscar={(busca) => filtrar({ busca })} />
          <CampoBusca rotulo="Categoria" placeholder="Nome da categoria" valor={filtros.categoria} aoBuscar={(categoria) => filtrar({ categoria })} />
          <Selecao rotulo="Situação" value={filtros.ativo} opcoes={SITUACOES} onChange={(e) => filtrar({ ativo: e.target.value })} />
        </div>
        <ListaPaginada
          legenda="Produtos"
          consulta={consulta}
          aoPaginar={paginar}
          chave={({ id }) => id}
          vazio={filtrado
            ? { titulo: 'Nenhum produto encontrado', texto: 'Mude a busca ou os filtros.' }
            : { titulo: 'Nenhum produto cadastrado', acoes: novo }}
          colunas={[
            { titulo: 'Código', celula: ({ codigo }) => codigo },
            { titulo: 'Descrição', celula: ({ id, descricao }) => <Link to={`/produtos/${id}`}>{descricao}</Link> },
            { titulo: 'Categoria', celula: ({ categoria }) => categoria ?? VAZIO },
            { titulo: 'Preço', numerica: true, celula: ({ preco }) => formatarMoeda(preco) },
            { titulo: 'Estoque', numerica: true, celula: ({ quantidade }) => formatarInteiro(quantidade) },
            {
              titulo: 'Situação',
              celula: ({ ativo, estoqueBaixo }) => (
                <span className="etiquetas">
                  <Etiqueta tom={ativo ? 'sucesso' : 'neutro'}>{ativo ? 'Ativo' : 'Inativo'}</Etiqueta>
                  {ativo && estoqueBaixo && <Etiqueta tom="aviso">Estoque baixo</Etiqueta>}
                </span>
              ),
            },
          ]}
        />
      </Cartao>
    </Pagina>
  );
}
