import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import { App } from './App';
import { SessaoProvider } from './auth/SessaoContext';
import { LimiteDeErro } from './components/LimiteDeErro';
import { NotificacoesProvider } from './components/Notificacoes';
import './styles/base.css';
import './styles/layout.css';
import './styles/componentes.css';
import './styles/graficos.css';

createRoot(document.getElementById('raiz')!).render(
  <StrictMode>
    <LimiteDeErro>
      <BrowserRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
        <SessaoProvider>
          <NotificacoesProvider>
            <App />
          </NotificacoesProvider>
        </SessaoProvider>
      </BrowserRouter>
    </LimiteDeErro>
  </StrictMode>,
);
