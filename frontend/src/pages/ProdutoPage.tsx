import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { mensagemDe } from '../api/http';
import { produtos } from '../api/recursos';
import type { Produto } from '../api/tipos';
import { useSessao } from '../auth/SessaoContext';
import { Botao } from '../components/Botao';
import { Campo, CampoValor } from '../components/Campo';
import { Alerta, AlertaConflito, Carregando, FalhaAoCarregar } from '../components/Estados';
import { Icone } from '../components/Icone';
import { Modal } from '../components/Modal';
import { useNotificar } from '../components/Notificacoes';
import { Cartao, Detalhes, Etiqueta, Pagina } from '../components/Pagina';
import { formatarInteiro, plural } from '../utils/formato';
import { lerDecimal, lerInteiro, paraCampo } from '../utils/numero';
import { useDados } from '../utils/useDados';
import { useEdicao } from '../utils/useEdicao';
import { useFormulario } from '../utils/useFormulario';

const LISTA = { para: '/produtos', rotulo: 'Produtos' };
const FORMATOS = ['image/png', 'image/jpeg', 'image/webp'];
const MAXIMO_INTEIRO = 2_147_483_647;

export function ProdutoPage({ id }: { id?: number }) {
  const [recargas, setRecargas] = useState(0);
  const { dados: produto, erro, recarregar, substituir } = useDados(id ? String(id) : null, (sinal) => produtos.consultar(id!, sinal));
  if (id && !produto) {
    return (
      <Pagina titulo="Produto" voltar={LISTA}>
        <Cartao>{erro ? <FalhaAoCarregar erro={erro} aoTentar={recarregar} /> : <Carregando />}</Cartao>
      </Pagina>
    );
  }
  return (
    <Pagina titulo={produto?.descricao ?? 'Novo produto'} voltar={LISTA}>
      {produto ? (
        <div className="principal-lateral">
          <Formulario
            key={recargas}
            produto={produto}
            aoSalvar={substituir}
            aoDescartar={(atual) => { substituir(atual); setRecargas((n) => n + 1); }}
          />
          <div>
            <Estoque produto={produto} aoMudar={substituir} />
            <Imagem produto={produto} aoMudar={substituir} />
          </div>
        </div>
      ) : <Formulario />}
    </Pagina>
  );
}

interface PropsFormulario {
  produto?: Produto;
  aoSalvar?: (produto: Produto) => void;
  /** Troca o que foi digitado pelos dados atuais do servidor. */
  aoDescartar?: (atual: Produto) => void;
}

