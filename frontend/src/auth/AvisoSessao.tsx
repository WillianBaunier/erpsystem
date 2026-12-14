import { useState } from 'react';
import type { FormEvent } from 'react';
import { mensagemDe } from '../api/http';
import { autenticacao } from '../api/recursos';
import { Alerta } from '../components/Estados';
import { Botao } from '../components/Botao';
import { Campo } from '../components/Campo';
import { Modal } from '../components/Modal';
import { useNotificar } from '../components/Notificacoes';
import { useSessao } from './SessaoContext';

const AVISAR_COM_SEGUNDOS = 5 * 60;

/** Avisa perto do fim da sessao e permite renova-la com a senha, sem perder o que esta na tela. */
export function AvisoSessao() {
  const { usuario, segundosRestantes, assumir } = useSessao();
  const notificar = useNotificar();
  const [aberto, setAberto] = useState(false);
  const [senha, setSenha] = useState('');
  const [erro, setErro] = useState<string>();
  const [enviando, setEnviando] = useState(false);

  if (!usuario || segundosRestantes > AVISAR_COM_SEGUNDOS) {
    return null;
  }

  const renovar = async (evento: FormEvent) => {
    evento.preventDefault();
    setErro(undefined);
    setEnviando(true);
    try {
      assumir(await autenticacao.entrar(usuario.login, senha));
      setAberto(false);
      notificar.sucesso('Sessão renovada.');
    } catch (falha) {
      setErro(mensagemDe(falha));
    } finally {
      setSenha('');
      setEnviando(false);
    }
  };

  return (
    <>
      <div className="aviso-sessao">
        <span role="status">
          {segundosRestantes > 60
            ? `Sua sessão termina em ${Math.ceil(segundosRestantes / 60)} minutos.`
            : 'Sua sessão termina em menos de 1 minuto.'}
        </span>
        <Botao tipo="secundario" pequeno onClick={() => setAberto(true)}>Continuar conectado</Botao>
      </div>
      {aberto && (
        <Modal titulo="Continuar conectado" aoFechar={() => setAberto(false)}>
          <form onSubmit={renovar} noValidate>
            <p>Confirme a senha de <strong>{usuario.login}</strong> para continuar sem perder o que está na tela.</p>
            {erro && <Alerta>{erro}</Alerta>}
            <Campo
              rotulo="Senha"
              type="password"
              autoComplete="current-password"
              value={senha}
              onChange={(e) => setSenha(e.target.value)}
              autoFocus
              required
            />
            <div className="modal-acoes">
              <Botao tipo="secundario" onClick={() => setAberto(false)}>Agora não</Botao>
              <Botao submete ocupado={enviando} disabled={!senha}>Renovar sessão</Botao>
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}
