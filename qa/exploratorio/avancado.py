"""Exportacoes, concorrencia, seguranca e limites. Rodar apos funcional.py: python avancado.py <dir_saida>"""
import base64
import datetime
import json
import sys
from concurrent.futures import ThreadPoolExecutor

from http_ import t, req, token

out = sys.argv[1]
hoje = datetime.date.today().isoformat()
per = f"dataInicio={hoje}&dataFim={hoje}"


def cria(caminho, corpo):
    s, b, _ = req("POST", caminho, corpo, "admin")
    assert s == 201, (s, b)
    return json.loads(b)


def paralelo(n, f):
    with ThreadPoolExecutor(n) as ex:
        return list(ex.map(f, range(n)))


def status(metodo, caminho, corpo=None):
    s, b, _ = req(metodo, caminho, corpo, "admin")
    return s, "" if s < 300 else json.loads(b)["mensagem"][:70]


print("=== EXPORTACOES")
c = cria("/api/clientes", {"nome": "Export", "cpfCnpj": "33333333333", "email": "e@ex.com"})
itens = []
extremos = ["=HYPERLINK(\"http://x\",\"y\")", "Linha1\nLinha2\tTab", "Emoji \U0001F600 日本 acentos ção",
            "x" * 200, "palavra " * 25]
for i in range(130):
    desc = extremos[i] if i < len(extremos) else f"Produto de teste {i}"
    p = cria("/api/produtos", {"codigo": f"EXP{i:03d}", "descricao": desc, "preco": 2, "quantidade": 5, "estoqueMinimo": 0})
    itens.append({"produtoId": p["id"], "quantidade": 1})
ped = cria("/api/pedidos", {"clienteId": c["id"], "itens": itens})
t("finalizar 130 itens", "POST", f"/api/pedidos/{ped['numero']}/finalizar", quem="admin", corte=80)
for nome, cam in (("vendidos.pdf", "produtos-vendidos/pdf"), ("vendidos.xlsx", "produtos-vendidos/excel"),
                  ("fluxo.pdf", "fluxo-caixa/pdf")):
    s, b, h = req("GET", f"/api/relatorios/{cam}?{per}", quem="admin")
    print(nome, s, len(b), h.get("Content-Type"), h.get("Content-Disposition"))
    open(f"{out}/{nome}", "wb").write(b)
s, b, h = req("GET", "/api/relatorios/produtos-vendidos/pdf?dataInicio=2000-01-01&dataFim=2000-01-01", quem="vendedor")
print("pdf sem dados", s, len(b))
open(f"{out}/vazio.pdf", "wb").write(b)
t("fluxo pdf vendedor", "GET", f"/api/relatorios/fluxo-caixa/pdf?{per}", quem="vendedor")
t("excel anonimo", "GET", f"/api/relatorios/produtos-vendidos/excel?{per}")
t("fluxo excel", "GET", f"/api/relatorios/fluxo-caixa/excel?{per}", quem="admin")

print("=== CONCORRENCIA")
p = cria("/api/produtos", {"codigo": "CONC", "descricao": "Conc", "preco": 1, "quantidade": 5, "estoqueMinimo": 0})
peds = [cria("/api/pedidos", {"clienteId": c["id"], "itens": [{"produtoId": p["id"], "quantidade": 5}]}) for _ in range(8)]
r = paralelo(8, lambda i: status("POST", f"/api/pedidos/{peds[i]['numero']}/finalizar"))
print("8 pedidos x mesmo estoque (5):", sorted(r))
t("estoque final", "GET", f"/api/produtos/{p['id']}", quem="admin")
t("entrada p/ repetir", "POST", f"/api/produtos/{p['id']}/entrada?quantidade=50", quem="admin", corte=80)
um = cria("/api/pedidos", {"clienteId": c["id"], "itens": [{"produtoId": p["id"], "quantidade": 1}]})
r = paralelo(8, lambda i: status("POST", f"/api/pedidos/{um['numero']}/finalizar"))
print("mesmo pedido 8x:", sorted(r))
t("estoque apos (esperado 49)", "GET", f"/api/produtos/{p['id']}", quem="admin")
r = paralelo(8, lambda i: status("POST", "/api/clientes", {"nome": "Dup", "cpfCnpj": "44444444444", "email": "d@ex.com"}))
print("mesmo CPF 8x:", sorted(r))
r = paralelo(8, lambda i: status("POST", "/api/produtos", {"codigo": "DUPC", "descricao": "d", "preco": 1, "quantidade": 1, "estoqueMinimo": 0}))
print("mesmo codigo 8x:", sorted(r))
cp = cria("/api/financeiro/contas-pagar", {"fornecedor": "x", "valor": 1, "vencimento": hoje})
r = paralelo(8, lambda i: status("POST", f"/api/financeiro/{cp['id']}/pagar"))
print("pagar 8x:", sorted(r))

