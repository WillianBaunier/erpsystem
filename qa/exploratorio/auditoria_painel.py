"""Auditoria e dashboards conferidos com SQL direto. Uso: auditoria_painel.py <classpath_jdbc> <Sql.java> <banco> <url_nginx>
Inclui registros de borda (virada de dia) direto no banco: use somente em banco descartavel."""
import datetime, json, subprocess, sys, uuid
from http_ import req, token
sys.stdout.reconfigure(encoding="utf8")
CP, SQLJ, BANCO, NG = sys.argv[1:5]
JAVA = r"C:/Program Files/Java/jdk-21.0.11/bin/java"
X = uuid.uuid4().hex[:6]
for quem in ("admin", "vendedor", "financeiro"):
    token(quem)  # os logins nao podem se misturar aos registros conferidos
erros = []


def sql(q):
    r = subprocess.run([JAVA, "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-cp", CP, SQLJ, BANCO, q], capture_output=True, text=True, encoding="utf8", errors="replace")
    return [l.rstrip(" |").split(" | ") for l in r.stdout.splitlines()] if r.returncode == 0 else "ERRO " + r.stderr.split("\n")[0][:200]


def ok(nome, cond, extra=""):
    print("ok   " if cond else "FALHA", nome, "" if cond else str(extra)[:600])
    if not cond:
        erros.append(nome)


def a(m, p, c=None, q="admin", **kw):
    if c is None and m in ("POST", "PUT") and "raw" not in kw:
        kw["raw"] = b""
    s, b, _ = req(m, "/api" + p, c, q, **kw)
    try:
        b = json.loads(b)
    except Exception:
        pass
    return s, b


def ult(n=1):
    return a("GET", f"/auditoria?tamanho={n}")[1]["conteudo"]


def espera(nome, acao, operacao, modulo, resultado, usuario="admin", **campos):
    antes = ult()[0]["id"] if ult() else 0
    r = acao()
    d = [x for x in ult(5) if x["id"] > antes]
    certo = len(d) == 1 and (d[0]["operacao"], d[0]["modulo"], d[0]["resultado"], d[0].get("usuarioLogin")) == (operacao, modulo, resultado, usuario)
    if certo:
        det = a("GET", f"/auditoria/{d[0]['id']}")[1]
        certo = all(str(v) in str(det.get(k)) for k, v in campos.items())
        d = [det]
    ok(f"{nome} [{r[0]}]", certo, d)
    return r[1]


