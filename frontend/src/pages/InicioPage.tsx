import { Link } from 'react-router-dom';
import { useSessao, useUsuario } from '../auth/SessaoContext';
import { Icone } from '../components/Icone';
import { Mensagem } from '../components/Estados';
import { Pagina } from '../components/Pagina';
import { MENU } from '../layout/navegacao';
import { DashboardPage } from './DashboardPage';

/** Dashboard para quem pode ve-lo; para os demais, atalhos dos modulos liberados. */
export function InicioPage() {
  const { pode } = useSessao();
  const { nome } = useUsuario();
  if (pode('DASHBOARD:VISUALIZAR')) {
    return <DashboardPage />;
  }
  const itens = MENU.flatMap((grupo) => grupo.itens).filter(({ alguma }) => alguma.some(pode));
  return (
    <Pagina titulo="Início" descricao={`Olá, ${nome}. Escolha por onde começar.`}>
      {itens.length === 0 ? (
        <Mensagem icone="cadeado" titulo="Nenhum módulo liberado">
          Seu usuário ainda não tem permissões. Fale com um administrador.
        </Mensagem>
      ) : (
        <div className="atalhos">
          {itens.map(({ para, rotulo, descricao, icone }) => (
            <Link key={para} to={para} className="atalho">
              <Icone nome={icone} tamanho={26} />
              <span><strong>{rotulo}</strong><small>{descricao}</small></span>
            </Link>
          ))}
        </div>
      )}
    </Pagina>
  );
}
