import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { perfis as apiPerfis, usuarios } from '../api/recursos';
import type { ModuloCatalogo, Perfil, Usuario } from '../api/tipos';
import { useSessao, useUsuario } from '../auth/SessaoContext';
import { Botao } from '../components/Botao';
import { Campo } from '../components/Campo';
import { Alerta, Carregando, FalhaAoCarregar } from '../components/Estados';
import { MatrizPermissoes } from '../components/MatrizPermissoes';
import { Confirmacao, Modal } from '../components/Modal';
import { useNotificar } from '../components/Notificacoes';
import { Cartao, Detalhes, Etiqueta, Pagina } from '../components/Pagina';
import { formatarData, formatarDataHora } from '../utils/formato';
import { DICA_SENHA, validarSenha } from '../utils/senha';
import { useDados } from '../utils/useDados';
import { useFormulario } from '../utils/useFormulario';

const LISTA = { para: '/usuarios', rotulo: 'Usuários' };

/** Cadastro, consulta e edicao. Sem permissao ou alcance para editar, mostra somente leitura. */
export function UsuarioPage({ id }: { id?: number }) {
  const apoio = useDados('apoio', async (sinal) => {
    const [perfis, catalogo] = await Promise.all([apiPerfis.listar(sinal), apiPerfis.catalogo(sinal)]);
    return { perfis, catalogo };
  });
  const consulta = useDados(id ? String(id) : null, (sinal) => usuarios.consultar(id!, sinal));
  const erro = apoio.erro ?? consulta.erro;

  if (erro || !apoio.dados || (id && !consulta.dados)) {
    return (
      <Pagina titulo={id ? 'Usuário' : 'Novo usuário'} voltar={LISTA}>
        <Cartao>
          {erro ? (
            <FalhaAoCarregar erro={erro} aoTentar={() => { apoio.recarregar(); consulta.recarregar(); }} />
          ) : <Carregando />}
        </Cartao>
      </Pagina>
    );
  }
  return (
    <Formulario
      key={consulta.dados ? `${consulta.dados.id}-${consulta.dados.versao}` : 'novo'}
      usuario={consulta.dados}
      {...apoio.dados}
      aoMudar={consulta.recarregar}
    />
  );
}

interface PropsFormulario {
  usuario?: Usuario;
  perfis: Perfil[];
  catalogo: ModuloCatalogo[];
  aoMudar: () => void;
}

