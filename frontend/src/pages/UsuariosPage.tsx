import { Link } from 'react-router-dom';
import { perfis, usuarios } from '../api/recursos';
import { useSessao } from '../auth/SessaoContext';
import { Botao } from '../components/Botao';
import { CampoBusca, Selecao } from '../components/Campo';
import { Cartao, Etiqueta, Pagina } from '../components/Pagina';
import { ListaPaginada } from '../components/Tabela';
import { formatarData } from '../utils/formato';
import { useDados } from '../utils/useDados';
import { useFiltros } from '../utils/useFiltros';

const SITUACOES = [
  { valor: '', rotulo: 'Todas' },
  { valor: 'true', rotulo: 'Ativos' },
  { valor: 'false', rotulo: 'Inativos' },
];

export function UsuariosPage() {
  const { pode } = useSessao();
  const { filtros, pagina, filtrar, paginar, filtrado } = useFiltros(['busca', 'ativo', 'perfilId']);
  const consulta = useDados(JSON.stringify([filtros, pagina]), (sinal) => usuarios.listar({ ...filtros, pagina }, sinal));
  const listaPerfis = useDados('perfis', perfis.listar).dados ?? [];
  const novo = pode('USUARIOS:INCLUIR') && <Botao icone="mais" para="/usuarios/novo">Novo usuário</Botao>;

  return (
    <Pagina titulo="Usuários" descricao="Pessoas com acesso ao sistema e os perfis de cada uma." acoes={novo}>
      <Cartao>
        <div className="filtros">
          <CampoBusca rotulo="Buscar" placeholder="Nome ou login" valor={filtros.busca} aoBuscar={(busca) => filtrar({ busca })} />
          <Selecao rotulo="Situação" value={filtros.ativo} opcoes={SITUACOES} onChange={(e) => filtrar({ ativo: e.target.value })} />
          <Selecao
            rotulo="Perfil"
            value={filtros.perfilId}
            opcoes={[{ valor: '', rotulo: 'Todos' }, ...listaPerfis.map(({ id, nome }) => ({ valor: String(id), rotulo: nome }))]}
            onChange={(e) => filtrar({ perfilId: e.target.value })}
          />
        </div>
        <ListaPaginada
          legenda="Usuários"
          consulta={consulta}
          aoPaginar={paginar}
          chave={({ id }) => id}
          vazio={filtrado ? { titulo: 'Nenhum usuário encontrado', texto: 'Mude a busca ou os filtros.' } : { titulo: 'Nenhum usuário cadastrado' }}
          colunas={[
            { titulo: 'Nome', celula: ({ id, nome }) => <Link to={`/usuarios/${id}`}>{nome}</Link> },
            { titulo: 'Login', celula: ({ login }) => login },
            {
              titulo: 'Perfis',
              celula: ({ perfis: dele }) =>
                dele.length === 0 ? <span className="secundario">Nenhum</span> : (
                  <span className="etiquetas">{dele.map(({ id, nome }) => <Etiqueta key={id}>{nome}</Etiqueta>)}</span>
                ),
            },
            { titulo: 'Situação', celula: ({ ativo }) => <Etiqueta tom={ativo ? 'sucesso' : 'neutro'}>{ativo ? 'Ativo' : 'Inativo'}</Etiqueta> },
            { titulo: 'Cadastro', celula: ({ dataCadastro }) => formatarData(dataCadastro) },
          ]}
        />
      </Cartao>
    </Pagina>
  );
}
