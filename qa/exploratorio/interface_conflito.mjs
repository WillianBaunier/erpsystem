// BUG-14 a 17 no navegador: duas sessoes na mesma ficha, conflito, estoque e sessao. SO=regex limita os blocos.
import { readFileSync } from 'node:fs';
import { abrir, api, console_, falhas, foto, ir, nav, ok, ver } from './interface_base.mjs';

const X = Date.now().toString(36).slice(-6);
const bloco = async (n, f) => { if (process.env.SO && !new RegExp(process.env.SO).test(n)) return; console.log('\n--', n); try { await f(); } catch (e) { ok(false, n + ' INTERROMPIDO', e.message.slice(0, 500)); } };
const bt = (p, n) => p.getByRole('button', { name: n, exact: true });
const salvar = (p) => bt(p, 'Salvar alterações').click();
const aviso = (p) => p.getByText('Outra pessoa alterou este registro enquanto você editava.');
const puts = (p) => { const l = []; p.on('request', (r) => r.method() === 'PUT' && l.push(JSON.parse(r.postData()))); return l; };
let n = 0;
const produto = async (q = 10) => (await api('POST', '/produtos', 'admin', { codigo: `CF${X}${++n}`, descricao: `Conflito ${n}`, preco: 10, quantidade: q, estoqueMinimo: 0 })).c;
const cliente = async () => (await api('POST', '/clientes', 'admin', { nome: `Cliente Conflito ${++n}`, cpfCnpj: (Date.now() * 10 + n).toString().slice(-11), email: 'a@b.co', cidade: 'Olinda' })).c;
const ler = async (r, id) => (await api('GET', `/${r}/${id}`, 'admin')).c;
const alheia = async (r, id, muda) => { const { quantidade, ...d } = await ler(r, id); const x = await api('PUT', `/${r}/${id}`, 'admin', { ...d, ...muda }); if (x.s !== 200) throw new Error(JSON.stringify(x)); };
const estoque = (p) => p.locator('.destaque').first().innerText();
const mover = async (p, tipo, q) => { await bt(p, `Registrar ${tipo}`).click(); const d = p.getByRole('dialog'); await d.getByLabel('Quantidade').fill(String(q)); await d.getByRole('button', { name: `Registrar ${tipo}` }).click(); await d.waitFor({ state: 'detached' }); };

for (const [r, criar, rot1, campo1, rot2, campo2, quem] of [['produtos', produto, 'Fornecedor', 'fornecedor', 'Categoria', 'categoria', 'admin'], ['clientes', cliente, 'Telefone', 'telefone', 'Cidade', 'cidade', 'vendedor']]) {
  await bloco(`${r}: conflito real entre duas sessoes`, async () => {
    const d = await criar(), a = await abrir('admin'), b = await abrir(quem), env = puts(b);
    await ir(a, `/${r}/${d.id}`); await ir(b, `/${r}/${d.id}`);
    await a.getByLabel(rot1).fill('1111'); await salvar(a); await ver(a.getByText(/atualizado\./), 'A salva');
    await b.getByLabel(rot2).fill('Digitado por B'); await salvar(b); await ver(aviso(b), 'B recebe o aviso de conflito');
    ok(await b.getByLabel(rot2).inputValue() === 'Digitado por B', 'o digitado por B continua na tela');
    const g = await ler(r, d.id); ok(g[campo1] === '1111' && g[campo2] !== 'Digitado por B', 'valor de A intacto no banco', JSON.stringify(g));
    ok(env[0].versao === d.versao && !('quantidade' in env[0]), 'PUT envia a versao lida e nao envia quantidade', JSON.stringify(env[0]));
    console.log('     foco:', await b.evaluate(() => document.activeElement.className || document.activeElement.tagName), '| alertas:', await b.locator('[role=alert]').count());
    await foto(b, `c-${r}-desktop`, false);
    await salvar(b); await b.waitForTimeout(800); ok(await aviso(b).isVisible() && (await ler(r, d.id))[campo2] !== 'Digitado por B', 'insistir em salvar continua recusado');
    await bt(b, 'Carregar os dados atuais').click(); await b.waitForTimeout(400);
    ok(!(await aviso(b).count()) && await b.getByLabel(rot1).inputValue() === '1111' && await b.getByLabel(rot2).inputValue() !== 'Digitado por B', 'carrega os dados atuais e some o aviso');
    console.log('     foco depois de carregar:', await b.evaluate(() => document.activeElement.tagName + ' ' + (document.activeElement.name ?? '')));
    await b.getByLabel(rot2).fill('Segunda'); await salvar(b); await ver(b.getByText(/atualizado\./), 'salva depois de recarregar');
    await b.waitForTimeout(300); await b.getByLabel(rot2).fill('Terceira'); await salvar(b); await b.waitForTimeout(900);
    const f = await ler(r, d.id); ok(f[campo1] === '1111' && f[campo2] === 'Terceira' && !(await aviso(b).count()), 'salvar duas vezes seguidas sem aviso falso; as duas alteracoes convivem', JSON.stringify(f));
    const antes = env.length; await b.getByLabel(rot2).fill('Quarta'); await bt(b, 'Salvar alterações').dblclick(); await b.waitForTimeout(900);
    ok(env.length === antes + 1 && !(await aviso(b).count()), 'duplo clique em salvar: um envio', env.length - antes);
    await a.context().close(); await b.context().close();
  });
}