c = {"nome": "Cli " + X, "cpfCnpj": str(uuid.uuid4().int)[:11], "email": "c@ex.com"}
cli = espera("incluir cliente", lambda: a("POST", "/clientes", c), "INCLUIR", "CLIENTES", "SUCESSO", recurso=c["nome"], ip="127.0.0.1")
espera("cliente duplicado", lambda: a("POST", "/clientes", c), "INCLUIR", "CLIENTES", "FALHA", statusHttp=409)
espera("cliente invalido", lambda: a("POST", "/clientes", {}), "INCLUIR", "CLIENTES", "FALHA", statusHttp=400)
espera("json quebrado", lambda: a("POST", "/clientes", raw=b"{oi"), "INCLUIR", "CLIENTES", "FALHA", statusHttp=400)
espera("editar cliente", lambda: a("PUT", f"/clientes/{cli['id']}", {**c, "cidade": "Jaú"}), "EDITAR", "CLIENTES", "SUCESSO")
espera("ver cliente", lambda: a("GET", f"/clientes/{cli['id']}"), "VISUALIZAR", "CLIENTES", "SUCESSO")
n0 = sql("select count(*) from auditoria")[0][0]
for _ in range(5): a("GET", f"/clientes/{cli['id']}")
for p in ("/dashboard", "/auditoria", "/auditoria/indicadores", "/auditoria/1", "/auth/me", "/perfis/catalogo"): a("GET", p)
ok("releituras e paineis nao geram registro", sql("select count(*) from auditoria")[0][0] == n0)
espera("cliente inexistente", lambda: a("GET", f"/clientes/{10**8 + int(X, 16)}"), "VISUALIZAR", "CLIENTES", "FALHA", statusHttp=404)
prod = espera("incluir produto", lambda: a("POST", "/produtos", {"codigo": "P" + X, "descricao": "Parafuso ção", "preco": 10, "quantidade": 5, "estoqueMinimo": 1}), "INCLUIR", "PRODUTOS", "SUCESSO")
espera("entrada", lambda: a("POST", f"/produtos/{prod['id']}/entrada?quantidade=3"), "EDITAR", "PRODUTOS", "SUCESSO", detalhes="quantidade: 3")
espera("saida maior que estoque", lambda: a("POST", f"/produtos/{prod['id']}/saida?quantidade=99"), "EDITAR", "PRODUTOS", "FALHA", detalhes="Motivo")
ped = espera("pedido (vendedor)", lambda: a("POST", "/pedidos", {"clienteId": cli["id"], "itens": [{"produtoId": prod["id"], "quantidade": 8}]}, "vendedor"), "INCLUIR", "PEDIDOS", "SUCESSO", "vendedor")
a("POST", f"/produtos/{prod['id']}/saida?quantidade=1")
fin0 = sql("select count(*) from financeiro")
espera("finalizar com rollback", lambda: a("POST", f"/pedidos/{ped['numero']}/finalizar", q="vendedor"), "EDITAR", "PEDIDOS", "FALHA", "vendedor")
ok("rollback nao deixou restos", sql(f"select status from pedido where numero={ped['numero']}") == [["ABERTO"]] and sql("select count(*) from financeiro") == fin0 and sql(f"select quantidade from produto where id={prod['id']}") == [["7"]])
a("POST", f"/produtos/{prod['id']}/entrada?quantidade=1")
espera("finalizar", lambda: a("POST", f"/pedidos/{ped['numero']}/finalizar", q="vendedor"), "EDITAR", "PEDIDOS", "SUCESSO", "vendedor", recurso=f"Pedido {ped['numero']}")
a("POST", f"/produtos/{prod['id']}/entrada?quantidade=2")
p2 = a("POST", "/pedidos", {"clienteId": cli["id"], "itens": [{"produtoId": prod["id"], "quantidade": 1}]})[1]
espera("cancelar pedido", lambda: a("POST", f"/pedidos/{p2['numero']}/cancelar"), "EXCLUIR", "PEDIDOS", "SUCESSO")
cp = espera("conta a pagar", lambda: a("POST", "/financeiro/contas-pagar", {"fornecedor": "F", "valor": 12.5, "vencimento": "2030-01-01"}, "financeiro"), "INCLUIR", "FINANCEIRO", "SUCESSO", "financeiro")
espera("pagar", lambda: a("POST", f"/financeiro/{cp['id']}/pagar", q="financeiro"), "EDITAR", "FINANCEIRO", "SUCESSO", "financeiro")
espera("pagar de novo", lambda: a("POST", f"/financeiro/{cp['id']}/pagar", q="financeiro"), "EDITAR", "FINANCEIRO", "FALHA", "financeiro")
hoje = datetime.date.today()
per = f"dataInicio={hoje}&dataFim={hoje}"
for f in ("produtos-vendidos/pdf", "produtos-vendidos/excel", "fluxo-caixa/pdf"):
    for i in range(2): espera(f"exportar {f} #{i+1}", lambda: a("GET", f"/relatorios/{f}?{per}"), "EXPORTAR", "RELATORIO_FINANCEIRO" if "caixa" in f else "RELATORIO_VENDAS", "SUCESSO")
for i in range(2): espera(f"negado 403 #{i+1}", lambda: a("GET", "/usuarios", q="vendedor"), "VISUALIZAR", "USUARIOS", "NEGADO", "vendedor", statusHttp=403)
espera("excluir cliente", lambda: a("DELETE", f"/clientes/{cli['id']}"), "EXCLUIR", "CLIENTES", "SUCESSO")
pf = espera("perfil", lambda: a("POST", "/perfis", {"nome": "Aud " + X, "permissoes": ["CLIENTES:VISUALIZAR"]}), "INCLUIR", "PERFIS", "SUCESSO", detalhes="CLIENTES:VISUALIZAR")
espera("perfil editado", lambda: a("PUT", f"/perfis/{pf['id']}", {"nome": "Aud " + X, "permissoes": ["PRODUTOS:VISUALIZAR"]}), "EDITAR", "PERFIS", "SUCESSO", detalhes="→")
SEN = "Segredo#" + X + "9"
us = espera("usuario", lambda: a("POST", "/usuarios", {"nome": "Aud", "login": "aud" + X, "senha": SEN, "perfis": [pf["id"]], "permissoes": []}), "INCLUIR", "USUARIOS", "SUCESSO", recurso="aud" + X)
espera("perfil em uso", lambda: a("DELETE", f"/perfis/{pf['id']}"), "EXCLUIR", "PERFIS", "FALHA", statusHttp=409)
espera("redefinir senha", lambda: a("POST", f"/usuarios/{us['id']}/senha", {"novaSenha": SEN + "x"}), "EDITAR", "USUARIOS", "SUCESSO")
log = lambda l, s_, **kw: (lambda r: (r[0], json.loads(r[1])))(req("POST", "/api/auth/login", {"login": l, "senha": s_}, **kw))
tk = espera("login", lambda: log("aud" + X, SEN + "x"), "LOGIN", "AUTENTICACAO", "SUCESSO", "aud" + X)["token"]
espera("login senha errada", lambda: log("aud" + X, SEN), "LOGIN", "AUTENTICACAO", "FALHA", "aud" + X)
for nome, l in (("xss", "<img src=x onerror=alert(1)>"), ("senha no lugar do login", SEN), ("emoji", "a😀bcdef"), ("emoji inicial", "😀😀😀"), ("surrogate solto", "ab\ud800cdefgh"), ("longo", "z" * 5000), ("nulo", "ab\0cd")):
    antes = ult()[0]["id"]; r = log(l, "x"); novos = [x for x in ult(3) if x["id"] > antes]
    ok(f"login inexistente auditado: {nome} [{r[0]}]", len(novos) == 1, novos); print("      ", novos and novos[0].get("detalhes"))
