// Fluxos completos por perfil, falhas, concorrencia e sessao. Cada bloco e independente.
import { readFileSync } from 'node:fs';
import { abrir, api, console_, falhas, foto, ir, nav, ok, SAIDA, senhas, UI, ver } from './interface_base.mjs';

const X = Date.now().toString(36).slice(-6), SENHA = `Qa#${X}k9Lw`, N = Date.now().toString().slice(-9);
// SO=trecho do titulo executa so os blocos correspondentes
const bloco = async (n, f) => { if (process.env.SO && !new RegExp(process.env.SO).test(n)) return; console.log('\n--', n); try { await f(); } catch (e) { ok(false, n + ' INTERROMPIDO', e.message.slice(0, 500)); } };
const h1 = (p, t) => p.getByRole('heading', { name: t, level: 1 });
const bt = (p, n) => p.getByRole('button', { name: n, exact: true });
const menu = (p) => p.locator('nav#menu a').allInnerTexts();
const contar = (p, filtro) => { const l = []; p.on('request', (r) => filtro(r) && l.push(r.url())); return l; };
const negado = async (p, rotas) => { for (const r of rotas) { await ir(p, r); ok(await p.getByText('Acesso não autorizado').isVisible(), 'URL direta barrada ' + r); } };
let idUsuario, idPerfil, numero;
const login = 'par' + X;

await bloco('login, deep link, sair e voltar', async () => {
  const p = await abrir(null);
  await ir(p, '/produtos?ativo=true&busca=Produto'); await ver(h1(p, 'Entrar'), 'sem sessao vai ao login');
  await bt(p, 'Entrar').click(); await ver(p.getByText('Informe o usuário e a senha.'), 'campos vazios');
  await p.getByLabel('Usuário').fill('admin'); await p.getByLabel('Senha').fill('nao'); await p.keyboard.press('Enter');
  await ver(p.getByText(/Login ou senha inválidos/), 'senha errada');
  const env = contar(p, (r) => r.url().includes('/auth/login'));
  await p.getByLabel('Senha').fill('admin123'); await bt(p, 'Entrar').dblclick(); await ver(h1(p, 'Produtos'), 'entra e volta ao endereco pedido');
  ok(env.length === 1 && p.url().includes('busca=Produto'), 'duplo clique em Entrar envia 1 vez e mantem filtros', env.length + p.url());
  await p.reload(); await ver(h1(p, 'Produtos'), 'F5 mantem');
  await bt(p, 'Próxima').click(); await p.waitForTimeout(500); const u2 = p.url();
  await p.goBack(); await p.waitForTimeout(500); console.log('     paginacao no endereco:', u2, '<-', p.url());
  await ir(p, '/produtos'); await p.getByRole('link', { name: 'Clientes' }).click(); await ver(h1(p, 'Clientes'), 'navega'); await p.goBack(); await ver(h1(p, 'Produtos'), 'voltar do navegador');
  const tk = await p.evaluate(() => JSON.parse(sessionStorage['erp.sessao']).token);
  ok(!(await p.evaluate(() => JSON.stringify(localStorage) + document.cookie)).includes('eyJ'), 'token so em sessionStorage');
  await bt(p, 'Sair').click(); await ver(h1(p, 'Entrar'), 'sair');
  await p.goBack(); await p.waitForTimeout(600); ok(await h1(p, 'Entrar').isVisible(), 'voltar depois de sair nao reabre');
  ok(!(await p.evaluate(() => sessionStorage['erp.sessao'])), 'sessao apagada');
  ok((await fetch(UI + '/api/auth/me', { headers: { Authorization: 'Bearer ' + tk } })).status === 401, 'token revogado no servidor');
  await p.context().close();
});