await bloco('produto: so o estoque mudou', async () => {
  const d = await produto(), cli = await cliente(), p = await abrir('admin'); await ir(p, '/produtos/' + d.id);
  const ped = (await api('POST', '/pedidos', 'vendedor', { clienteId: cli.id, itens: [{ produtoId: d.id, quantidade: 3 }] })).c;
  ok((await api('POST', `/pedidos/${ped.numero}/finalizar`, 'vendedor')).s === 200, 'venda de 3 por outra sessao');
  await p.getByLabel(/Preço/).fill('12,50'); await salvar(p); await ver(p.getByText('Produto atualizado.'), 'edicao aceita depois da venda');
  await p.waitForTimeout(300); ok(await estoque(p) === '7', 'tela mostra o estoque atual', await estoque(p));
  for (const [t, e] of [['entrada', '12'], ['saida', '7']]) { await api('POST', `/produtos/${d.id}/${t}?quantidade=5`, 'admin'); await p.getByLabel('Categoria').fill(t); await salvar(p); await p.waitForTimeout(800); ok(await estoque(p) === e && !(await p.locator('.alerta').count()), `edicao depois de ${t} alheia`, await estoque(p)); }
  await p.getByLabel('Fornecedor').fill('Meu texto'); await mover(p, 'entrada', 2); ok(await p.getByLabel('Fornecedor').inputValue() === 'Meu texto', 'entrada na propria tela mantem o digitado');
  await p.locator('input[type=file]').setInputFiles({ name: 'a.png', mimeType: 'image/png', buffer: readFileSync(process.env.SAIDA + '/celular-login.png') }); await ver(p.getByText('Imagem atualizada.'), 'imagem enviada com edicao pendente');
  await salvar(p); await p.waitForTimeout(900); const g = await ler('produtos', d.id);
  ok(g.fornecedor === 'Meu texto' && g.quantidade === 9 && g.preco === 12.5 && g.categoria === 'saida' && g.imagemUrl, 'tudo gravado', JSON.stringify(g)); await p.context().close();
});

