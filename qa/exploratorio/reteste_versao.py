"""BUG-14 e BUG-15 pela API: conferencia de versao de clientes e produtos, estoque e concorrencia.
Uso: reteste_versao.py   (API em QA_BASE; usar somente em banco descartavel)"""
import json, sys, uuid
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
from http_ import req, token
sys.stdout.reconfigure(encoding="utf8")
X = uuid.uuid4().hex[:6]
PNG = bytes.fromhex("89504e470d0a1a0a") + b"\0" * 64
erros = []
for q in ("admin", "vendedor"):
    token(q)


def a(m, p, c=None, q="admin", **kw):
    if c is None and m in ("POST", "PUT") and "raw" not in kw:
        kw["raw"] = b""
    s, b, _ = req(m, "/api" + p, c, q, **kw)
    try:
        return s, json.loads(b)
    except Exception:
        return s, b


def ok(nome, cond, extra=""):
    print("ok   " if cond else "FALHA", nome, "" if cond else str(extra)[:500])
    if not cond:
        erros.append(nome)


def produto(qtd=20, **k):
    s, b = a("POST", "/produtos", {"codigo": "V" + uuid.uuid4().hex[:10], "descricao": "Versão", "preco": 10, "quantidade": qtd, "estoqueMinimo": 1, **k})
    assert s == 201, (s, b)
    return b


def cliente():
    s, b = a("POST", "/clientes", {"nome": "Cli Versão", "cpfCnpj": str(uuid.uuid4().int)[:11], "email": "v@ex.com"})
    assert s == 201, (s, b)
    return b


def corpo(d, **k):
    c = {x: d.get(x) for x in ("codigo", "descricao", "categoria", "fornecedor", "preco", "estoqueMinimo", "ativo", "nome", "cpfCnpj", "email", "telefone", "endereco", "cidade", "estado", "cep", "versao") if d.get(x) is not None}
    return {**{x: v for x, v in c.items() if x not in k}, **k}


def vender(cli, pid, n=1):
    s, p = a("POST", "/pedidos", {"clienteId": cli, "itens": [{"produtoId": pid, "quantidade": n}]}, "vendedor")
    assert s == 201, (s, p)
    return a("POST", f"/pedidos/{p['numero']}/finalizar", q="vendedor")


CLI = cliente()["id"]
print("-- respostas trazem versao")
p, c = produto(), cliente()
for r, d in (("produtos", p), ("clientes", c)):
    g = a("GET", f"/{r}/{d['id']}")[1]
    l = [x for x in a("GET", f"/{r}?busca={d.get('codigo') or d['cpfCnpj']}")[1]["conteudo"] if x["id"] == d["id"]]
    ok(f"{r}: versao no POST, GET e na lista, iguais", d.get("versao") == g.get("versao") == l[0].get("versao") is not None, (d, g, l))

print("-- conflito real e edicoes seguidas")
for r, d, campo, outro in (("produtos", produto(), "fornecedor", "categoria"), ("clientes", cliente(), "telefone", "cidade")):
    u = f"/{r}/{d['id']}"
    s1, b1 = a("PUT", u, corpo(d, **{campo: "111"}))
    s2, b2 = a("PUT", u, corpo(d, **{outro: "BBB"}))
    g = a("GET", u)[1]
    ok(f"{r}: A=200, B com versao antiga=409, valor de A mantido", s1 == 200 and s2 == 409 and g.get(campo) == "111" and g.get(outro) is None, (s1, s2, b2, g))
    print("     ", b2.get("mensagem"))
    ok(f"{r}: versao do PUT = versao do GET e aumentou", b1["versao"] == g["versao"] == d["versao"] + 1, (d["versao"], b1["versao"], g["versao"]))
    s3, b3 = a("PUT", u, corpo(b1, **{outro: "CCC"}))
    s4, b4 = a("PUT", u, corpo(b3, **{outro: "DDD"}))
    ok(f"{r}: duas edicoes seguidas com a versao devolvida", (s3, s4) == (200, 200), (b3, b4))
    s5, b5 = a("PUT", u, corpo(b4, **{campo: "222", "versao": a("GET", u)[1]["versao"]}))
    ok(f"{r}: recarregar e salvar", s5 == 200 and b5[campo] == "222" and b5[outro] == "DDD", b5)
    print("-- valores de versao:", r)
    v = b5["versao"]
    sem = {k: x for k, x in corpo(b5).items() if k != "versao"}
    ok("sem versao = 200", a("PUT", u, sem)[0] == 200)
    ok("versao nula = 200", a("PUT", u, {**sem, "versao": None})[0] == 200)
    v = a("GET", u)[1]["versao"]
    for nome, val, esp in (("negativa", -1, 409), ("futura", v + 50, 409), ("texto", "abc", 400), ("vazia", "", (200, 400)), ("decimal", 1.5, 400), ("enorme", 10**30, 400), ("booleano", True, 400), ("lista", [v], (200, 400)), ("texto numerico", str(v), 200)):
        s, b = a("PUT", u, {**sem, "versao": val})
        ok(f"versao {nome} = {esp}", s in (esp if isinstance(esp, tuple) else (esp,)), (s, b))
        if s != 200 or nome in ("vazia", "lista"):
            print("     ", nome, s, (b.get("mensagem") or b)[:140] if isinstance(b, dict) else b[:140])
    d2 = a("GET", u)[1]
    s, b = a("PUT", u, corpo(d2, id=999999, status="INATIVO", estoqueBaixo=True))
    ok(f"{r}: id e situacao no corpo nao mudam o registro", s == 200 and b["id"] == d["id"] and b.get("status", "ATIVO") == "ATIVO", b)