await bloco('perfil e usuario pela interface', async () => {
  const p = await abrir('admin');
  await ir(p, '/perfis/novo'); await p.getByLabel(/^Nome/).fill('Vazio ' + X); await bt(p, 'Cadastrar perfil').click(); await ver(p.getByText('Marque ao menos uma permissão'), 'perfil vazio recusado');
  await p.getByLabel(/^Nome/).fill('Estoquista ' + X); await p.getByLabel('Descrição').fill('Conferência & estoque');
  await p.getByLabel('Editar em Produtos e estoque').check(); ok(await p.getByLabel('Visualizar em Produtos e estoque').isChecked(), 'editar implica visualizar');
  await p.getByLabel('Visualizar em Clientes').check();
  const env = contar(p, (r) => r.method() === 'POST' && r.url().endsWith('/perfis'));
  await bt(p, 'Cadastrar perfil').dblclick(); await ver(p.getByText('Perfil cadastrado.'), 'perfil criado'); ok(env.length === 1, 'duplo clique cria um perfil', env.length);
  await p.waitForTimeout(400); idPerfil = p.url().split('/').pop();
  await ir(p, '/perfis/novo'); await p.getByLabel(/^Nome/).fill('estoquista ' + X); await p.getByLabel('Visualizar em Clientes').check(); await bt(p, 'Cadastrar perfil').click();
  await ver(p.getByText('Já existe um perfil com este nome'), '409 nome repetido');
  await ir(p, '/usuarios/novo'); await p.getByLabel(/^Nome/).fill('José Parcial'); await p.getByLabel(/^Login/).fill('com espaço'); await p.getByLabel(/Senha inicial/).fill('123'); await p.getByLabel(/Repita/).fill('456');
  await bt(p, 'Cadastrar usuário').click(); await ver(p.getByText('As senhas são diferentes'), 'erros por campo');
  ok(await p.evaluate(() => document.activeElement.name) === 'login', 'foco no primeiro erro'); await foto(p, 'f-usuario-erros');
  await p.getByLabel(/^Login/).fill(login); await p.getByLabel(/Senha inicial/).fill(SENHA); await p.getByLabel(/Repita/).fill(SENHA); await p.getByLabel('Estoquista ' + X).check();
  await p.getByText('Ver permissões por módulo').click(); ok(await p.getByText('via perfil').count() === 3, 'mostra o que vem do perfil');
  await p.getByLabel('Visualizar em Pedidos').check(); await foto(p, 'f-usuario-novo');
  await bt(p, 'Cadastrar usuário').dblclick(); await ver(p.getByText('Usuário cadastrado.'), 'usuario criado'); await p.waitForTimeout(400); idUsuario = p.url().split('/').pop(); senhas[login] = SENHA;
  await ir(p, '/usuarios'); await p.getByLabel('Buscar').fill(login); await ver(p.getByText('1 registro', { exact: true }), 'pesquisa por login');
  await p.getByLabel('Situação').selectOption('false'); await ver(p.getByText('Nenhum usuário encontrado'), 'filtro de situacao');
  await p.getByLabel('Situação').selectOption('true'); await p.getByLabel('Perfil').selectOption({ label: 'Estoquista ' + X }); await ver(p.getByText('José Parcial'), 'filtro por perfil');
  await p.context().close();
});

await bloco('perfil personalizado: menu, botoes e URL direta', async () => {
  const p = await abrir(login); await ir(p, '/'); console.log('     menu:', await menu(p));
  ok((await menu(p)).join() === 'Início,Clientes,Produtos,Pedidos', 'menu so com o permitido'); await foto(p, 'f-parcial-inicio');
  const f = contar(p, (r) => r.url().includes('/api/') && !r.url().includes('/auth/'));
  await negado(p, ['/financeiro', '/relatorios', '/usuarios', '/usuarios/1', '/usuarios/novo', '/perfis', '/perfis/1', '/auditoria', '/clientes/novo', '/pedidos/novo', '/produtos/novo']);
  ok(f.length === 0, 'telas barradas nao chamam a API', f.join()); await foto(p, 'f-403');
  await ir(p, '/clientes'); ok(!(await p.getByRole('link', { name: 'Novo cliente' }).count()), 'sem Novo cliente');
  await p.locator('table a').first().click(); await p.getByLabel(/Nome ou razão/).waitFor();
  ok(!(await p.getByRole('button', { name: /Salvar|Inativar/ }).count()) && await p.getByLabel(/Nome ou razão/).getAttribute('readonly') !== null, 'cliente somente leitura');
  await ir(p, '/produtos'); await p.locator('table a').nth(3).click(); await ver(bt(p, 'Registrar entrada'), 'pode mexer no estoque');
  await ir(p, '/pedidos'); await p.locator('table a').first().click(); await p.getByText('Itens').first().waitFor(); ok(!(await p.getByRole('button', { name: /Finalizar|Cancelar pedido|Remover/ }).count()), 'pedido somente leitura');
  // permissao retirada com a tela aberta
  const us = (await api('GET', '/usuarios/' + idUsuario, 'admin')).c; await ir(p, '/produtos');
  await api('PUT', '/usuarios/' + idUsuario, 'admin', { nome: us.nome, perfis: [], permissoes: ['PEDIDOS:VISUALIZAR'], versao: us.versao });
  await p.waitForTimeout(5200); await p.getByRole('link', { name: 'Clientes' }).click(); await ver(p.getByText('Acesso não autorizado'), 'permissao retirada: 403 tratado');
  await p.waitForTimeout(600); ok((await menu(p)).join() === 'Início,Pedidos', 'menu se atualiza', await menu(p));
  await api('PUT', '/usuarios/' + idUsuario, 'admin', { nome: us.nome, perfis: [Number(idPerfil)], permissoes: [] }); await p.context().close();
});