function Formulario({ usuario, perfis, catalogo, aoMudar }: PropsFormulario) {
  const { pode, atualizar } = useSessao();
  const eu = useUsuario();
  const navegar = useNavigate();
  const notificar = useNotificar();
  const [dialogo, setDialogo] = useState<'desativar' | 'reativar' | 'senha'>();
  const proprio = usuario?.id === eu.id;
  const gerenciavel = !usuario || usuario.gerenciavel === true;
  const editavel = usuario ? pode('USUARIOS:EDITAR') && gerenciavel : true;
  const podeMudarAcesso = editavel && !proprio;

  const formulario = useFormulario({
    inicial: {
      nome: usuario?.nome ?? '',
      login: usuario?.login ?? '',
      senha: '',
      confirmacao: '',
      perfis: usuario?.perfis.map(({ id }) => id) ?? [],
      permissoes: usuario?.permissoesDiretas ?? [],
    },
    validar: ({ nome, login, senha, confirmacao }) => ({
      nome: nome.trim() ? undefined : 'Informe o nome',
      ...(!usuario && {
        login: /^[A-Za-z0-9._@-]{3,60}$/.test(login.trim())
          ? undefined
          : 'De 3 a 60 caracteres: letras sem acento, números, ponto, hífen, sublinhado ou @',
        senha: validarSenha(senha, login.trim()),
        confirmacao: senha === confirmacao ? undefined : 'As senhas são diferentes',
      }),
    }),
    enviar: async ({ nome, login, senha, perfis: escolhidos, permissoes }) => {
      const dados = { nome: nome.trim(), perfis: escolhidos, permissoes };
      if (usuario) {
        await usuarios.editar(usuario.id, { ...dados, versao: usuario.versao });
        notificar.sucesso('Usuário atualizado.');
        aoMudar();
        if (proprio) {
          await atualizar().catch(() => undefined);
        }
      } else {
        const criado = await usuarios.cadastrar({ ...dados, login: login.trim(), senha });
        notificar.sucesso('Usuário cadastrado.');
        navegar(`/usuarios/${criado.id}`, { replace: true });
      }
    },
  });
  const { valores, mudar, campo } = formulario;
  const herdadas = perfis.filter(({ id }) => valores.perfis.includes(id)).flatMap(({ permissoes }) => permissoes);

  const concluir = (texto: string) => {
    setDialogo(undefined);
    notificar.sucesso(texto);
    aoMudar();
  };

  return (
    <Pagina
      titulo={usuario?.nome ?? 'Novo usuário'}
      voltar={LISTA}
      acoes={usuario && gerenciavel && !proprio && (
        <>
          {pode('USUARIOS:EDITAR') && usuario.ativo && (
            <Botao tipo="secundario" icone="chave" onClick={() => setDialogo('senha')}>Redefinir senha</Botao>
          )}
          {usuario.ativo && pode('USUARIOS:EXCLUIR') && <Botao tipo="perigo" onClick={() => setDialogo('desativar')}>Desativar</Botao>}
          {!usuario.ativo && pode('USUARIOS:EDITAR') && <Botao onClick={() => setDialogo('reativar')}>Reativar</Botao>}
        </>
      )}
    >
      {usuario && (
        <Cartao>
          <Detalhes
            itens={[
              ['Login', usuario.login],
              ['Situação', <Etiqueta key="s" tom={usuario.ativo ? 'sucesso' : 'neutro'}>{usuario.ativo ? 'Ativo' : 'Inativo'}</Etiqueta>],
              ['Cadastrado em', usuario.dataCadastro ? formatarData(usuario.dataCadastro) : 'Não registrado'],
              ['Último acesso', usuario.ultimoAcesso ? formatarDataHora(usuario.ultimoAcesso) : 'Sem acesso registrado'],
            ]}
          />
        </Cartao>
      )}
      {usuario && !gerenciavel && (
        <Alerta tipo="info">Este usuário tem permissões que você não possui. Por isso, você pode consultá-lo, mas não alterá-lo.</Alerta>
      )}
      {proprio && (
        <Alerta tipo="info">Este é o seu usuário. Perfis e permissões precisam ser alterados por outra pessoa; a senha, em Minha conta.</Alerta>
      )}

      <form onSubmit={formulario.submeter} noValidate>
        {formulario.erroGeral && <Alerta>{formulario.erroGeral}</Alerta>}
        <Cartao titulo="Dados">
          <div className="formulario">
            <Campo rotulo="Nome" classe="c6" required maxLength={150} autoComplete="off" readOnly={!editavel} {...campo('nome')} />
            {!usuario && (
              <>
                <Campo
                  rotulo="Login" classe="c6" required maxLength={60} autoComplete="off" autoCapitalize="none" spellCheck={false}
                  dica="Não poderá ser alterado depois." {...campo('login')}
                />
                <Campo rotulo="Senha inicial" classe="c6" type="password" required maxLength={128} autoComplete="new-password" dica={DICA_SENHA} {...campo('senha')} />
                <Campo rotulo="Repita a senha" classe="c6" type="password" required maxLength={128} autoComplete="new-password" {...campo('confirmacao')} />
              </>
            )}
          </div>
        </Cartao>

        <Cartao titulo="Perfis" descricao="O usuário recebe a soma das permissões dos perfis marcados.">
          <fieldset className="opcoes">
            <legend className="so-leitor">Perfis do usuário</legend>
            {perfis.map(({ id, nome, descricao, gerenciavel: atribuivel }) => (
              <label key={id} className="opcao">
                <input
                  type="checkbox"
                  checked={valores.perfis.includes(id)}
                  disabled={!podeMudarAcesso || !atribuivel}
                  onChange={(e) => mudar('perfis', e.target.checked ? [...valores.perfis, id] : valores.perfis.filter((outro) => outro !== id))}
                />
                <span>
                  <strong>{nome}</strong>
                  {descricao && <small>{descricao}</small>}
                  {podeMudarAcesso && !atribuivel && <small>Inclui permissões que você não possui.</small>}
                </span>
              </label>
            ))}
          </fieldset>
        </Cartao>

        <Cartao titulo="Permissões diretas" descricao="Opcional. Exceções para este usuário, além do que os perfis já garantem.">
          <details open={valores.permissoes.length > 0 || undefined}>
            <summary className="resumo">Ver permissões por módulo</summary>
            <MatrizPermissoes
              catalogo={catalogo}
              marcadas={valores.permissoes}
              concediveis={eu.permissoes}
              herdadas={herdadas}
              aoMudar={podeMudarAcesso ? (permissoes) => mudar('permissoes', permissoes) : undefined}
            />
          </details>
        </Cartao>

        {editavel && (
          <div className="formulario-acoes">
            <Botao tipo="secundario" para="/usuarios">Cancelar</Botao>
            <Botao submete ocupado={formulario.enviando}>{usuario ? 'Salvar alterações' : 'Cadastrar usuário'}</Botao>
          </div>
        )}
      </form>

      {usuario && dialogo === 'desativar' && (
        <Confirmacao
          titulo="Desativar usuário"
          acao="Desativar"
          perigo
          aoFechar={() => setDialogo(undefined)}
          aoConfirmar={async () => {
            await usuarios.desativar(usuario.id);
            concluir('Usuário desativado.');
          }}
        >
          <p><strong>{usuario.nome}</strong> perderá o acesso imediatamente, inclusive nas sessões abertas. O histórico é mantido e o usuário pode ser reativado.</p>
        </Confirmacao>
      )}
      {usuario && dialogo === 'reativar' && (
        <Confirmacao
          titulo="Reativar usuário"
          acao="Reativar"
          aoFechar={() => setDialogo(undefined)}
          aoConfirmar={async () => {
            await usuarios.reativar(usuario.id);
            concluir('Usuário reativado.');
          }}
        >
          <p><strong>{usuario.nome}</strong> voltará a acessar o sistema com a senha e os perfis que já tinha.</p>
        </Confirmacao>
      )}
      {usuario && dialogo === 'senha' && (
        <RedefinirSenha usuario={usuario} aoFechar={() => setDialogo(undefined)} aoConcluir={() => concluir('Senha redefinida.')} />
      )}
    </Pagina>
  );
}

