import { useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { mensagemDe } from '../api/http';
import { clientes, pedidos } from '../api/recursos';
import type { Cliente, Produto } from '../api/tipos';
import { useSessao } from '../auth/SessaoContext';
import { Botao } from '../components/Botao';
import { BuscaProduto } from '../components/BuscaProduto';
import { BuscaSelecao } from '../components/BuscaSelecao';
import { Alerta, Mensagem } from '../components/Estados';
import { ItemPedidoCampos, novoRascunho, paraNovoItem, subtotalDoRascunho, validarRascunho } from '../components/ItemPedidoCampos';
import type { ErrosItem, Rascunho } from '../components/ItemPedidoCampos';
import { useNotificar } from '../components/Notificacoes';
import { Cartao, Pagina } from '../components/Pagina';
import { formatarDocumento, formatarMoeda } from '../utils/formato';
import { useDados } from '../utils/useDados';

const LISTA = { para: '/pedidos', rotulo: 'Pedidos' };

export function NovoPedidoPage() {
  const { pode } = useSessao();
  const [parametros] = useSearchParams();
  const navegar = useNavigate();
  const notificar = useNotificar();
  const [escolhido, setEscolhido] = useState<Cliente | null>();
  const [itens, setItens] = useState<Rascunho[]>([]);
  const [erros, setErros] = useState<Record<number, ErrosItem>>({});
  const [erroCliente, setErroCliente] = useState<string>();
  const [erroGeral, setErroGeral] = useState<string>();
  const [enviando, setEnviando] = useState(false);
  const proximaChave = useRef(1);
  const podeBuscar = pode('CLIENTES:VISUALIZAR') && pode('PRODUTOS:VISUALIZAR');

  // cliente indicado pela tela de clientes; vale ate a pessoa escolher outro
  const indicado = parametros.get('cliente') ?? '';
  const inicial = useDados(
    podeBuscar && /^\d+$/.test(indicado) ? indicado : null,
    (sinal) => clientes.consultar(Number(indicado), sinal),
  ).dados;
  const cliente = escolhido === undefined ? (inicial?.status === 'ATIVO' ? inicial : undefined) : (escolhido ?? undefined);

  if (!podeBuscar) {
    return (
      <Pagina titulo="Novo pedido" voltar={LISTA}>
        <Cartao>
          <Mensagem icone="cadeado" titulo="Faltam permissões para montar o pedido">
            É preciso poder visualizar clientes e produtos. Peça a um administrador para ajustar o seu perfil.
          </Mensagem>
        </Cartao>
      </Pagina>
    );
  }

  const adicionar = (produto: Produto) => {
    setErroGeral(undefined);
    setItens((atuais) => [...atuais, novoRascunho(produto, proximaChave.current++)]);
  };

  const mudarItem = (novo: Rascunho) => {
    setItens((atuais) => atuais.map((outro) => (outro.chave === novo.chave ? novo : outro)));
    setErros((atuais) => ({ ...atuais, [novo.chave]: {} }));
  };

  const submeter = async (evento: FormEvent) => {
    evento.preventDefault();
    const porItem = Object.fromEntries(itens.map((item) => [item.chave, validarRascunho(item)]));
    setErros(porItem);
    setErroCliente(cliente ? undefined : 'Escolha um cliente da lista');
    setErroGeral(undefined);
    if (!cliente || Object.values(porItem).some((erro) => Object.keys(erro).length > 0)) {
      return;
    }
    setEnviando(true);
    try {
      const criado = await pedidos.criar(cliente.id, itens.map(paraNovoItem));
      notificar.sucesso(`Pedido ${criado.numero} criado.`);
      navegar(`/pedidos/${criado.numero}`, { replace: true });
    } catch (erro) {
      setErroGeral(mensagemDe(erro));
      setEnviando(false);
    }
  };

  const total = itens.reduce((soma, item) => soma + (subtotalDoRascunho(item) ?? 0), 0);

  return (
    <Pagina titulo="Novo pedido" voltar={LISTA} descricao="O pedido é criado em aberto. O estoque só é baixado ao finalizar.">
      <form onSubmit={submeter} noValidate>
        <Cartao titulo="Cliente">
          <BuscaSelecao
            rotulo="Cliente"
            placeholder="Nome, CPF/CNPJ ou e-mail"
            obrigatorio
            erro={erroCliente}
            escolhido={cliente?.nome}
            buscar={async (busca, sinal) => (await clientes.listar({ busca, status: 'ATIVO', tamanho: 10 }, sinal)).conteudo}
            descrever={({ id, nome, cpfCnpj }) => ({ chave: id, titulo: nome, detalhe: formatarDocumento(cpfCnpj) })}
            aoEscolher={(novo) => {
              setEscolhido(novo ?? null);
              setErroCliente(undefined);
            }}
          />
        </Cartao>
        <Cartao titulo="Itens" descricao="O valor unitário vem do cadastro do produto e pode ser alterado.">
          <BuscaProduto aoEscolher={adicionar} />
          {itens.length === 0 && (
            <Mensagem icone="produtos" titulo="Nenhum item">Busque um produto acima para adicioná-lo.</Mensagem>
          )}
          {itens.map((item) => (
            <ItemPedidoCampos
              key={item.chave}
              item={item}
              erros={erros[item.chave] ?? {}}
              aoMudar={mudarItem}
              aoRemover={() => setItens((atuais) => atuais.filter(({ chave }) => chave !== item.chave))}
            />
          ))}
          <p className="total"><span>Total</span><strong>{formatarMoeda(total / 100)}</strong></p>
        </Cartao>
        {erroGeral && <Alerta>{erroGeral}</Alerta>}
        <div className="formulario-acoes">
          <Botao tipo="secundario" para="/pedidos">Cancelar</Botao>
          <Botao submete ocupado={enviando}>Criar pedido</Botao>
        </div>
      </form>
    </Pagina>
  );
}
