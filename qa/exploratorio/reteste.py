"""Reteste dirigido (ciclo 1). Uso: python reteste.py <classpath_jdbc> <dir_Sql.java> <dir_uploads>"""
import datetime
import json
import os
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor

from http_ import t, req, token

JDBC, SQLJ, UPLOADS = sys.argv[1:4]
JAVA = r"C:/Program Files/Java/jdk-21.0.11/bin/java"
hoje = datetime.date.today()


def sql(q):
    r = subprocess.run([JAVA, "-cp", JDBC, SQLJ, "erp", q], check=True, capture_output=True, text=True)
    return [x for x in r.stdout.splitlines() if x != "OK"]


def j(metodo, caminho, corpo=None, quem="admin"):
    s, b, _ = req(metodo, caminho, corpo, quem)
    try:
        return s, json.loads(b)
    except Exception:
        return s, b


def novo(caminho, corpo):
    s, d = j("POST", caminho, corpo)
    assert s == 201, (s, d)
    return d


def prod(cod, qtd, preco=10):
    return novo("/api/produtos", {"codigo": cod, "descricao": cod, "preco": preco, "quantidade": qtd, "estoqueMinimo": 0})


def estoque(p):
    return j("GET", f"/api/produtos/{p['id']}")[1]["quantidade"]


def par(n, f):
    with ThreadPoolExecutor(n) as ex:
        return list(ex.map(f, range(n)))


cli = novo("/api/clientes", {"nome": "Reteste", "cpfCnpj": "77777777777", "email": "r@ex.com", "cidade": "A", "estado": "SP", "cep": "11111-111"})

print("=== BUG-01 / BUG-06")
a, b = prod("R-A", 20, 12.34), prod("R-B", 20)
ped = novo("/api/pedidos", {"clienteId": cli["id"]})
n = ped["numero"]
s, d = j("POST", f"/api/pedidos/{n}/itens", {"produtoId": a["id"], "quantidade": 2}, "vendedor")
print("add sem valorUnitario", s, d["itens"], d["valorTotal"])
s, d = j("POST", f"/api/pedidos/{n}/itens", {"produtoId": b["id"], "quantidade": 1, "valorUnitario": 7.5}, "vendedor")
ids = [i["id"] for i in d["itens"]]
print("add com valorUnitario 7.5", s, "ids", ids, "total", d["valorTotal"])
for v in (0, -1):
    t(f"valorUnitario {v}", "POST", f"/api/pedidos/{n}/itens", {"produtoId": b["id"], "quantidade": 1, "valorUnitario": v}, "vendedor", corte=130)
s, d = j("DELETE", f"/api/pedidos/{n}/itens/{ids[-1]}", quem="vendedor")
print("remover o item adicionado", s, [i["id"] for i in d["itens"]], d["valorTotal"])
s, d = j("POST", f"/api/pedidos/{n}/itens", {"produtoId": a["id"], "quantidade": 3}, "vendedor")
print("add mesmo produto", s, [(i["id"], i["quantidade"]) for i in d["itens"]], d["valorTotal"])
print("GET confere", j("GET", f"/api/pedidos/{n}")[1]["valorTotal"], "linhas no banco", sql(f"select id,quantidade,subtotal from item_pedido where pedido_numero={n} order by id"))
t("finalizar", "POST", f"/api/pedidos/{n}/finalizar", quem="vendedor", corte=60)
print("estoque A (esperado 15):", estoque(a), "B (esperado 20):", estoque(b))
antes = sql("select count(*) from pedido")
t("criacao que falha", "POST", "/api/pedidos", {"clienteId": cli["id"], "itens": [{"produtoId": b["id"], "quantidade": 1}, {"produtoId": 999999, "quantidade": 1}]}, "admin", corte=100)
t("criacao que estoura total", "POST", "/api/pedidos", {"clienteId": cli["id"], "itens": [{"produtoId": b["id"], "quantidade": 1, "valorUnitario": 9999999999.99}, {"produtoId": b["id"], "quantidade": 1}]}, "admin", corte=130)
print("pedidos antes/depois das falhas:", antes, sql("select count(*) from pedido"))
m = novo("/api/pedidos", {"clienteId": cli["id"]})["numero"]
r = par(8, lambda i: j("POST", f"/api/pedidos/{m}/itens", {"produtoId": b["id"], "quantidade": 1})[0])
print("8 adds simultaneos:", sorted(r))
print("  integridade (itens, soma, valor_total):", sql(f"select count(i.*),sum(i.subtotal),p.valor_total from pedido p join item_pedido i on i.pedido_numero=p.numero where p.numero={m} group by p.valor_total"))