await bloco('produto: movimentar na propria tela depois de edicao alheia', async () => {
  const d = await produto(), p = await abrir('admin'); await ir(p, '/produtos/' + d.id);
  await alheia('produtos', d.id, { categoria: 'Alheia', preco: 33 }); await p.getByLabel('Fornecedor').fill('Meu');
  await mover(p, 'entrada', 5); ok(await estoque(p) === '15', 'entrada registrada'); await salvar(p); await ver(aviso(p), 'ainda assim acusa o conflito');
  const g = await ler('produtos', d.id); ok(g.categoria === 'Alheia' && g.preco === 33 && g.quantidade === 15, 'alteracao alheia preservada');
  // com o aviso aberto, o estoque muda de novo nesta tela; depois carrega os dados guardados no momento do 409
  await mover(p, 'entrada', 5); const visto = await estoque(p); await bt(p, 'Carregar os dados atuais').click(); await p.waitForTimeout(600);
  ok(await estoque(p) === '20', `"Carregar os dados atuais" mostra o estoque atual (20; antes do clique a tela mostrava ${visto})`, await estoque(p)); await foto(p, 'c-estoque-apos-carregar', false);
  await p.context().close();
});

await bloco('produto: terceira edicao enquanto o aviso esta aberto', async () => {
  const d = await produto(), p = await abrir('admin'); await ir(p, '/produtos/' + d.id);
  await alheia('produtos', d.id, { categoria: 'Um' }); await p.getByLabel('Fornecedor').fill('Meu'); await salvar(p); await ver(aviso(p), 'aviso');
  await alheia('produtos', d.id, { categoria: 'Dois' }); await bt(p, 'Carregar os dados atuais').click(); await p.waitForTimeout(600);
  ok(await p.getByLabel('Categoria').inputValue() === 'Dois', '"Carregar os dados atuais" traz o dado mais recente', await p.getByLabel('Categoria').inputValue());
  await p.getByLabel('Fornecedor').fill('Meu'); await salvar(p); await p.waitForTimeout(800); console.log('     salvar em seguida: aviso =', await aviso(p).count(), JSON.stringify(await ler('produtos', d.id))); await p.context().close();
});

await bloco('409 que nao e conflito', async () => {
  const d = await produto(), e = await produto(), p = await abrir('admin'); await ir(p, '/produtos/' + d.id);
  await p.getByLabel('Código').fill(e.codigo); await salvar(p); await ver(p.getByText(/outro produto cadastrado com este c/i), 'codigo repetido: mensagem propria'); ok(!(await aviso(p).count()), 'sem aviso falso de conflito');
  await p.getByLabel('Código').fill(d.codigo + 'Z'); await salvar(p); await ver(p.getByText('Produto atualizado.'), 'corrige e salva');
  const c = await cliente(), k = await cliente(); await ir(p, '/clientes/' + c.id); await p.getByLabel(/CPF ou CNPJ/).fill(k.cpfCnpj); await salvar(p);
  await ver(p.getByText(/outro cliente cadastrado/i), 'CPF repetido: mensagem propria'); ok(!(await aviso(p).count()), 'sem aviso falso (cliente)');
  // 409 generico: venda no mesmo instante (simulado na rede, versao nao muda)
  await ir(p, '/produtos/' + d.id); await p.route('**/api/produtos/' + d.id, (r) => r.request().method() === 'PUT' ? r.fulfill({ status: 409, json: { status: 409, mensagem: 'O registro ja existe ou foi alterado por outra operacao. Consulte e tente novamente.' } }) : r.continue());
  await p.getByLabel('Fornecedor').fill('Meu'); await salvar(p); await p.waitForTimeout(800); console.log('     409 generico na tela:', await p.locator('.alerta').allInnerTexts()); await foto(p, 'c-409-generico', false);
  await p.unroute('**/api/produtos/' + d.id); await salvar(p); await ver(p.getByText('Produto atualizado.'), 'basta salvar de novo'); await p.context().close();
});