print("-- so o estoque ou a imagem mudou")
for nome, f in (("venda", lambda i: vender(CLI, i, 3)), ("entrada", lambda i: a("POST", f"/produtos/{i}/entrada?quantidade=4")), ("saida", lambda i: a("POST", f"/produtos/{i}/saida?quantidade=5")),
                ("imagem", lambda i: a("POST", f"/produtos/{i}/imagem", raw=PNG, ctype="image/png"))):
    d = produto()
    s0, r0 = f(d["id"])
    antes = a("GET", f"/produtos/{d['id']}")[1]
    s, b = a("PUT", f"/produtos/{d['id']}", corpo(d, preco=15.5))
    dep = a("GET", f"/produtos/{d['id']}")[1]
    ok(f"{nome}: versao igual, edicao 200, estoque preservado ({antes['quantidade']})", s0 == 200 and antes["versao"] == d["versao"] and s == 200 and dep["preco"] == 15.5 and dep["quantidade"] == antes["quantidade"] == b["quantidade"] and dep.get("imagemUrl") == antes.get("imagemUrl"), (s0, r0, antes, s, b))
    d = produto()
    a("PUT", f"/produtos/{d['id']}", corpo(d, categoria="Alheia"))
    f(d["id"])
    s, b = a("PUT", f"/produtos/{d['id']}", corpo(d, fornecedor="Meu"))
    g = a("GET", f"/produtos/{d['id']}")[1]
    ok(f"{nome} E cadastro mudaram: 409, nada gravado", s == 409 and g["categoria"] == "Alheia" and not g.get("fornecedor"), (s, b, g))

print("-- quantidade")
d = produto()
u = f"/produtos/{d['id']}"
for nome, q, esp in (("ausente", None, 200), ("igual", 20, 200), ("diferente", 21, 422), ("zero", 0, 422), ("negativa", -1, 400), ("texto", "x", 400)):
    d = a("GET", u)[1]
    s, b = a("PUT", u, corpo(d) if q is None else corpo(d, quantidade=q))
    ok(f"PUT quantidade {nome} = {esp}, estoque segue 20", s == esp and a("GET", u)[1]["quantidade"] == 20, (s, b))
    if s >= 400:
        print("     ", s, b.get("mensagem"), b.get("detalhes") or b.get("erros") or "")
s, b = a("PUT", u, corpo(a("GET", u)[1], quantidade=None))
ok("PUT quantidade null explicito = 200", s == 200 and b["quantidade"] == 20, (s, b))
base = {"codigo": "SQ" + X, "descricao": "x", "preco": 1, "estoqueMinimo": 0}
for nome, c_ in (("sem quantidade", base), ("quantidade null", {**base, "quantidade": None}), ("quantidade negativa", {**base, "quantidade": -3})):
    s, b = a("POST", "/produtos", c_)
    ok(f"POST {nome} = 400", s == 400 and "quantidade" in json.dumps(b), (s, b))
s, b = a("POST", "/produtos", {**base, "quantidade": 0, "versao": 77})
ok("POST com versao no corpo e ignorada", s == 201 and b["versao"] == 0, (s, b))
s, b = a("POST", "/produtos", {"quantidade": 1})
ok("POST: demais validacoes seguem valendo com o grupo Cadastro", s == 400 and all(k in json.dumps(b) for k in ("codigo", "descricao", "preco", "estoqueMinimo")), (s, b))