espera("logout", lambda: (req("POST", "/api/auth/logout", raw=b"", headers={"Authorization": "Bearer " + tk})[0], None), "LOGOUT", "AUTENTICACAO", "SUCESSO", "aud" + X)
espera("desativar", lambda: a("DELETE", f"/usuarios/{us['id']}"), "EXCLUIR", "USUARIOS", "SUCESSO")
print("== texto no limite de corte da auditoria (emoji partido)")
for tam in (194, 195, 196, 197):
    r = None
    antes = ult()[0]["id"]; r = a("POST", "/produtos", {"codigo": f"{X}{tam}", "descricao": "d" * tam + "😀"[:1] + "z", "preco": 1, "quantidade": 0, "estoqueMinimo": 0})
    nv = [x for x in ult(3) if x["id"] > antes]; ok(f"descricao {tam}+emoji [{r[0]}]", len(nv) == 1, nv)
print("== dados sensiveis"); t = sql("select string_agg(concat_ws('|',acao,recurso,detalhes,caminho),'~') from auditoria")[0][0]
ok("sem senha, token, documento ou e-mail", not any(v in t for v in (SEN, "eyJ", c["cpfCnpj"], c["email"])))
print("== IP")
for base, nome, hdr, esperado in ((None, "direto, X-Forwarded-For forjado", {"X-Forwarded-For": "6.6.6.6"}, "127.0.0.1"), (NG, "via Nginx, X-Real-IP e XFF forjados", {"X-Real-IP": "6.6.6.6", "X-Forwarded-For": "7.7.7.7"}, "127.0.0.1")):
    s = req("POST", "/api/produtos", {}, "admin", headers=hdr, base=base)[0]; ok(f"{nome} [{s}]", ult()[0]["ip"] == esperado, ult()[0])
print("== somente leitura")
for q in ("update auditoria set resultado='SUCESSO'", "delete from auditoria", "truncate auditoria", "delete from auditoria where false"):
    r = sql(q); ok(q, str(r).startswith("ERRO") and "somente leitura" in r, r)
for m in ("POST", "PUT", "DELETE", "PATCH"):
    ok(f"{m} 405", a(m, "/auditoria")[0] == 405 and a(m, "/auditoria/1")[0] == 405)
print("== virada do dia e filtros (fuso America/Sao_Paulo)")
ins = "insert into auditoria(data_hora,usuario_id,usuario_login,operacao,modulo,acao,resultado,status_http,metodo,caminho) values ('{}',777,'borda" + X + "','{}','CLIENTES','t','{}',200,'GET','/t')"
for d, o, r in (("2026-11-09 23:59:59.999-03", "VISUALIZAR", "SUCESSO"), ("2026-11-10 00:00:00-03", "INCLUIR", "SUCESSO"), ("2026-11-10 22:30:00-03", "EDITAR", "SUCESSO"), ("2026-11-10 23:59:59.999999-03", "EXCLUIR", "FALHA"), ("2026-11-11 00:00:00-03", "VISUALIZAR", "SUCESSO")):
    sql(ins.format(d, o, r))
conta = lambda extra: a("GET", "/auditoria?usuario=borda" + X + extra)[1]["totalElementos"]
ok("dia 10 tem 3", conta("&dataInicio=2026-11-10&dataFim=2026-11-10") == 3); ok("dia 9 tem 1", conta("&dataFim=2026-11-09") == 1); ok("a partir do 11 tem 1", conta("&dataInicio=2026-11-11") == 1)
ok("combinado", conta("&dataInicio=2026-11-10&dataFim=2026-11-10&operacao=EXCLUIR&modulo=CLIENTES&resultado=FALHA") == 1 and conta("&operacao=EXCLUIR&modulo=PRODUTOS") == 0)
for q_, e in (("operacao=XX", 400), ("modulo=XX", 400), ("resultado=x", 400), ("dataInicio=10/11/2026", 400), ("dataInicio=2026-11-11&dataFim=2026-11-10", 400), ("pagina=-1", 400), ("tamanho=0", 400), ("usuario=%25", 200), ("usuario='%20OR%201=1--", 200), ("pagina=999999999", 400)):
    r = a("GET", "/auditoria?" + q_); ok(f"{q_} -> {r[0]}", r[0] < 500, r); print("       ", str(r[1])[:130])
