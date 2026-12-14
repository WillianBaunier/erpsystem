// Enderecos do tipo //host abertos sem sessao: o login nao pode levar a outro site nem quebrar a tela.
// O host usado nao existe (.invalid) e qualquer saida da origem e bloqueada pelo teste.
import { abrir, console_, falhas, foto, ir, nav, ok, UI } from './interface_base.mjs';

for (const caminho of ['//outro.invalid', '//outro.invalid/clientes', '/%5Coutro.invalid', '/.//outro.invalid', '/%2F/outro.invalid']) {
  const p = await abrir(null);
  const saidas = [];
  await p.route((u) => !u.href.startsWith(UI), (r) => { saidas.push(r.request().url()); return r.abort(); });
  await p.goto(UI + caminho).catch((e) => console.log('     goto:', e.message.split('\n')[0]));
  await p.waitForTimeout(800);
  const formulario = await p.getByLabel('Usuário').isVisible();
  if (formulario) {
    await p.getByLabel('Usuário').fill('admin'); await p.getByLabel('Senha').fill('admin123'); await p.keyboard.press('Enter');
    await p.waitForTimeout(1500);
  }
  const texto = (await p.locator('body').innerText().catch(() => '')).replace(/\s+/g, ' ');
  ok(formulario && saidas.length === 0 && /Sair|Página não encontrada/.test(texto), `sem sessao em ${caminho}`, JSON.stringify({ formulario, saidas, url: p.url(), texto }));
  await foto(p, 'r-' + caminho.replace(/\W+/g, '_'), false);
  await p.context().close();
}
const p = await abrir('admin');
await ir(p, '//outro.invalid'); ok(await p.getByText('Página não encontrada').isVisible(), 'com sessao mostra pagina nao encontrada', (await p.locator('body').innerText()).slice(0, 200));
console.log('console:', [...new Set(console_)].join('\n') || 'limpo', '\nFALHAS', falhas);
await nav.close();