function Formulario({ produto, aoSalvar, aoDescartar }: PropsFormulario) {
  const { pode } = useSessao();
  const navegar = useNavigate();
  const notificar = useNotificar();
  const editavel = pode(produto ? 'PRODUTOS:EDITAR' : 'PRODUTOS:INCLUIR');
  const { base, conflito, salvar } = useEdicao(produto, () => produtos.consultar(produto!.id));

  const { valores, mudar, campo, submeter, erroGeral, enviando } = useFormulario({
    inicial: {
      codigo: produto?.codigo ?? '',
      descricao: produto?.descricao ?? '',
      categoria: produto?.categoria ?? '',
      fornecedor: produto?.fornecedor ?? '',
      preco: paraCampo(produto?.preco),
      quantidade: '0',
      estoqueMinimo: String(produto?.estoqueMinimo ?? 0),
      ativo: produto?.ativo ?? true,
    },
    validar: ({ codigo, descricao, preco, quantidade, estoqueMinimo }) => ({
      codigo: codigo.trim() ? undefined : 'Informe o código',
      descricao: descricao.trim() ? undefined : 'Informe a descrição',
      preco: (lerDecimal(preco) ?? 0) > 0 ? undefined : 'Informe um valor maior que zero, como 1.234,56',
      quantidade: validarInteiro(quantidade),
      estoqueMinimo: validarInteiro(estoqueMinimo),
    }),
    enviar: async (atuais) => {
      const dados = {
        codigo: atuais.codigo.trim(),
        descricao: atuais.descricao.trim(),
        categoria: atuais.categoria.trim() || undefined,
        fornecedor: atuais.fornecedor.trim() || undefined,
        preco: lerDecimal(atuais.preco)!,
        estoqueMinimo: lerInteiro(atuais.estoqueMinimo)!,
        ativo: atuais.ativo,
      };
      if (base) {
        aoSalvar?.(await salvar(base.versao, () => produtos.editar(base.id, { ...dados, versao: base.versao })));
        notificar.sucesso('Produto atualizado.');
      } else {
        const criado = await produtos.cadastrar({ ...dados, quantidade: lerInteiro(atuais.quantidade)! });
        notificar.sucesso('Produto cadastrado.');
        navegar(`/produtos/${criado.id}`, { replace: true });
      }
    },
  });
  const leitura = { readOnly: !editavel, autoComplete: 'off' };

  return (
    <form onSubmit={submeter} noValidate>
      <Cartao titulo="Dados do produto">
        <div className="formulario">
          {erroGeral && (conflito ? <AlertaConflito aoCarregar={() => aoDescartar?.(conflito)} /> : <Alerta>{erroGeral}</Alerta>)}
          <Campo rotulo="Código" classe="c4" required maxLength={50} {...leitura} {...campo('codigo')} />
          <Campo rotulo="Descrição" classe="c8" required maxLength={200} {...leitura} {...campo('descricao')} />
          <Campo rotulo="Categoria" classe="c6" maxLength={100} {...leitura} {...campo('categoria')} />
          <Campo rotulo="Fornecedor" classe="c6" maxLength={150} {...leitura} {...campo('fornecedor')} />
          <CampoValor rotulo="Preço (R$)" classe="c4" required {...leitura} {...campo('preco')} aoMudar={(texto) => mudar('preco', texto)} />
          {!produto && <Campo rotulo="Estoque inicial" classe="c4" required inputMode="numeric" maxLength={10} {...leitura} {...campo('quantidade')} />}
          <Campo rotulo="Estoque mínimo" classe="c4" required inputMode="numeric" maxLength={10} {...leitura} {...campo('estoqueMinimo')} />
          <label className="opcao">
            <input type="checkbox" checked={valores.ativo} disabled={!editavel} onChange={(e) => mudar('ativo', e.target.checked)} />
            <span><strong>Produto ativo</strong><small>Produtos inativos não entram em novos pedidos.</small></span>
          </label>
          {editavel && (
            <div className="formulario-acoes">
              <Botao tipo="secundario" para="/produtos">Cancelar</Botao>
              <Botao submete ocupado={enviando}>{produto ? 'Salvar alterações' : 'Cadastrar produto'}</Botao>
            </div>
          )}
        </div>
      </Cartao>
    </form>
  );
}

function validarInteiro(texto: string): string | undefined {
  const numero = lerInteiro(texto);
  return numero !== null && numero <= MAXIMO_INTEIRO ? undefined : 'Informe um número inteiro, zero ou maior';
}

function Estoque({ produto, aoMudar }: { produto: Produto; aoMudar: (produto: Produto) => void }) {
  const { pode } = useSessao();
  const [movimento, setMovimento] = useState<'entrada' | 'saida'>();
  return (
    <Cartao titulo="Estoque" acoes={produto.estoqueBaixo && <Etiqueta tom="aviso">Estoque baixo</Etiqueta>}>
      <Detalhes itens={[['Disponível', <strong key="q" className="destaque">{formatarInteiro(produto.quantidade)}</strong>], ['Mínimo', formatarInteiro(produto.estoqueMinimo)]]} />
      {pode('PRODUTOS:EDITAR') && (
        <div className="par-botoes">
          <Botao tipo="secundario" onClick={() => setMovimento('entrada')}>Registrar entrada</Botao>
          <Botao tipo="secundario" onClick={() => setMovimento('saida')} disabled={produto.quantidade === 0}>Registrar saída</Botao>
        </div>
      )}
      {movimento && (
        <Movimentacao
          produto={produto}
          tipo={movimento}
          aoFechar={() => setMovimento(undefined)}
          aoConcluir={(atualizado) => {
            setMovimento(undefined);
            aoMudar(atualizado);
          }}
        />
      )}
    </Cartao>
  );
}

interface PropsMovimentacao {
  produto: Produto;
  tipo: 'entrada' | 'saida';
  aoFechar: () => void;
  aoConcluir: (produto: Produto) => void;
}