print("-- prioridade: conflito antes de codigo repetido; codigo repetido com versao atual")
d, e = produto(), produto()
s, b = a("PUT", f"/produtos/{d['id']}", corpo(d, codigo=e["codigo"]))
ok("codigo repetido = 409 com mensagem propria", s == 409 and "codigo" in b["mensagem"], b)
ok("versao nao sobe quando a edicao falha", a("GET", f"/produtos/{d['id']}")[1]["versao"] == d["versao"])

print("-- inativar cliente")
c = cliente()
s, _ = a("DELETE", f"/clientes/{c['id']}")
g = a("GET", f"/clientes/{c['id']}")[1]
s2, b2 = a("PUT", f"/clientes/{c['id']}", corpo(c, cidade="X"))
s3, b3 = a("PUT", f"/clientes/{c['id']}", corpo(g, cidade="X"))
ok("inativar muda a versao: antiga 409, nova 200 e segue inativo", s in (200, 204) and g["versao"] == c["versao"] + 1 and s2 == 409 and s3 == 200 and b3["status"] == "INATIVO", (s, g, s2, b2, s3, b3))

print("-- concorrencia")
for r, criar in (("produtos", produto), ("clientes", cliente)):
    tot, msgs = Counter(), Counter()
    ruins = 0
    for _ in range(12):
        d = criar()
        with ThreadPoolExecutor(8) as ex:
            rs = list(ex.map(lambda i: (i, *a("PUT", f"/{r}/{d['id']}", corpo(d, **({"fornecedor": f"F{i}"} if r == "produtos" else {"cidade": f"F{i}"})))), range(8)))
        tot.update(s for _, s, _ in rs)
        msgs.update(b.get("mensagem") for _, s, b in rs if s != 200)
        g = a("GET", f"/{r}/{d['id']}")[1]
        venc = [f"F{i}" for i, s, _ in rs if s == 200]
        ruins += len(venc) != 1 or (g.get("fornecedor") or g.get("cidade")) != venc[0] or g["versao"] != d["versao"] + 1
    ok(f"{r}: 12 rodadas x 8 edicoes com a mesma versao: so uma vence", ruins == 0 and set(tot) == {200, 409}, tot)
    print("     ", dict(tot), dict(msgs))

d = produto(500)
u = f"/produtos/{d['id']}"


def editar(i):
    g = a("GET", u)[1]
    s, b = a("PUT", u, corpo(g, fornecedor=f"E{i}"))
    return "edicao", s, b


def mov(i):
    if i % 3 == 0:
        return ("venda", *vender(CLI, d["id"], 2))
    if i % 3 == 1:
        return ("entrada", *a("POST", f"{u}/entrada?quantidade=3"))
    return ("saida", *a("POST", f"{u}/saida?quantidade=1"))


with ThreadPoolExecutor(6) as ex:
    rs = list(ex.map(lambda i: editar(i) if i % 2 else mov(i // 2), range(120)))
cont = Counter((n, s) for n, s, _ in rs)
g = a("GET", u)[1]
esp = 500 - 2 * cont["venda", 200] + 3 * cont["entrada", 200] - cont["saida", 200]
ok("edicao x venda x entrada x saida: estoque = soma das operacoes aceitas", g["quantidade"] == esp, (g["quantidade"], esp))
ok("versao = numero de edicoes aceitas (nenhuma perdida)", g["versao"] == d["versao"] + cont["edicao", 200], (g["versao"], cont))
ok("so 200 e 409", {s for _, s in cont} <= {200, 409}, cont)
print("     ", dict(cont), {(n, b.get("mensagem")) for n, s, b in rs if s != 200})
# a edicao com a versao certa, sem pre-consulta, disputando com uma unica venda
cont = Counter()
for _ in range(25):
    d = produto(10)
    s, ped = a("POST", "/pedidos", {"clienteId": CLI, "itens": [{"produtoId": d["id"], "quantidade": 4}]}, "vendedor")
    with ThreadPoolExecutor(2) as ex:
        v = ex.submit(a, "POST", f"/pedidos/{ped['numero']}/finalizar", None, "vendedor")
        e = ex.submit(a, "PUT", f"/produtos/{d['id']}", corpo(d, preco=77))
    g = a("GET", f"/produtos/{d['id']}")[1]
    certo = g["quantidade"] == (6 if v.result()[0] == 200 else 10) and g["preco"] == (77 if e.result()[0] == 200 else 10)
    cont[v.result()[0], e.result()[0], certo] += 1
ok("25 disputas edicao x venda: resultado coerente com as respostas", all(k[2] for k in cont), cont)
print("      (venda, edicao, coerente):", dict(cont))
print("\nFALHAS:", erros or "nenhuma")
