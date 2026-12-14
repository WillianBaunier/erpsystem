import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { ErroApi, mensagemDe } from '../api/http';
import type { EstadoLogin } from '../auth/RotaProtegida';
import { useSessao } from '../auth/SessaoContext';
import { Botao } from '../components/Botao';
import { Campo } from '../components/Campo';
import { Alerta } from '../components/Estados';
import { Rodape } from '../layout/Rodape';

export function LoginPage() {
  const { usuario, motivoSaida, entrar } = useSessao();
  const { state } = useLocation();
  const [login, setLogin] = useState('');
  const [senha, setSenha] = useState('');
  const [erro, setErro] = useState<string>();
  const [entrando, setEntrando] = useState(false);

  useEffect(() => {
    document.title = 'Entrar | ERP Simplificado';
  }, []);

  if (usuario) {
    return <Navigate to={(state as EstadoLogin | null)?.de ?? '/'} replace />;
  }

  const submeter = async (evento: FormEvent) => {
    evento.preventDefault();
    if (!login.trim() || !senha) {
      setErro('Informe o usuário e a senha.');
      return;
    }
    setErro(undefined);
    setEntrando(true);
    try {
      await entrar(login.trim(), senha);
    } catch (falha) {
      setSenha('');
      setErro(
        falha instanceof ErroApi && falha.status === 429
          ? 'Muitas tentativas seguidas. Aguarde um minuto e tente novamente.'
          : mensagemDe(falha),
      );
      setEntrando(false);
    }
  };

  return (
    <div className="login">
      <main>
        <div className="marca-app"><img src="/favicon.svg" alt="" />ERP Simplificado</div>
        <section className="cartao">
          <h1>Entrar</h1>
          {!erro && motivoSaida === 'expirada' && (
            <Alerta tipo="info">Sua sessão expirou. Entre novamente para continuar de onde parou.</Alerta>
          )}
          {erro && <Alerta>{erro}</Alerta>}
          <form className="formulario" onSubmit={submeter} noValidate>
            <Campo rotulo="Usuário" value={login} onChange={(e) => setLogin(e.target.value)} autoComplete="username" autoCapitalize="none" spellCheck={false} maxLength={60} autoFocus />
            <Campo rotulo="Senha" type="password" value={senha} onChange={(e) => setSenha(e.target.value)} autoComplete="current-password" maxLength={128} />
            <div><Botao submete ocupado={entrando}>Entrar</Botao></div>
          </form>
        </section>
      </main>
      <Rodape />
    </div>
  );
}
