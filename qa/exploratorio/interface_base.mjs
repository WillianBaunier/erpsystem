// Apoio dos testes de navegador. Variaveis: PW (pasta node_modules com playwright-core), UI, API, SAIDA (capturas).
import { createRequire } from 'node:module';
export const { chromium } = createRequire(process.env.PW + '/x.js')('playwright-core');
export const UI = process.env.UI ?? 'http://127.0.0.1:18081', API = process.env.API ?? 'http://127.0.0.1:18080/api', SAIDA = process.env.SAIDA;
export const nav = await chromium.launch({ channel: 'chrome', headless: true });
export const console_ = []; export let falhas = 0;
const t = {};
export const ok = (c, m, extra = '') => { if (!c) falhas++; console.log(c ? 'ok   ' : 'FALHA', m, c ? '' : extra); return c; };
export const ver = async (loc, m, ms = 6000) => { try { await loc.first().waitFor({ timeout: ms }); return ok(true, m); } catch { const p = loc.page(); await p.screenshot({ path: `${SAIDA}/falha-${falhas}.png`, fullPage: true }); return ok(false, m, `(falha-${falhas - 0}.png) ${p.url()}`); } };
export const api = async (metodo, cam, quem, corpo) => { const r = await fetch(API + cam, { method: metodo, headers: { 'Content-Type': 'application/json', ...(quem && { Authorization: 'Bearer ' + (await entrarApi(quem)).token }) }, body: corpo && JSON.stringify(corpo) }); return { s: r.status, c: await r.json().catch(() => null) }; };
export const senhas = {};
export async function entrarApi(login, novo) { if (novo || !t[login]) { const r = await fetch(API + '/auth/login', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ login, senha: senhas[login] ?? login + '123' }) }); const c = await r.json(); if (!r.ok) throw new Error(login + JSON.stringify(c)); t[login] = c; } return t[login]; }
/** Abre um contexto ja autenticado (sem gastar o limite de login do Nginx). */
export async function abrir(login, { w = 1366, h = 850, celular = false, expiraEm, novo, fuso = 'America/Sao_Paulo' } = {}) {
  const ctx = await nav.newContext({ viewport: { width: w, height: h }, locale: 'pt-BR', timezoneId: fuso, hasTouch: celular, isMobile: celular, acceptDownloads: true });
  if (login) { const { token, expiraEmSegundos, ...usuario } = await entrarApi(login, novo);
    await ctx.addInitScript(([s]) => { if (!sessionStorage.getItem('qa')) { sessionStorage.setItem('qa', '1'); sessionStorage.setItem('erp.sessao', JSON.stringify(s)); } }, [{ token, expiraEm: Date.now() + (expiraEm ?? expiraEmSegundos) * 1000, usuario }]); }
  const p = await ctx.newPage();
  p.on('console', (m) => ['error', 'warning'].includes(m.type()) && console_.push(`[${login}] ${m.text()} @${p.url()}`)); p.on('pageerror', (e) => console_.push(`[${login}] EXCECAO ${e.message} @${p.url()}`));
  return p;
}
export const ir = async (p, rota) => { await p.goto(UI + rota); await p.waitForLoadState('networkidle'); };
export const foto = (p, n, inteira = true) => p.screenshot({ path: `${SAIDA}/${n}.png`, fullPage: inteira });
