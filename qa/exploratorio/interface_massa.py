"""Massa de dados para os testes da interface (banco descartavel): clientes, produtos, pedidos e contas."""
import datetime, json, random
from http_ import req
random.seed(7)


def a(m, p, c=None, q="admin"):
    s, b, _ = req(m, "/api" + p, c, q, raw=None if c is not None else b"")
    return s, (json.loads(b) if b else None)


cl = [a("POST", "/clientes", {"nome": n, "cpfCnpj": str(70000000000 + i), "email": f"contato{i}@exemplo.com.br", "telefone": "(11) 98888-%04d" % i, "cidade": "São Paulo", "estado": "SP", "cep": "01001-000", "endereco": "Praça da Sé, 1"})[1]
      for i, n in enumerate(["João Conceição & Irmãos Ltda.", "Padaria Pão de Açúcar do Itaú", '<img src=x onerror="window.__xss=1">', "Açougue São Jerônimo", "Construções e Reformas Associadas do Vale do Paraíba Comércio de Materiais Elétricos Hidráulicos e Ferragens Sociedade Empresária Limitada - Filial 12"] + [f"Cliente Número {k:02d}" for k in range(40)])]
pr = [a("POST", "/produtos", {"codigo": f"QA-{i:03d}", "descricao": n, "categoria": "Ferramentas", "fornecedor": "Indústria Ção", "preco": round(random.uniform(5, 2500), 2), "quantidade": 60, "estoqueMinimo": 5})[1]
      for i, n in enumerate(["Furadeira de impacto 650W", "Óleo lubrificante 500ml", "<script>window.__xss=1</script>", "Parafuso aço inox"] + [f"Produto {k:02d}" for k in range(24)])]
for i in range(30):
    s, p = a("POST", "/pedidos", {"clienteId": cl[i % 12]["id"], "itens": [{"produtoId": pr[(i * k) % 20]["id"], "quantidade": 1 + i % 3} for k in (1, 2) if k == 1 or (i * 2) % 20 != i % 20]}, "vendedor")
    assert s == 201, (s, p)
    if i % 5 < 3: a("POST", f"/pedidos/{p['numero']}/finalizar", q="vendedor")
    elif i % 5 == 3: a("POST", f"/pedidos/{p['numero']}/cancelar", q="vendedor")
hoje = datetime.date.today()
for i in range(25):
    s, f = a("POST", "/financeiro/contas-pagar", {"fornecedor": ["Energia Elétrica S/A", "Aluguel", "Distribuidora Ágil"][i % 3], "valor": 100 + i * 37.5, "vencimento": str(hoje + datetime.timedelta(i * 3 - 20))}, "financeiro")
    if i % 4 == 0: a("POST", f"/financeiro/{f['id']}/pagar", q="financeiro")
print(len(cl), len(pr), cl[2]["id"], pr[2]["id"])