await bloco('CRUD de usuario: edicao simultanea, senha, desativar, reativar, excluir perfil', async () => {
  const a = await abrir('admin'), b = await abrir('admin');
  await ir(a, '/usuarios/' + idUsuario); await ir(b, '/usuarios/' + idUsuario);
  await a.getByLabel(/^Nome/).fill('José A'); await bt(a, 'Salvar alterações').click(); await ver(a.getByText('Usuário atualizado.'), 'edicao A');
  await b.getByLabel(/^Nome/).fill('José B'); await bt(b, 'Salvar alterações').click(); await ver(b.getByText(/alterado por outra pessoa/), 'edicao B recebe 409'); await foto(b, 'f-409', false); await b.context().close();
  const u = await abrir(login, { novo: true }); await ir(u, '/produtos');
  await bt(a, 'Redefinir senha').click(); const d = a.getByRole('dialog');
  await d.getByLabel(/^Nova senha/).fill(SENHA + '2'); await d.getByLabel(/Repita/).fill(SENHA + '2'); await d.getByRole('button', { name: 'Redefinir senha' }).click();
  await ver(a.getByText('Senha redefinida.'), 'senha redefinida'); senhas[login] = SENHA + '2';
  await u.getByRole('link', { name: 'Clientes' }).click(); await ver(u.getByText(/Sua sessão expirou/), 'sessao derrubada: aviso no login'); await foto(u, 'f-expirada', false);
  await u.getByLabel('Usuário').fill(login); await u.getByLabel('Senha').fill(SENHA + '2'); await u.keyboard.press('Enter'); await ver(h1(u, 'Clientes'), 'entra e continua de onde parou');
  await bt(a, 'Desativar').click(); await d.getByRole('button', { name: 'Desativar' }).dblclick(); await ver(a.getByText('Usuário desativado.'), 'desativado'); await ver(a.getByText('Inativo', { exact: true }), 'situacao');
  await u.reload(); await ver(h1(u, 'Entrar'), 'usuario desativado cai no login'); await u.context().close();
  await ir(a, '/perfis/' + idPerfil); await bt(a, 'Excluir perfil').click(); await d.getByRole('button', { name: 'Excluir' }).click(); await ver(a.getByText(/Perfil em uso por 1 usuário/), '409 perfil em uso'); await foto(a, 'f-perfil-uso', false);
  await a.keyboard.press('Escape'); ok(await d.count() === 0, 'Esc fecha'); ok(await a.evaluate(() => document.activeElement.textContent) === 'Excluir perfil', 'foco volta ao botao');
  await ir(a, '/usuarios/' + idUsuario); await bt(a, 'Reativar').click(); await d.getByRole('button', { name: 'Reativar' }).click(); await ver(a.getByText('Usuário reativado.'), 'reativado'); await a.waitForTimeout(500);
  await a.getByLabel('Estoquista ' + X).uncheck(); await bt(a, 'Salvar alterações').click(); await ver(a.getByText('Usuário atualizado.'), 'perfil desassociado');
  await ir(a, '/perfis/' + idPerfil); await bt(a, 'Excluir perfil').click(); await d.getByRole('button', { name: 'Excluir' }).click(); await ver(a.getByText('Perfil excluído.'), 'perfil excluido');
  await ir(a, '/usuarios/1'); ok(!(await a.getByRole('button', { name: /Desativar|Redefinir/ }).count()), 'sem desativar a si mesmo');
  const nome = await a.getByLabel(/^Nome/).inputValue(); await a.getByLabel(/^Nome/).fill('Administradora Nova'); await bt(a, 'Salvar alterações').click(); await ver(a.getByText('Usuário atualizado.'), 'proprio nome'); await a.waitForTimeout(800);
  const topo = await a.locator('.identidade strong').innerText(); ok(topo === 'Administradora Nova', 'cabecalho mostra o novo nome sem F5', topo);
  await a.getByLabel(/^Nome/).fill(nome); await bt(a, 'Salvar alterações').click(); await a.waitForTimeout(500); await a.context().close();
});