function Movimentacao({ produto, tipo, aoFechar, aoConcluir }: PropsMovimentacao) {
  const notificar = useNotificar();
  const entrada = tipo === 'entrada';
  const { campo, submeter, erroGeral, enviando } = useFormulario({
    inicial: { quantidade: '' },
    validar: ({ quantidade }) => {
      const numero = lerInteiro(quantidade);
      if (!numero || numero > MAXIMO_INTEIRO) {
        return { quantidade: 'Informe um número inteiro maior que zero' };
      }
      return { quantidade: !entrada && numero > produto.quantidade ? `Há ${plural(produto.quantidade, 'unidade', 'unidades')} em estoque` : undefined };
    },
    enviar: async ({ quantidade }) => {
      const atualizado = await produtos.movimentar(produto.id, tipo, lerInteiro(quantidade)!);
      notificar.sucesso(`${entrada ? 'Entrada' : 'Saída'} registrada. Estoque atual: ${formatarInteiro(atualizado.quantidade)}.`);
      aoConcluir(atualizado);
    },
  });
  return (
    <Modal titulo={entrada ? 'Registrar entrada de estoque' : 'Registrar saída de estoque'} aoFechar={aoFechar}>
      <form className="formulario" onSubmit={submeter} noValidate>
        <p>{produto.descricao}: {formatarInteiro(produto.quantidade)} em estoque.{!entrada && ' Use a saída para perdas e ajustes; a venda já baixa o estoque ao finalizar o pedido.'}</p>
        {erroGeral && <Alerta>{erroGeral}</Alerta>}
        <Campo rotulo="Quantidade" required inputMode="numeric" maxLength={10} autoComplete="off" {...campo('quantidade')} />
        <div className="formulario-acoes">
          <Botao tipo="secundario" onClick={aoFechar}>Voltar</Botao>
          <Botao submete ocupado={enviando}>{entrada ? 'Registrar entrada' : 'Registrar saída'}</Botao>
        </div>
      </form>
    </Modal>
  );
}

function Imagem({ produto, aoMudar }: { produto: Produto; aoMudar: (produto: Produto) => void }) {
  const { pode } = useSessao();
  const notificar = useNotificar();
  const seletor = useRef<HTMLInputElement>(null);
  const [envios, setEnvios] = useState(0);
  const [enviando, setEnviando] = useState(false);
  const [erro, setErro] = useState<string>();
  const [endereco, setEndereco] = useState<string>();
  const [ilegivel, setIlegivel] = useState(false);
  // a imagem exige o token, entao e baixada pelo cliente HTTP e exibida a partir da memoria
  const { dados: arquivo, erro: falha } = useDados(
    produto.imagemUrl ? `${produto.imagemUrl}#${envios}` : null,
    (sinal) => produtos.imagem(produto.id, sinal),
  );

  useEffect(() => {
    if (!arquivo) {
      setEndereco(undefined);
      return;
    }
    const url = URL.createObjectURL(arquivo.conteudo);
    setIlegivel(false);
    setEndereco(url);
    return () => URL.revokeObjectURL(url);
  }, [arquivo]);

  const enviar = async (escolhido: File | undefined) => {
    setErro(undefined);
    if (!escolhido) {
      return;
    }
    if (!FORMATOS.includes(escolhido.type)) {
      setErro('Escolha uma imagem PNG, JPEG ou WEBP.');
      return;
    }
    setEnviando(true);
    try {
      aoMudar(await produtos.enviarImagem(produto.id, escolhido));
      setEnvios((n) => n + 1);
      notificar.sucesso('Imagem atualizada.');
    } catch (motivo) {
      setErro(mensagemDe(motivo));
    } finally {
      setEnviando(false);
    }
  };

  return (
    <Cartao titulo="Imagem">
      <div className="foto">
        {endereco && !ilegivel ? <img src={endereco} alt={`Foto de ${produto.descricao}`} onError={() => setIlegivel(true)} /> : <Icone nome="imagem" tamanho={40} />}
      </div>
      {(falha !== undefined || ilegivel) && <Alerta>Não foi possível exibir a imagem. Envie outra.</Alerta>}
      {erro && <Alerta>{erro}</Alerta>}
      {!produto.imagemUrl && <p className="secundario pequeno">Nenhuma imagem enviada.</p>}
      {pode('PRODUTOS:EDITAR') && (
        <div className="par-botoes">
          <input
            ref={seletor}
            type="file"
            accept={FORMATOS.join(',')}
            hidden
            aria-label="Arquivo de imagem"
            onChange={(e) => {
              void enviar(e.target.files?.[0]);
              e.target.value = '';
            }}
          />
          <Botao tipo="secundario" icone="imagem" ocupado={enviando} onClick={() => seletor.current?.click()}>
            {produto.imagemUrl ? 'Trocar imagem' : 'Enviar imagem'}
          </Botao>
        </div>
      )}
    </Cartao>
  );
}