print("== painel x SQL")
for ini, fim in ((hoje, hoje), (hoje - datetime.timedelta(29), hoje), (datetime.date(2026, 11, 10), datetime.date(2026, 11, 10)), (datetime.date(2026, 11, 9), datetime.date(2026, 11, 11)), (datetime.date(2020, 1, 1), datetime.date(2020, 1, 31))):
    q_ = f"dataInicio={ini}&dataFim={fim}"
    d = a("GET", "/dashboard?" + q_)[1]
    W = f"(data_hora at time zone 'America/Sao_Paulo')::date between '{ini}' and '{fim}'"
    U = f"from auditoria where {W} and resultado='SUCESSO' and modulo<>'AUTENTICACAO'"
    op = d["operacoes"]
    b = sql(f"select count(*) filter (where operacao in('VISUALIZAR','EXPORTAR')), count(*) filter (where operacao in('INCLUIR','EDITAR','EXCLUIR')), count(distinct usuario_id) {U}")[0]
    ok(f"{ini}..{fim} operacoes {op}", [str(op["consultas"]), str(op["alteracoes"]), str(d["usuarios"]["comAtividade"])] == b and op["total"] == op["consultas"] + op["alteracoes"], b)
    b = sql(f"select count(*) filter (where operacao='LOGIN' and resultado='SUCESSO'), count(*) filter (where resultado='FALHA'), count(*) filter (where resultado='NEGADO') from auditoria where {W}")[0]
    ok("   logins, falhas, negados", [str(op["logins"]), str(op["falhas"]), str(op["negados"])] == b, (op, b))
    b = {l[0]: l[1:] for l in sql(f"select modulo, count(*) filter (where operacao in('VISUALIZAR','EXPORTAR')), count(*) filter (where operacao in('INCLUIR','EDITAR','EXCLUIR')) {U} group by 1")}
    ok("   por modulo", {m["chave"]: [str(m["consultas"]), str(m["alteracoes"])] for m in d["porModulo"]} == b, (d["porModulo"], b))
    b = {l[0]: l[1] for l in sql(f"select (data_hora at time zone 'America/Sao_Paulo')::date, count(*) {U} group by 1")}
    ok("   por dia, com dias vazios", len(d["porDia"]) == (fim - ini).days + 1 and {x["chave"]: str(x["consultas"] + x["alteracoes"]) for x in d["porDia"] if x["consultas"] + x["alteracoes"]} == b, b)
    i = a("GET", "/auditoria/indicadores?" + q_)[1]
    b = sql(f"select count(*), count(*) filter (where resultado='SUCESSO'), count(*) filter (where resultado='FALHA'), count(*) filter (where resultado='NEGADO'), count(distinct usuario_id), count(distinct ip), count(*) filter (where operacao='LOGIN' and resultado<>'SUCESSO') from auditoria where {W}")[0]
    tt = i["total"]; ok("   indicadores da auditoria", [str(x) for x in (tt["total"], tt["sucesso"], tt["falha"], tt["negado"], i["usuarios"], i["enderecosIp"], i["loginsRecusados"])] == b, (tt, b))
    ok("   soma por modulo/operacao/dia = total", all(sum(x["total"] for x in i[k]) == tt["total"] for k in ("porModulo", "porOperacao", "porDia")))
b = sql("select (select count(*) from usuario where ativo),(select count(*) from usuario where not ativo),(select count(*) from cliente where status='ATIVO'),(select count(*) from produto where ativo),(select count(*) from produto where ativo and quantidade<=estoque_minimo)")[0]
d = a("GET", "/dashboard?" + per)[1]; n = d["negocio"]
ok(f"usuarios e negocio {d['usuarios']} {n}", [str(x) for x in (d["usuarios"]["ativos"], d["usuarios"]["inativos"], n["clientesAtivos"], n["produtosAtivos"], n["produtosEstoqueBaixo"])] == b, b)
b = sql(f"select (select count(*) from pedido where status='FINALIZADO' and data::date='{hoje}'),(select coalesce(sum(valor_total),0) from pedido where status='FINALIZADO' and data::date='{hoje}'),(select coalesce(sum(valor),0) from financeiro where status='PAGO' and tipo='A_PAGAR' and data_pagamento::date='{hoje}')")[0]
ok("faturamento e caixa", [float(x) for x in b] == [n["pedidosFinalizados"], n["totalFaturado"], n["saidasCaixa"]], (b, n))
print("\nTOTAL DE FALHAS:", len(erros), erros)