await bloco('cliente: duplo clique e edicao simultanea', async () => {
  const p = await abrir('vendedor'); await ir(p, '/clientes/novo'); const env = contar(p, (r) => r.method() === 'POST');
  await p.getByLabel(/Nome ou razão/).fill('Concorrente ' + X); await p.getByLabel(/CPF ou CNPJ/).fill('55' + N); await p.getByLabel(/E-mail/).fill('a@b.co');
  await bt(p, 'Cadastrar cliente').dblclick(); await ver(p.getByText('Cliente cadastrado.'), 'cadastrado'); ok(env.length === 1, 'um envio', env.length); await p.waitForTimeout(400); const id = p.url().split('/').pop();
  const a = await abrir('admin'); await ir(a, '/clientes/' + id); await ir(p, '/clientes/' + id);
  await a.getByLabel('Telefone').fill('1111-1111'); await bt(a, 'Salvar alterações').click(); await ver(a.getByText('Cliente atualizado.'), 'A muda o telefone');
  await p.getByLabel('Cidade').fill('Recife'); await bt(p, 'Salvar alterações').click(); await p.waitForTimeout(1200);
  const c = (await api('GET', '/clientes/' + id, 'admin')).c, av = await p.locator('.alerta').allInnerTexts();
  console.log('     B salvou a cidade. Banco:', { telefone: c.telefone, cidade: c.cidade }, 'aviso:', av, 'notificacao:', await p.locator('.notificacao').allInnerTexts());
  ok(c.telefone === '1111-1111' || av.length > 0, 'edicao simultanea nao apaga em silencio a alteracao alheia (cliente)');
  await a.context().close(); await p.context().close();
});

await bloco('produto: edicao simultanea, estoque muda durante a edicao, imagem', async () => {
  const s = (await api('POST', '/produtos', 'admin', { codigo: 'CC' + X, descricao: 'Concorrência ' + X, preco: 10, quantidade: 10, estoqueMinimo: 0 })).c;
  const a = await abrir('admin'), b = await abrir('admin'); await ir(a, '/produtos/' + s.id); await ir(b, '/produtos/' + s.id);
  await a.getByLabel(/Preço/).fill('99,90'); await bt(a, 'Salvar alterações').click(); await ver(a.getByText('Produto atualizado.'), 'A muda o preco');
  await b.getByLabel('Fornecedor').fill('Forn B'); await bt(b, 'Salvar alterações').click(); await b.waitForTimeout(1200);
  const c = (await api('GET', '/produtos/' + s.id, 'admin')).c, av = await b.locator('.alerta').allInnerTexts();
  console.log('     B salvou o fornecedor. Banco:', { preco: c.preco, fornecedor: c.fornecedor }, 'aviso:', av);
  ok(c.preco === 99.9 || av.length > 0, 'edicao simultanea nao apaga em silencio a alteracao alheia (produto)');
  await api('POST', `/produtos/${s.id}/saida?quantidade=1`, 'admin'); await b.getByLabel('Categoria').fill('Nova'); await bt(b, 'Salvar alterações').click(); await b.waitForTimeout(1000);
  console.log('     editar com estoque ja alterado por venda:', await b.locator('.alerta').allInnerTexts()); await foto(b, 'f-estoque-mudou', false);
  const enviar = (name, mimeType, buffer) => a.locator('input[type=file]').setInputFiles({ name, mimeType, buffer });
  await enviar('grande.png', 'image/png', Buffer.concat([Buffer.from('89504e470d0a1a0a', 'hex'), Buffer.alloc(3e6)])); await a.waitForTimeout(1500); console.log('     imagem de 3 MB:', await a.locator('.alerta').allInnerTexts());
  await enviar('x.svg', 'image/svg+xml', Buffer.from('<svg/>')); await ver(a.getByText('Escolha uma imagem PNG, JPEG ou WEBP.'), 'svg recusado');
  await enviar('ok.png', 'image/png', readFileSync(SAIDA + '/celular-login.png')); await ver(a.getByText('Imagem atualizada.'), 'imagem enviada'); await a.waitForTimeout(700);
  ok(await a.locator('.foto img').evaluate((i) => i.naturalWidth) > 0, 'imagem exibida sob a CSP'); await a.context().close(); await b.context().close();
});