print("=== 10c / deadlock")
c = prod("R-C", 6)
x = novo("/api/pedidos", {"clienteId": cli["id"], "itens": [{"produtoId": c["id"], "quantidade": 3}, {"produtoId": c["id"], "quantidade": 3}]})
t("finalizar repetidos (exato)", "POST", f"/api/pedidos/{x['numero']}/finalizar", quem="admin", corte=60)
print("estoque C (esperado 0):", estoque(c))
c2 = prod("R-C2", 3)
t("criar repetidos acima do estoque", "POST", "/api/pedidos", {"clienteId": cli["id"], "itens": [{"produtoId": c2["id"], "quantidade": 2}, {"produtoId": c2["id"], "quantidade": 2}]}, "admin", corte=200)
y = novo("/api/pedidos", {"clienteId": cli["id"], "itens": [{"produtoId": c2["id"], "quantidade": 3}]})
j("POST", f"/api/produtos/{c2['id']}/saida?quantidade=1")
t("finalizar sem estoque", "POST", f"/api/pedidos/{y['numero']}/finalizar", quem="admin", corte=200)
d1, d2 = prod("R-D1", 100000), prod("R-D2", 100000)
cont = {}
for rodada in range(10):
    peds = []
    for i in range(8):
        ordem = [d1, d2] if i % 2 else [d2, d1]
        peds.append(novo("/api/pedidos", {"clienteId": cli["id"], "itens": [{"produtoId": p["id"], "quantidade": 1} for p in ordem]})["numero"])
    for s in par(8, lambda i: j("POST", f"/api/pedidos/{peds[i]}/finalizar")[0]):
        cont[s] = cont.get(s, 0) + 1
print("80 finalizacoes simultaneas em ordem cruzada:", cont, "estoques", estoque(d1), estoque(d2))

print("=== BUG-02 OPTIONS")
for cam in ("/api/clientes", "/api/clientes/1", "/api/produtos/1/imagem", "/api/auth/login", "/api/nada"):
    s, bd, h = req("OPTIONS", cam, headers={"Origin": "http://x.test", "Access-Control-Request-Method": "DELETE", "Access-Control-Request-Headers": "authorization"})
    print("OPTIONS", cam, s, len(bd), h.get("Access-Control-Allow-Origin"), "|", h.get("Access-Control-Allow-Methods"), "|", h.get("Access-Control-Allow-Headers"))
for nome in ("X-HTTP-Method-Override", "X-HTTP-Method", "X-Method-Override"):
    s, bd, _ = req("OPTIONS", f"/api/clientes/{cli['id']}", headers={nome: "DELETE"})
    print(nome, "-> OPTIONS", s, len(bd))
s, bd, _ = req("OPTIONS", f"/api/clientes/{cli['id']}?_method=DELETE", raw=b'{"nome":"x"}')
print("OPTIONS com corpo", s, len(bd), "| status do cliente:", j("GET", f"/api/clientes/{cli['id']}")[1]["status"])
for metodo in ("GET", "HEAD", "DELETE", "options"):
    s, bd, _ = req(metodo, f"/api/clientes/{cli['id']}")
    print("sem token", metodo, s, bd[:80])