function RedefinirSenha({ usuario, aoFechar, aoConcluir }: { usuario: Usuario; aoFechar: () => void; aoConcluir: () => void }) {
  const { submeter, campo, erroGeral, enviando } = useFormulario({
    inicial: { novaSenha: '', confirmacao: '' },
    validar: ({ novaSenha, confirmacao }) => ({
      novaSenha: validarSenha(novaSenha, usuario.login),
      confirmacao: novaSenha === confirmacao ? undefined : 'As senhas são diferentes',
    }),
    enviar: async ({ novaSenha }) => {
      await usuarios.redefinirSenha(usuario.id, novaSenha);
      aoConcluir();
    },
  });
  return (
    <Modal titulo="Redefinir senha" aoFechar={aoFechar}>
      <form className="formulario" onSubmit={submeter} noValidate>
        <p>As sessões abertas de <strong>{usuario.login}</strong> serão encerradas. Informe a nova senha a ele por um meio seguro.</p>
        {erroGeral && <Alerta>{erroGeral}</Alerta>}
        <Campo rotulo="Nova senha" type="password" required maxLength={128} autoComplete="new-password" dica={DICA_SENHA} {...campo('novaSenha')} />
        <Campo rotulo="Repita a nova senha" type="password" required maxLength={128} autoComplete="new-password" {...campo('confirmacao')} />
        <div className="formulario-acoes">
          <Botao tipo="secundario" onClick={aoFechar}>Voltar</Botao>
          <Botao submete ocupado={enviando}>Redefinir senha</Botao>
        </div>
      </form>
    </Modal>
  );
}