await bloco('pedido completo (vendedor)', async () => {
  const p = await abrir('vendedor'); await ir(p, '/'); console.log('     menu:', await menu(p)); await foto(p, 'f-vendedor-inicio');
  await negado(p, ['/financeiro', '/usuarios', '/perfis', '/auditoria', '/produtos/novo']);
  await ir(p, '/pedidos/novo'); await bt(p, 'Criar pedido').click(); await ver(p.getByText('Escolha um cliente da lista'), 'sem cliente');
  const escolher = async (campo, texto) => { await p.getByLabel(campo).fill(texto); await p.getByRole('option').first().waitFor(); await p.keyboard.press('Enter'); };
  await escolher(/^Cliente/, 'joão conc'); await escolher('Adicionar produto', 'furadeira'); await p.getByLabel('Quantidade').waitFor(); const cad = await p.getByLabel('Valor unitário').inputValue();
  await p.getByLabel('Quantidade').fill('999'); await bt(p, 'Criar pedido').click(); await ver(p.getByText(/^Só há/), 'quantidade acima do estoque');
  await p.getByLabel('Quantidade').fill('2'); await p.getByLabel('Valor unitário').fill('100,10'); await p.getByLabel('Desconto (R$)').fill('0,20');
  console.log('     preco de cadastro:', cad, 'total:', (await p.locator('.total').innerText()).replace('\n', ' ')); await foto(p, 'f-pedido-novo');
  const env = contar(p, (r) => r.method() === 'POST'); await bt(p, 'Criar pedido').dblclick(); await ver(h1(p, /^Pedido \d+/), 'pedido criado'); ok(env.length === 1, 'um envio', env.length);
  numero = p.url().split('/').pop(); await p.locator('.total').waitFor(); ok((await p.locator('.total').innerText()).includes('200,00'), 'total 200,00');
  await escolher('Adicionar produto', 'QA-003'); await bt(p, 'Adicionar ao pedido').click(); await ver(p.getByText('Item adicionado.'), 'item adicionado');
  await p.getByRole('button', { name: /^Remover Parafuso/ }).click(); await p.getByRole('dialog').getByRole('button', { name: 'Remover' }).click(); await ver(p.getByText('Item removido.'), 'item removido');
  await bt(p, 'Finalizar pedido').click(); await p.getByRole('dialog').getByRole('button', { name: 'Finalizar' }).dblclick(); await ver(p.getByText('Pedido finalizado.'), 'finalizado'); await foto(p, 'f-pedido-fim');
  ok(!(await bt(p, 'Cancelar pedido').count()), 'sem acoes apos finalizar'); await p.context().close();
});

