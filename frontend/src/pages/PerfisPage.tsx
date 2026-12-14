import { Link } from 'react-router-dom';
import { perfis } from '../api/recursos';
import { useSessao } from '../auth/SessaoContext';
import { Botao } from '../components/Botao';
import { Carregando, FalhaAoCarregar } from '../components/Estados';
import { Cartao, Etiqueta, Pagina } from '../components/Pagina';
import { Tabela } from '../components/Tabela';
import { formatarInteiro } from '../utils/formato';
import { ROTULO_MODULO, rotular } from '../utils/rotulos';
import { useDados } from '../utils/useDados';

export function PerfisPage() {
  const { pode } = useSessao();
  const { dados, erro, recarregar } = useDados('perfis', perfis.listar);
  return (
    <Pagina
      titulo="Perfis e permissões"
      descricao="Cada perfil reúne o que se pode visualizar, incluir, editar e excluir. As mudanças valem na hora para todos os usuários do perfil."
      acoes={pode('PERFIS:INCLUIR') && <Botao icone="mais" para="/perfis/novo">Novo perfil</Botao>}
    >
      <Cartao>
        {erro ? <FalhaAoCarregar erro={erro} aoTentar={recarregar} /> : !dados ? <Carregando /> : (
          <Tabela
            legenda="Perfis"
            linhas={dados}
            chave={({ id }) => id}
            colunas={[
              {
                titulo: 'Perfil',
                celula: ({ id, nome, descricao }) => <span><Link to={`/perfis/${id}`}><strong>{nome}</strong></Link>{descricao && <small>{descricao}</small>}</span>,
              },
              { titulo: 'Módulos', celula: ({ permissoes }) => resumirModulos(permissoes) },
              { titulo: 'Permissões', numerica: true, celula: ({ permissoes }) => formatarInteiro(permissoes.length) },
              { titulo: 'Usuários', numerica: true, celula: ({ totalUsuarios }) => formatarInteiro(totalUsuarios) },
              { titulo: 'Tipo', celula: ({ sistema }) => <Etiqueta tom={sistema ? 'info' : 'neutro'}>{sistema ? 'Do sistema' : 'Personalizado'}</Etiqueta> },
            ]}
          />
        )}
      </Cartao>
    </Pagina>
  );
}

function resumirModulos(permissoes: string[]): string {
  const modulos = [...new Set(permissoes.map((permissao) => permissao.split(':')[0]!))];
  if (modulos.length === 0) {
    return 'Nenhum';
  }
  if (modulos.length === Object.keys(ROTULO_MODULO).length - 1) {
    return 'Todos';
  }
  return modulos.map((modulo) => rotular(ROTULO_MODULO, modulo)).join(', ');
}
