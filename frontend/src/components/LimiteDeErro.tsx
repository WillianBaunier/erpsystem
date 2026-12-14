import { Component } from 'react';
import type { ReactNode } from 'react';

/** Evita a tela em branco quando uma tela falha de forma inesperada. */
export class LimiteDeErro extends Component<{ children: ReactNode }, { falhou: boolean }> {
  state = { falhou: false };

  static getDerivedStateFromError() {
    return { falhou: true };
  }

  render() {
    if (!this.state.falhou) {
      return this.props.children;
    }
    return (
      <div className="estado estado-tela-cheia" role="alert">
        <h1 className="estado-titulo">Algo deu errado nesta tela</h1>
        <p>O que já foi salvo está preservado. Recarregue a página para continuar.</p>
        <button type="button" className="botao botao-primario" onClick={() => window.location.reload()}>Recarregar</button>
      </div>
    );
  }
}
