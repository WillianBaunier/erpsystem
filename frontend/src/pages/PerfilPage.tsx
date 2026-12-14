import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { perfis } from '../api/recursos';
import type { ModuloCatalogo, Perfil } from '../api/tipos';
import { useSessao, useUsuario } from '../auth/SessaoContext';
import { Botao } from '../components/Botao';
import { Campo } from '../components/Campo';
import { Alerta, Carregando, FalhaAoCarregar } from '../components/Estados';
import { MatrizPermissoes } from '../components/MatrizPermissoes';
import { Confirmacao } from '../components/Modal';
import { useNotificar } from '../components/Notificacoes';
import { Cartao, Pagina } from '../components/Pagina';
import { plural } from '../utils/formato';
import { useDados } from '../utils/useDados';
import { useFormulario } from '../utils/useFormulario';

const LISTA = { para: '/perfis', rotulo: 'Perfis e permissões' };

export function PerfilPage({ id }: { id?: number }) {
  const catalogo = useDados('catalogo', perfis.catalogo);
  const consulta = useDados(id ? String(id) : null, (sinal) => perfis.consultar(id!, sinal));
  const erro = catalogo.erro ?? consulta.erro;
  if (erro || !catalogo.dados || (id && !consulta.dados)) {
    return (
      <Pagina titulo={id ? 'Perfil' : 'Novo perfil'} voltar={LISTA}>
        <Cartao>
          {erro ? <FalhaAoCarregar erro={erro} aoTentar={() => { catalogo.recarregar(); consulta.recarregar(); }} /> : <Carregando />}
        </Cartao>
      </Pagina>
    );
  }
  return (
    <Formulario
      key={consulta.dados ? `${consulta.dados.id}-${consulta.dados.versao}` : 'novo'}
      perfil={consulta.dados}
      catalogo={catalogo.dados}
      aoSalvar={consulta.recarregar}
    />
  );
}

function Formulario({ perfil, catalogo, aoSalvar }: { perfil?: Perfil; catalogo: ModuloCatalogo[]; aoSalvar: () => void }) {
  const { pode, atualizar } = useSessao();
  const eu = useUsuario();
  const navegar = useNavigate();
  const notificar = useNotificar();
  const [excluindo, setExcluindo] = useState(false);
  const administrador = perfil?.nome === 'ADMINISTRADOR';
  const editavel = perfil ? pode('PERFIS:EDITAR') && perfil.gerenciavel && !administrador : true;

  const { valores, erros, erroGeral, enviando, mudar, submeter, campo } = useFormulario({
    inicial: { nome: perfil?.nome ?? '', descricao: perfil?.descricao ?? '', permissoes: perfil?.permissoes ?? [] },
    validar: ({ nome, permissoes }) => ({
      nome: nome.trim().length >= 3 ? undefined : 'Informe um nome com ao menos 3 caracteres',
      permissoes: permissoes.length > 0 ? undefined : 'Marque ao menos uma permissão',
    }),
    enviar: async ({ nome, descricao, permissoes }) => {
      const dados = { nome: nome.trim(), descricao: descricao.trim() || undefined, permissoes };
      if (perfil) {
        await perfis.editar(perfil.id, { ...dados, versao: perfil.versao });
        notificar.sucesso('Perfil atualizado.');
        aoSalvar();
        await atualizar().catch(() => undefined);
      } else {
        const criado = await perfis.cadastrar(dados);
        notificar.sucesso('Perfil cadastrado.');
        navegar(`/perfis/${criado.id}`, { replace: true });
      }
    },
  });

  return (
    <Pagina
      titulo={perfil?.nome ?? 'Novo perfil'}
      descricao={perfil && `${plural(perfil.totalUsuarios, 'usuário', 'usuários')} com este perfil`}
      voltar={LISTA}
      acoes={perfil && !perfil.sistema && perfil.gerenciavel && pode('PERFIS:EXCLUIR') && (
        <Botao tipo="perigo" icone="lixeira" onClick={() => setExcluindo(true)}>Excluir perfil</Botao>
      )}
    >
      {administrador && <Alerta tipo="info">Este perfil tem sempre acesso total e não pode ser alterado.</Alerta>}
      {perfil && !administrador && !perfil.gerenciavel && (
        <Alerta tipo="info">Este perfil tem permissões que você não possui. Por isso, você pode consultá-lo, mas não alterá-lo.</Alerta>
      )}
      <form onSubmit={submeter} noValidate>
        {erroGeral && <Alerta>{erroGeral}</Alerta>}
        <Cartao>
          <div className="formulario">
            <Campo
              rotulo="Nome" classe="c4" required maxLength={60} autoComplete="off" readOnly={!editavel || perfil?.sistema}
              dica={editavel && perfil?.sistema ? 'Perfil do sistema: o nome não muda.' : undefined} {...campo('nome')}
            />
            <Campo rotulo="Descrição" classe="c8" maxLength={200} autoComplete="off" readOnly={!editavel} {...campo('descricao')} />
          </div>
        </Cartao>
        <Cartao titulo="Permissões" descricao={editavel ? 'Marcar incluir, editar ou excluir também libera a visualização do módulo.' : undefined}>
          {erros.permissoes && <Alerta>{erros.permissoes}</Alerta>}
          <MatrizPermissoes
            catalogo={catalogo}
            marcadas={valores.permissoes}
            concediveis={eu.permissoes}
            aoMudar={editavel ? (permissoes) => mudar('permissoes', permissoes) : undefined}
          />
        </Cartao>
        {editavel && (
          <div className="formulario-acoes">
            <Botao tipo="secundario" para="/perfis">Cancelar</Botao>
            <Botao submete ocupado={enviando}>{perfil ? 'Salvar alterações' : 'Cadastrar perfil'}</Botao>
          </div>
        )}
      </form>
      {perfil && excluindo && (
        <Confirmacao
          titulo="Excluir perfil"
          acao="Excluir"
          perigo
          aoFechar={() => setExcluindo(false)}
          aoConfirmar={async () => {
            await perfis.excluir(perfil.id);
            notificar.sucesso('Perfil excluído.');
            navegar('/perfis', { replace: true });
          }}
        >
          <p>O perfil <strong>{perfil.nome}</strong> será excluído definitivamente. Só é possível excluir perfis sem usuários.</p>
        </Confirmacao>
      )}
    </Pagina>
  );
}