await bloco('cliente: inativacao', async () => {
  let c = await cliente(); const p = await abrir('admin'); await ir(p, '/clientes/' + c.id);
  await p.getByLabel('Cidade').fill('Natal'); await bt(p, 'Inativar').click(); await p.getByRole('dialog').getByRole('button', { name: 'Inativar' }).click(); await ver(p.getByText('Cliente inativado.'), 'inativa na propria tela'); await p.waitForTimeout(500);
  ok(await p.getByLabel('Cidade').inputValue() === 'Natal', 'mantem o digitado'); await salvar(p); await p.waitForTimeout(800); let g = await ler('clientes', c.id);
  ok(g.cidade === 'Natal' && g.status === 'INATIVO' && !(await aviso(p).count()), 'salva sem aviso falso', JSON.stringify(g));
  c = await cliente(); await ir(p, '/clientes/' + c.id); await api('DELETE', '/clientes/' + c.id, 'admin'); await p.getByLabel('Cidade').fill('Natal'); await salvar(p); await ver(aviso(p), 'inativado por outra pessoa: aviso');
  await bt(p, 'Carregar os dados atuais').click(); await ver(p.getByText('Inativo', { exact: true }), 'depois de carregar mostra Inativo'); ok(!(await bt(p, 'Inativar').count()), 'sem botao Inativar');
  c = await cliente(); await ir(p, '/clientes/' + c.id); await alheia('clientes', c.id, { telefone: '99' }); await p.getByLabel('Cidade').fill('Natal');
  await bt(p, 'Inativar').click(); await p.getByRole('dialog').getByRole('button', { name: 'Inativar' }).click(); await p.waitForTimeout(800); await salvar(p); await ver(aviso(p), 'edicao alheia + inativar aqui: ainda avisa');
  ok((await ler('clientes', c.id)).telefone === '99', 'alteracao alheia preservada'); await p.context().close();
});

await bloco('celular e teclado', async () => {
  for (const [r, criar] of [['produtos', produto], ['clientes', cliente]]) {
    const d = await criar(), p = await abrir('admin', { w: 375, h: 740, celular: true }); await ir(p, `/${r}/${d.id}`); await alheia(r, d.id, r === 'produtos' ? { categoria: 'Z' } : { telefone: '9' });
    await p.getByLabel(r === 'produtos' ? 'Fornecedor' : 'Cidade').fill('Texto longo digitado no celular'); await salvar(p); await ver(aviso(p), r + ': aviso no celular'); await p.waitForTimeout(500);
    ok(await aviso(p).evaluate((e) => { const q = e.getBoundingClientRect(); return q.top >= 0 && q.bottom <= innerHeight; }), 'aviso dentro da area visivel sem rolar');
    ok(await p.evaluate(() => document.documentElement.scrollWidth <= innerWidth), 'sem rolagem horizontal'); const q = await bt(p, 'Carregar os dados atuais').boundingBox(); console.log('     botao:', q && `${Math.round(q.width)}x${Math.round(q.height)}`);
    await foto(p, `c-${r}-celular`, false); await p.keyboard.press('Tab'); console.log('     Tab a partir do aviso:', await p.evaluate(() => document.activeElement.textContent.slice(0, 40))); await p.context().close();
  }
});

await bloco('BUG-16 e BUG-17', async () => {
  const p = await abrir('admin'); await ir(p, '/usuarios/1'); const nome = await p.getByLabel(/^Nome/).inputValue();
  await p.getByLabel(/^Nome/).fill('Nome Novo QA'); await salvar(p); await ver(p.locator('.identidade strong').getByText('Nome Novo QA'), 'BUG-16: cabecalho muda sem F5'); await foto(p, 'c-cabecalho', false);
  await p.reload(); await ver(p.locator('.identidade strong').getByText('Nome Novo QA'), 'mantem apos F5'); await p.getByLabel(/^Nome/).fill(nome); await salvar(p); await ver(p.locator('.identidade strong').getByText(nome), 'segunda edicao seguida e volta ao original');
  await ir(p, '/auditoria'); await ver(p.getByText('em 1 endereço IP', { exact: true }), 'BUG-17: singular'); await foto(p, 'c-auditoria', false);
  await p.route('**/api/auditoria/indicadores*', async (r) => { const x = await r.fetch(); await r.fulfill({ response: x, json: { ...(await x.json()), enderecosIp: 2 } }); }); await p.reload(); await ver(p.getByText('em 2 endereços IP', { exact: true }), 'BUG-17: plural'); await p.context().close();
});

console.log('\nCONSOLE:', [...new Set(console_)].join('\n  ') || 'limpo'); console.log('FALHAS:', falhas); await nav.close();
