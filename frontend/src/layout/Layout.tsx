import { useEffect, useRef, useState } from 'react';
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom';
import { AvisoSessao } from '../auth/AvisoSessao';
import { useSessao, useUsuario } from '../auth/SessaoContext';
import { Botao } from '../components/Botao';
import { Icone } from '../components/Icone';
import { iniciais } from '../utils/formato';
import { MENU } from './navegacao';
import { Rodape } from './Rodape';

/** Moldura das telas internas. O menu mostra somente o que as permissoes do usuario alcancam. */
export function Layout() {
  const usuario = useUsuario();
  const { pode, sair } = useSessao();
  const { pathname } = useLocation();
  const [menuAberto, setMenuAberto] = useState(false);
  const [saindo, setSaindo] = useState(false);
  const principal = useRef<HTMLElement>(null);
  const abrirMenu = useRef<HTMLButtonElement>(null);
  const fecharMenu = useRef<HTMLButtonElement>(null);
  const primeira = useRef(true);

  // ao trocar de tela, o foco e a rolagem vao para o conteudo novo
  useEffect(() => {
    setMenuAberto(false);
    if (primeira.current) {
      primeira.current = false;
      return;
    }
    principal.current?.focus({ preventScroll: true });
    window.scrollTo({ top: 0 });
  }, [pathname]);

  useEffect(() => {
    if (menuAberto) {
      fecharMenu.current?.focus();
    }
  }, [menuAberto]);

  const recolher = () => {
    setMenuAberto(false);
    abrirMenu.current?.focus();
  };

  const grupos = MENU.map((grupo) => ({ ...grupo, itens: grupo.itens.filter(({ alguma }) => alguma.some(pode)) }))
    .filter(({ itens }) => itens.length > 0);

  return (
    <div className={`moldura ${menuAberto ? 'menu-aberto' : ''}`}>
      <a className="pular" href="#conteudo">Ir para o conteúdo</a>
      <button type="button" className="menu-fundo" aria-label="Fechar menu" tabIndex={-1} onClick={recolher} />
      <nav id="menu" className="menu" aria-label="Menu principal" onKeyDown={(e) => menuAberto && e.key === 'Escape' && recolher()}>
        <div className="menu-topo">
          <div className="marca-app"><img src="/favicon.svg" alt="" />ERP Simplificado</div>
          <button type="button" ref={fecharMenu} className="botao-icone menu-fechar" aria-label="Fechar menu" onClick={recolher}>
            <Icone nome="fechar" />
          </button>
        </div>
        <NavLink to="/" end>
          <Icone nome={pode('DASHBOARD:VISUALIZAR') ? 'painel' : 'inicio'} />
          {pode('DASHBOARD:VISUALIZAR') ? 'Dashboard' : 'Início'}
        </NavLink>
        {grupos.map(({ titulo, itens }) => (
          <div key={titulo}>
            <h2>{titulo}</h2>
            <ul>
              {itens.map(({ para, rotulo, icone }) => (
                <li key={para}><NavLink to={para}><Icone nome={icone} />{rotulo}</NavLink></li>
              ))}
            </ul>
          </div>
        ))}
      </nav>
      <div className="conteudo">
        <header className="topo">
          <div className="topo-menu">
            <button type="button" ref={abrirMenu} className="botao-icone" aria-label="Abrir menu" aria-expanded={menuAberto} aria-controls="menu" onClick={() => setMenuAberto(true)}>
              <Icone nome="menu" />
            </button>
            ERP Simplificado
          </div>
          <Link to="/minha-conta" className="identidade" aria-label={`Minha conta: ${usuario.nome}`}>
            <span className="avatar" aria-hidden="true">{iniciais(usuario.nome)}</span>
            <span>
              <strong>{usuario.nome}</strong>
              <small>{usuario.perfis.join(', ') || usuario.login}</small>
            </span>
          </Link>
          <Botao
            tipo="discreto"
            icone="sair"
            aria-label="Sair"
            ocupado={saindo}
            onClick={() => {
              setSaindo(true);
              void sair();
            }}
          >
            Sair
          </Botao>
        </header>
        <AvisoSessao />
        <main id="conteudo" ref={principal} tabIndex={-1}><Outlet /></main>
        <Rodape />
      </div>
    </div>
  );
}
