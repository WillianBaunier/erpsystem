import type { ReactNode } from 'react';
import { Route, Routes, useParams } from 'react-router-dom';
import type { Permissao } from './api/tipos';
import { ExigePermissao, ExigeSessao } from './auth/RotaProtegida';
import { Botao } from './components/Botao';
import { Mensagem } from './components/Estados';
import { Layout } from './layout/Layout';
import { RELATORIOS } from './layout/navegacao';
import { AuditoriaPage } from './pages/AuditoriaPage';
import { ClientePage } from './pages/ClientePage';
import { ClientesPage } from './pages/ClientesPage';
import { FinanceiroPage } from './pages/FinanceiroPage';
import { InicioPage } from './pages/InicioPage';
import { LoginPage } from './pages/LoginPage';
import { MinhaContaPage } from './pages/MinhaContaPage';
import { NovoPedidoPage } from './pages/NovoPedidoPage';
import { PedidoPage } from './pages/PedidoPage';
import { PedidosPage } from './pages/PedidosPage';
import { PerfilPage } from './pages/PerfilPage';
import { PerfisPage } from './pages/PerfisPage';
import { ProdutoPage } from './pages/ProdutoPage';
import { ProdutosPage } from './pages/ProdutosPage';
import { RelatoriosPage } from './pages/RelatoriosPage';
import { UsuarioPage } from './pages/UsuarioPage';
import { UsuariosPage } from './pages/UsuariosPage';

const restrita = (pagina: ReactNode, ...alguma: Permissao[]) => <ExigePermissao alguma={alguma}>{pagina}</ExigePermissao>;

export function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<ExigeSessao><Layout /></ExigeSessao>}>
        <Route index element={<InicioPage />} />
        <Route path="minha-conta" element={<MinhaContaPage />} />

        <Route path="clientes" element={restrita(<ClientesPage />, 'CLIENTES:VISUALIZAR')} />
        <Route path="clientes/novo" element={restrita(<ClientePage />, 'CLIENTES:INCLUIR')} />
        <Route path="clientes/:id" element={restrita(<PorId pagina={(id) => <ClientePage key={id} id={id} />} />, 'CLIENTES:VISUALIZAR')} />

        <Route path="produtos" element={restrita(<ProdutosPage />, 'PRODUTOS:VISUALIZAR')} />
        <Route path="produtos/novo" element={restrita(<ProdutoPage />, 'PRODUTOS:INCLUIR')} />
        <Route path="produtos/:id" element={restrita(<PorId pagina={(id) => <ProdutoPage key={id} id={id} />} />, 'PRODUTOS:VISUALIZAR')} />

        <Route path="pedidos" element={restrita(<PedidosPage />, 'PEDIDOS:VISUALIZAR')} />
        <Route path="pedidos/novo" element={restrita(<NovoPedidoPage />, 'PEDIDOS:INCLUIR')} />
        <Route path="pedidos/:id" element={restrita(<PorId pagina={(id) => <PedidoPage key={id} numero={id} />} />, 'PEDIDOS:VISUALIZAR')} />

        <Route path="financeiro" element={restrita(<FinanceiroPage />, 'FINANCEIRO:VISUALIZAR')} />
        <Route path="relatorios" element={restrita(<RelatoriosPage />, ...RELATORIOS)} />

        <Route path="usuarios" element={restrita(<UsuariosPage />, 'USUARIOS:VISUALIZAR')} />
        <Route path="usuarios/novo" element={restrita(<UsuarioPage />, 'USUARIOS:INCLUIR')} />
        <Route path="usuarios/:id" element={restrita(<PorId pagina={(id) => <UsuarioPage key={id} id={id} />} />, 'USUARIOS:VISUALIZAR')} />

        <Route path="perfis" element={restrita(<PerfisPage />, 'PERFIS:VISUALIZAR')} />
        <Route path="perfis/novo" element={restrita(<PerfilPage />, 'PERFIS:INCLUIR')} />
        <Route path="perfis/:id" element={restrita(<PorId pagina={(id) => <PerfilPage key={id} id={id} />} />, 'PERFIS:VISUALIZAR')} />

        <Route path="auditoria" element={restrita(<AuditoriaPage />, 'AUDITORIA:VISUALIZAR')} />
        <Route path="*" element={<PaginaInexistente />} />
      </Route>
    </Routes>
  );
}

/** Le o identificador da rota; um valor que nao seja numero e tratado como pagina inexistente. */
function PorId({ pagina }: { pagina: (id: number) => ReactNode }) {
  const { id = '' } = useParams();
  return /^[1-9]\d{0,14}$/.test(id) ? <>{pagina(Number(id))}</> : <PaginaInexistente />;
}

function PaginaInexistente() {
  return (
    <Mensagem icone="busca" titulo="Página não encontrada" principal acoes={<Botao para="/">Ir para o início</Botao>}>
      O endereço pode ter mudado ou estar incompleto.
    </Mensagem>
  );
}