await bloco('financeiro e exportacoes (financeiro)', async () => {
  const p = await abrir('financeiro'); await ir(p, '/'); console.log('     menu:', await menu(p)); await negado(p, ['/usuarios', '/auditoria', '/clientes/novo', '/pedidos/novo']);
  await ir(p, '/financeiro'); let alvo;
  for (let i = 0; i < 5; i++) { alvo = p.locator('tr').filter({ has: p.getByRole('link', { name: 'Pedido ' + numero, exact: true }) }); if (await alvo.count()) break; await bt(p, 'Próxima').click(); await p.waitForTimeout(600); }
  ok((await alvo.innerText()).includes('200,00'), 'conta a receber do pedido'); await alvo.getByRole('button').click(); await p.getByRole('dialog').getByRole('button', { name: 'Registrar' }).dblclick(); await ver(p.getByText('Recebimento registrado.'), 'recebida');
  await bt(p, 'Nova conta a pagar').click(); const d = p.getByRole('dialog'); await bt(d, 'Cadastrar conta').click(); await ver(d.getByText('Informe o fornecedor'), 'validacao');
  await d.getByLabel(/Fornecedor/).fill('Água & Luz ' + X); await d.getByLabel(/Valor/).fill('1.234,56'); await d.getByLabel(/Vencimento/).fill('2020-01-01'); await bt(d, 'Cadastrar conta').click(); await ver(p.getByText('Conta a pagar cadastrada.'), 'conta cadastrada');
  await p.getByLabel('Situação').selectOption('ATRASADO'); await p.waitForTimeout(800); await ver(p.getByText('Água & Luz ' + X), 'atrasada aparece no filtro'); await foto(p, 'f-pagar');
  for (const [r, n] of [['/relatorios', /PDF/], ['/relatorios', /Excel/], ['/relatorios?aba=caixa', /PDF/]]) {
    await ir(p, r); const [dl] = await Promise.all([p.waitForEvent('download'), p.getByRole('button', { name: n }).first().click()]); const b = readFileSync(await dl.path());
    ok(['%PDF', 'PK\x03\x04'].includes(b.subarray(0, 4).toString('latin1')), `exporta ${dl.suggestedFilename()} (${b.length} bytes)`);
  }
  await p.context().close();
});

await bloco('carregando, API fora, 502, recuperacao, fim da sessao', async () => {
  let p = await abrir('admin'); await ir(p, '/clientes');
  await p.route('**/api/produtos*', async (r) => { await new Promise((k) => setTimeout(k, 1500)); await r.continue(); }); await p.getByRole('link', { name: 'Produtos' }).click(); await ver(p.getByText('Carregando...'), 'mostra carregando', 1000); await foto(p, 'f-carregando', false); await p.waitForTimeout(1800); await p.unroute('**/api/produtos*');
  await p.route('**/api/pedidos*', (r) => r.abort()); await p.getByRole('link', { name: 'Pedidos' }).click(); await ver(p.getByText(/Não foi possível falar com o servidor/), 'sem rede'); await foto(p, 'f-sem-rede', false);
  await p.unroute('**/api/pedidos*'); await bt(p, 'Tentar novamente').click(); await ver(p.getByRole('table'), 'recupera');
  await ir(p, '/clientes/novo'); await p.route('**/api/clientes', (r) => r.fulfill({ status: 502, contentType: 'text/html', body: '<html>' }));
  await p.getByLabel(/Nome ou razão/).fill('Nao perder'); await p.getByLabel(/CPF ou CNPJ/).fill('12345678901'); await p.getByLabel(/E-mail/).fill('a@b.co'); await bt(p, 'Cadastrar cliente').click();
  await ver(p.getByText(/temporariamente indisponível/), '502 ao salvar'); ok(await p.getByLabel(/Nome ou razão/).inputValue() === 'Nao perder', 'mantem o digitado'); await p.context().close();
  p = await abrir('financeiro', { expiraEm: 200 }); await p.route('**/api/auth/me', async (r) => { const x = await r.fetch(), j = await x.json(); await r.fulfill({ response: x, json: { ...j, expiraEmSegundos: 12 } }); });
  await ir(p, '/clientes'); await ver(p.getByText(/Sua sessão termina/), 'aviso de fim de sessao'); await ver(p.getByText(/Sua sessão expirou/), 'expira sozinha', 20000); ok(p.url().endsWith('/login'), 'vai ao login'); await p.context().close();
});