print("=== BUG-04")
j("PUT", f"/api/clientes/{cli['id']}", {"nome": "Reteste", "cpfCnpj": "77777777777", "email": "r@ex.com", "cidade": "B", "estado": "RJ", "cep": "22222-222"})
print(j("GET", f"/api/clientes/{cli['id']}/historico")[1][0]["detalhes"])

print("=== BUG-05")
novas = {}
for nome, delta in (("ontem", -1), ("hoje", 0), ("amanha", 1)):
    novas[nome] = novo("/api/financeiro/contas-pagar", {"fornecedor": "V-" + nome, "valor": 2, "vencimento": str(hoje + datetime.timedelta(delta))})
    print(nome, "status na criacao", novas[nome]["status"])


def lista(tipo, filtro):
    d = j("GET", f"/api/financeiro/{tipo}?tamanho=100" + (f"&status={filtro}" if filtro else ""), quem="financeiro")[1]
    return d["totalElementos"], [(x.get("fornecedor") or x["id"], x["status"]) for x in d["conteudo"] if str(x.get("fornecedor", "")).startswith("V-") or tipo == "contas-receber"]


for f in ("ATRASADO", "PENDENTE", "atrasado", ""):
    print("pagar", f or "(sem filtro)", lista("contas-pagar", f))
print("GET por id:", j("GET", f"/api/financeiro/{novas['ontem']['id']}")[1]["status"], "| no banco:", sql(f"select status from financeiro where id={novas['ontem']['id']}"))
idr = sql("select id from financeiro where tipo='A_RECEBER' and status='PENDENTE' order by id limit 1")[0].split()[0]
sql(f"update financeiro set vencimento=current_date-5 where id={idr}")
print("receber ATRASADO", lista("contas-receber", "ATRASADO")[1], "| alterado:", idr)
print("receber PENDENTE contem o alterado?", int(idr) in [i for i, _ in lista("contas-receber", "PENDENTE")[1]])
t("pagar atrasada", "POST", f"/api/financeiro/{novas['ontem']['id']}/pagar", quem="financeiro", corte=200)
print("ATRASADO apos pagar", lista("contas-pagar", "ATRASADO"))

print("=== BUG-07")
tk = token("vendedor")
H = {"Authorization": "Bearer " + tk}
t("ativo", "GET", "/api/produtos?tamanho=1", headers=H, corte=40)
sql("update usuario set ativo=false where login='vendedor'")
t("desativado", "GET", "/api/produtos?tamanho=1", headers=H, corte=150)
t("desativado POST", "POST", "/api/pedidos", {"clienteId": cli["id"]}, headers=H, corte=150)
sql("update usuario set ativo=true where login='vendedor'")
t("reativado", "GET", "/api/produtos?tamanho=1", headers=H, corte=40)
sql("update usuario set login='vendedor_tmp' where login='vendedor'")
t("usuario inexistente", "GET", "/api/produtos?tamanho=1", headers=H, corte=150)
sql("update usuario set login='vendedor' where login='vendedor_tmp'")

print("=== BUG-08")
for rot, m_, cam, corpo in (
        ("venc 10000", "POST", "/api/financeiro/contas-pagar", {"fornecedor": "a", "valor": 1, "vencimento": "+10000-01-01"}),
        ("venc 1899", "POST", "/api/financeiro/contas-pagar", {"fornecedor": "a", "valor": 1, "vencimento": "1899-12-31"}),
        ("venc 9999", "POST", "/api/financeiro/contas-pagar", {"fornecedor": "a", "valor": 1, "vencimento": "9999-12-31"}),
        ("periodo maximo", "GET", "/api/relatorios/faturamento?dataInicio=1900-01-01&dataFim=9999-12-31", None),
        ("inicio negativo", "GET", "/api/relatorios/produtos-vendidos?dataInicio=-999999999-01-01&dataFim=2026-01-01", None),
        ("pdf extremo", "GET", "/api/relatorios/fluxo-caixa/pdf?dataInicio=2026-01-01&dataFim=%2B999999999-12-31", None),
        ("nul login", "POST", "/api/auth/login", {"login": "a\u0000", "senha": "x"}),
        ("nul busca", "GET", "/api/clientes/buscar?nome=%00", None),
        ("nul categoria", "GET", "/api/produtos?categoria=%00", None),
        ("qtd item max", "POST", "/api/pedidos", {"clienteId": cli["id"], "itens": [{"produtoId": 1, "quantidade": 2147483647}]}),
        ("id enorme", "GET", "/api/clientes/99999999999999999999", None),
        ("quantidade json enorme", "POST", "/api/produtos", {"codigo": "Z", "descricao": "Z", "preco": 1, "quantidade": 99999999999, "estoqueMinimo": 0}),
):
    t(rot, m_, cam, corpo, "admin", corte=170)