print("=== LIMITES")
caro = cria("/api/produtos", {"codigo": "CARO", "descricao": "caro", "preco": 9999999999.99, "quantidade": 10, "estoqueMinimo": 0})
t("total estoura NUMERIC(12,2)", "POST", "/api/pedidos", {"clienteId": c["id"], "itens": [{"produtoId": caro["id"], "quantidade": 2}]}, "admin")
t("valorUnitario informado 0.01 pelo vendedor", "POST", "/api/pedidos", {"clienteId": c["id"], "itens": [{"produtoId": caro["id"], "quantidade": 1, "valorUnitario": 0.01}]}, "vendedor", corte=400)
s, z = t("desconto 100%", "POST", "/api/pedidos", {"clienteId": c["id"], "itens": [{"produtoId": p["id"], "quantidade": 1, "desconto": 1}]}, "vendedor", corte=80)
s, b = t("finalizar valor zero", "POST", f"/api/pedidos/{z['numero']}/finalizar", quem="admin", corte=120)
t("receber de valor zero", "GET", "/api/financeiro/contas-receber?status=PENDENTE&tamanho=100", quem="admin", corte=0)
s, b, _ = req("GET", "/api/financeiro/contas-receber?tamanho=100", quem="admin")
print("  lancamentos com valor 0:", [x["id"] for x in json.loads(b)["conteudo"] if x["valor"] == 0])
t("vencimento ano 999999", "POST", "/api/financeiro/contas-pagar", {"fornecedor": "a", "valor": 1, "vencimento": "+999999999-01-01"}, "admin")
t("cpf 00000000000", "POST", "/api/clientes", {"nome": "Zero", "cpfCnpj": "00000000000", "email": "z@ex.com"}, "admin", corte=100)
t("pedido 9999", "GET", "/api/pedidos/9999", quem="admin")
t("lista pedidos pag", "GET", "/api/pedidos?tamanho=2&pagina=1", quem="financeiro", corte=200)

print("=== SEGURANCA")
for cam in ("/api/clientes/", "/api/openapi", "/api/health", "/api/clientes;openapi", "/api/openapi/../clientes", "/api//clientes"):
    t("bypass?", "GET", cam, corte=120)
for cam in ("/api/auth/login/", "/api/auth;x/login", "/api/auth/login;x=1", "/api/auth/%6cogin"):
    t("variante login", "POST", cam, {"login": "admin", "senha": "errada"}, corte=150)
t("xss armazenado (JSON)", "POST", "/api/clientes", {"nome": "<script>alert(1)</script>", "cpfCnpj": "55555555555", "email": "s@ex.com"}, "admin", corte=120)
t("sqli busca", "GET", "/api/clientes/buscar?nome=%27%20OR%201%3D1--", quem="admin", corte=150)
t("sqli categoria", "GET", "/api/produtos?categoria=%27%3BDROP%20TABLE%20produto--", quem="admin", corte=150)
t("log injection", "GET", "/api/x%0d%0aFAKE%20usuario=admin", quem="admin", corte=60)
h, pl, sg = token("vendedor").split(".")
dados = json.loads(base64.urlsafe_b64decode(pl + "=="))
dados["perfis"] = "ADMINISTRADOR"
falso = base64.urlsafe_b64encode(json.dumps(dados).encode()).decode().rstrip("=")
t("perfil adulterado", "GET", "/api/clientes/1/historico", headers={"Authorization": f"Bearer {h}.{falso}.{sg}"})