await bloco('troca da propria senha e 429 no login', async () => {
  let p = await abrir(login, { novo: true }); await ir(p, '/minha-conta');
  await p.getByLabel(/Senha atual/).fill('errada'); await p.getByLabel(/^Nova senha/).fill(SENHA + '3'); await p.getByLabel(/Repita/).fill(SENHA + '3'); await bt(p, 'Trocar senha').click();
  await ver(p.getByText('Senha atual incorreta'), 'senha atual errada'); ok(p.url().endsWith('/minha-conta'), 'nao derruba a sessao');
  await p.getByLabel(/Senha atual/).fill(SENHA + '2'); await bt(p, 'Trocar senha').click(); await ver(p.getByText('Senha alterada.'), 'senha alterada');
  await p.getByRole('link', { name: 'Início' }).click(); await p.reload(); await ver(h1(p, 'Início'), 'sessao atual continua'); await p.context().close();
  p = await abrir(null); await ir(p, '/login');
  for (let i = 0; i < 12; i++) { await p.getByLabel('Usuário').fill('admin'); await p.getByLabel('Senha').fill('x' + i); await bt(p, 'Entrar').click(); await p.waitForTimeout(700); if (await p.getByText(/Muitas tentativas/).count()) { console.log('     429 na tentativa', i + 1); break; } }
  await ver(p.getByText(/Muitas tentativas seguidas/), '429 com mensagem'); await foto(p, 'f-429', false);
  const b = await abrir('admin'); await ir(b, '/clientes'); ok(await h1(b, 'Clientes').isVisible(), 'quem ja entrou nao e afetado pelo 429'); await b.context().close(); await p.context().close();
});

await bloco('teclado, celular e auditoria', async () => {
  let p = await abrir('admin'); await ir(p, '/clientes'); await p.keyboard.press('Tab'); ok((await p.evaluate(() => document.activeElement.textContent)).includes('Ir para o conteúdo'), 'atalho pular para o conteudo');
  await p.keyboard.press('Tab'); console.log('     foco visivel:', await p.evaluate(() => { const s = getComputedStyle(document.activeElement); return `${s.outlineStyle} ${s.outlineWidth} ${s.boxShadow.slice(0, 50)}`; }));
  await ir(p, '/auditoria?operacao=LOGIN&resultado=FALHA'); await p.getByRole('button', { name: /Ver detalhes/ }).first().click(); await ver(p.getByRole('dialog').getByText('Código de resposta'), 'detalhe'); await p.waitForTimeout(500); await foto(p, 'f-auditoria-detalhe', false);
  ok(await p.getByRole('dialog').getByRole('button').count() === 1, 'detalhe so tem Fechar'); await p.keyboard.press('Escape');
  const texto = async () => (await p.locator('main').innerText()).slice(0, 260).replace(/\n+/g, ' | ');
  await ir(p, '/auditoria?operacao=XX'); await foto(p, 'f-auditoria-filtro-invalido', false); console.log('     filtro invalido no endereco:', await texto());
  await ir(p, '/?dataInicio=abc&dataFim=2026-99-99'); console.log('     periodo invalido:', await texto());
  await ir(p, '/clientes?pagina=999'); console.log('     pagina alem do fim:', await texto()); await p.context().close();
  p = await abrir('admin', { w: 375, h: 740, celular: true }); await ir(p, '/'); await bt(p, 'Abrir menu').click(); await p.waitForTimeout(400); await foto(p, 'f-celular-menu', false); await p.getByRole('link', { name: 'Auditoria' }).click(); await ver(h1(p, 'Auditoria'), 'menu do celular navega');
  await ir(p, '/pedidos/novo'); await p.getByLabel('Adicionar produto').fill('furadeira'); await p.getByRole('option').first().click(); await p.waitForTimeout(400); await foto(p, 'f-celular-item'); await p.context().close();
});

console.log('\nconsole:', [...new Set(console_)].filter((x) => !/Failed to load resource/.test(x)).join('\n') || 'limpo (fora respostas 4xx/5xx esperadas)', '\nFALHAS', falhas);
await nav.close();