print("=== BUG-09")
for cam in ("/api/produtos?ativo=abc", "/api/pedidos?clienteId=abc", "/api/pedidos/abc", "/api/relatorios/clientes?dataInicio=2026-01-01&dataFim=2026-01-02&limite=abc"):
    t("param", "GET", cam, quem="admin", corte=170)

print("=== BUG-10a/b")
e = prod("R-E", 4)
corpo = {"codigo": "R-E", "descricao": "novo nome", "preco": 11, "quantidade": 4, "estoqueMinimo": 0, "imagemUrl": "http://mal/x", "imagemPath": "C:/Windows/win.ini"}
t("editar mesma quantidade", "PUT", f"/api/produtos/{e['id']}", corpo, "admin", corte=250)
t("editar quantidade diferente", "PUT", f"/api/produtos/{e['id']}", {**corpo, "quantidade": 9, "descricao": "nao"}, "admin", corte=170)
print("descricao apos 422:", j("GET", f"/api/produtos/{e['id']}")[1]["descricao"], "| imagem_path no banco:", sql(f"select imagem_path from produto where id={e['id']}"))
url = f"/api/produtos/{e['id']}/imagem"
t("sem imagem", "GET", url, quem="admin", corte=150)
png = b"\x89PNG\r\n\x1a\n" + os.urandom(3000)
jpg = b"\xff\xd8\xff" + os.urandom(3000)


def arquivos():
    return sorted(f for f in os.listdir(UPLOADS) if f.startswith(f"produto-{e['id']}-"))


for dado, tipo in ((png, "image/png"), (jpg, "image/jpeg")):
    s, bd, _ = req("POST", url, quem="admin", raw=dado, ctype=tipo)
    print("upload", tipo, s, json.loads(bd).get("imagemUrl"), "arquivos:", arquivos())
    for quem in ("admin", "vendedor", "financeiro"):
        s, bd, h = req("GET", url, quem=quem, headers={"Accept": "image/*"})
        print("  GET", quem, s, h.get("Content-Type"), "identico" if bd == dado else f"DIFERENTE {bd[:80]}")
t("GET anonimo", "GET", url)
t("upload invalido", "POST", url, quem="admin", raw=b"xx", ctype="image/png", corte=100)
print("apos upload invalido:", arquivos(), req("GET", url, quem="admin")[1] == jpg)
for cam in (url + "/../../../wildfly.log", url + "/..%2f..%2fjwt.txt", "/api/produtos/..%2F..%2Fjwt.txt/imagem", url + "?arquivo=../../jwt.txt"):
    s, bd, h = req("GET", cam, quem="admin")
    print("traversal", cam, s, h.get("Content-Type"), "IGUAL A IMAGEM" if bd == jpg else bd[:90])
r = par(8, lambda i: req("POST", url, quem="admin", raw=png, ctype="image/png")[0])
s, bd, _ = req("GET", url, quem="admin")
print("8 uploads simultaneos:", sorted(r), "| GET depois:", s, bd == png, "| arquivos no disco:", len(arquivos()))
os.remove(os.path.join(UPLOADS, os.path.basename(sql(f"select imagem_path from produto where id={e['id']}")[0].split(" |")[0])))
t("arquivo sumiu do disco", "GET", url, quem="admin", corte=150)
