/** Icones proprios em traco (24x24), decorativos: o texto ao lado e que informa. */
const TRACOS = {
  painel: 'M4 4h7v9H4zM13 4h7v5h-7zM13 12h7v8h-7zM4 16h7v4H4z',
  inicio: 'M4 11 12 4l8 7M6 10v10h12V10M10 20v-6h4v6',
  clientes: 'M4 20c0-3.5 2.5-6 6-6s6 2.5 6 6M10 11a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7M15.5 4.3a3.5 3.5 0 0 1 0 6.4M17 14.4c1.9.8 3 2.9 3 5.6',
  produtos: 'M12 3 4 7v10l8 4 8-4V7zM4 7l8 4 8-4M12 11v10',
  pedidos: 'M6 3h12v18l-3-2-3 2-3-2-3 2zM9 8h6M9 12h6',
  financeiro: 'M3 6h18v12H3zM12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6M6 9v.01M18 15v.01',
  relatorios: 'M4 20h16M7 16v-5M12 16V5M17 16V9',
  usuarios: 'M12 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8M4 21c0-4 3.5-7 8-7s8 3 8 7',
  perfis: 'M12 3 5 6v5c0 4.5 3 8 7 10 4-2 7-5.5 7-10V6zM9 12l2 2 4-4',
  auditoria: 'M9 4H5v17h14V4h-4M9 3h6v4H9zM8 12h8M8 16h5',
  menu: 'M4 6h16M4 12h16M4 18h16',
  fechar: 'M6 6l12 12M18 6 6 18',
  sair: 'M14 4H5v16h9M10 12h10M17 9l3 3-3 3',
  conta: 'M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18M12 12a3 3 0 1 0 0-6 3 3 0 0 0 0 6M6.5 18c1-2.5 3-4 5.5-4s4.5 1.5 5.5 4',
  mais: 'M12 5v14M5 12h14',
  busca: 'M11 18a7 7 0 1 0 0-14 7 7 0 0 0 0 14M16 16l4.5 4.5',
  voltar: 'M14 6l-6 6 6 6',
  avancar: 'M10 6l6 6-6 6',
  abaixo: 'M6 10l6 6 6-6',
  alerta: 'M12 4 2.5 20h19zM12 10v4M12 17v.01',
  cadeado: 'M6 11h12v9H6zM8.5 11V8a3.5 3.5 0 0 1 7 0v3',
  vazio: 'M4 13l3-8h10l3 8v6H4zM4 13h5l1 3h4l1-3h5',
  certo: 'M5 12.5l4.5 4.5L19 7.5',
  lixeira: 'M5 7h14M10 7V4h4v3M7 7l1 13h8l1-13',
  baixar: 'M12 4v11M8 11l4 4 4-4M5 20h14',
  chave: 'M8 16a4 4 0 1 0 0-8 4 4 0 0 0 0 8M12 12h9M18 12v3',
  imagem: 'M4 5h16v14H4zM4 16l5-5 4 4 2-2 5 5M15.5 9v.01',
} as const;

export type NomeIcone = keyof typeof TRACOS;

export function Icone({ nome, tamanho = 20 }: { nome: NomeIcone; tamanho?: number }) {
  return (
    <svg
      className="icone"
      width={tamanho}
      height={tamanho}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.75"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      focusable="false"
    >
      <path d={TRACOS[nome]} />
    </svg>
  );
}
