import { autenticacao } from '../api/recursos';
import { useSessao, useUsuario } from '../auth/SessaoContext';
import { Botao } from '../components/Botao';
import { Campo } from '../components/Campo';
import { Alerta } from '../components/Estados';
import { useNotificar } from '../components/Notificacoes';
import { Cartao, Detalhes, Etiqueta, Pagina } from '../components/Pagina';
import { ROTULO_MODULO, ROTULO_OPERACAO, rotular } from '../utils/rotulos';
import { DICA_SENHA, validarSenha } from '../utils/senha';
import { useFormulario } from '../utils/useFormulario';

export function MinhaContaPage() {
  const usuario = useUsuario();
  return (
    <Pagina titulo="Minha conta">
      <div className="colunas">
        <Cartao titulo="Seus dados">
          <Detalhes itens={[['Nome', usuario.nome], ['Login', usuario.login], ['Perfis', usuario.perfis.join(', ') || 'Nenhum']]} />
          <h3 className="subtitulo">O que você pode fazer</h3>
          <dl className="lista-valores permissoes">
            {agrupar(usuario.permissoes).map(([modulo, operacoes]) => (
              <div key={modulo}>
                <dt>{rotular(ROTULO_MODULO, modulo)}</dt>
                <dd className="etiquetas">{operacoes.map((operacao) => <Etiqueta key={operacao}>{rotular(ROTULO_OPERACAO, operacao)}</Etiqueta>)}</dd>
              </div>
            ))}
          </dl>
        </Cartao>
        <TrocaSenha />
      </div>
    </Pagina>
  );
}

function agrupar(permissoes: string[]): [string, string[]][] {
  return Object.keys(ROTULO_MODULO)
    .map((modulo): [string, string[]] => [
      modulo,
      Object.keys(ROTULO_OPERACAO).filter((operacao) => permissoes.includes(`${modulo}:${operacao}`)),
    ])
    .filter(([, operacoes]) => operacoes.length > 0);
}

function TrocaSenha() {
  const { assumir } = useSessao();
  const { login } = useUsuario();
  const notificar = useNotificar();
  const { submeter, campo, erroGeral, enviando, mudar } = useFormulario({
    inicial: { senhaAtual: '', novaSenha: '', confirmacao: '' },
    validar: ({ senhaAtual, novaSenha, confirmacao }) => ({
      senhaAtual: senhaAtual ? undefined : 'Informe a senha atual',
      novaSenha: validarSenha(novaSenha, login),
      confirmacao: novaSenha === confirmacao ? undefined : 'As senhas são diferentes',
    }),
    enviar: async ({ senhaAtual, novaSenha }) => {
      assumir(await autenticacao.trocarSenha(senhaAtual, novaSenha));
      mudar('senhaAtual', '');
      mudar('novaSenha', '');
      mudar('confirmacao', '');
      notificar.sucesso('Senha alterada.');
    },
  });
  return (
    <Cartao titulo="Trocar senha" descricao="Suas sessões em outros aparelhos serão encerradas.">
      <form className="formulario" onSubmit={submeter} noValidate>
        {erroGeral && <Alerta>{erroGeral}</Alerta>}
        <input type="text" name="username" autoComplete="username" value={login} readOnly hidden />
        <Campo rotulo="Senha atual" type="password" required maxLength={128} autoComplete="current-password" {...campo('senhaAtual')} />
        <Campo rotulo="Nova senha" type="password" required maxLength={128} autoComplete="new-password" dica={DICA_SENHA} {...campo('novaSenha')} />
        <Campo rotulo="Repita a nova senha" type="password" required maxLength={128} autoComplete="new-password" {...campo('confirmacao')} />
        <div className="formulario-acoes"><Botao submete ocupado={enviando}>Trocar senha</Botao></div>
      </form>
    </Cartao>
  );
}
