"""Matriz endpoint x perfil (comparada com @RolesAllowed do codigo anterior) e escalada de privilegio.

Uso: python interface_rbac.py <dir dos controllers do baseline>   (QA_BASE define a API)
Precisa de um banco de teste descartavel com os usuarios de demonstracao.
"""
import json, re, sys, uuid, pathlib
from concurrent.futures import ThreadPoolExecutor
from http_ import req, token

sys.stdout.reconfigure(encoding="utf8")
X = uuid.uuid4().hex[:6]
SENHA = "Qa#" + uuid.uuid4().hex[:10] + "7z"
erros = []


def ok(nome, cond, extra=""):
    print("ok   " if cond else "FALHA", nome, "" if cond else str(extra)[:400])
    if not cond:
        erros.append(nome)


def a(m, p, corpo=None, tk=None, **kw):
    h = {"Authorization": "Bearer " + tk} if tk else {}
    h.update(kw.pop("headers", {}))
    if corpo is None and m in ("POST", "PUT") and "raw" not in kw:
        kw["raw"] = b""
    s, b, hd = req(m, "/api" + p, corpo, headers=h, **kw)
    try:
        b = json.loads(b)
    except Exception:
        pass
    return s, b


def entrar(login, senha):
    s, b = a("POST", "/auth/login", {"login": login, "senha": senha})
    return b["token"] if s == 200 else (s, b)


def baseline(pasta):
    """(metodo, caminho, papeis) extraidos das anotacoes."""
    saida = []
    for arq in sorted(pathlib.Path(pasta).glob("*Resource.java")):
        txt = arq.read_text(encoding="utf8")
        raiz = re.search(r'@Path\("([^"]+)"\)', txt).group(1)
        corte = txt.index("public class")
        corpo, da_classe = txt[corte:], re.search(r"@RolesAllowed\(([^)]*)\)", txt[:corte])
        for bloco in re.split(r"(?=@(?:GET|POST|PUT|DELETE)\b)", corpo)[1:]:
            cab = bloco[:bloco.index("public ")]
            verbo = re.match(r"@(\w+)", cab).group(1)
            p = re.search(r'@Path\("([^"]+)"\)', cab)
            pap = re.search(r"@RolesAllowed\(([^)]*)\)", cab) or da_classe
            if pap:
                saida.append((verbo, raiz + (p.group(1) if p else ""), set(re.findall(r'"(\w+)"', pap.group(1)))))
    return saida


A, V, F = token("admin"), token("vendedor"), token("financeiro")
TK = {"ADMINISTRADOR": A, "VENDEDOR": V, "FINANCEIRO": F}
N = "99999999"
PER = "dataInicio=2026-12-01&dataFim=2026-12-31"

print("== matriz herdada")
antigos = baseline(sys.argv[1])
print(len(antigos), "endpoints no baseline")
for verbo, cam, papeis in antigos:
    real = re.sub(r"\{[^}]+\}", N, cam)
    url = real + ("?" + PER if "relatorios" in real else "?quantidade=1" if real.endswith(("entrada", "saida")) else "?nome=x" if real.endswith("buscar") else "")
    kw = {"ctype": "image/png", "raw": b"x"} if cam.endswith("imagem") and verbo == "POST" else {}
    res = {"anon": a(verbo, url, **kw)[0]}
    res.update({k: a(verbo, url, tk=t, **kw)[0] for k, t in TK.items()})
    certo = res["anon"] == 401 and all((res[k] != 403) == (k in papeis) and res[k] not in (401, 500) for k in TK)
    print(("  " if certo else "FALHA "), verbo, cam, sorted(x[:3] for x in papeis), res)
    if not certo:
        erros.append((verbo, cam))

print("== endpoints novos (so ADMINISTRADOR, salvo /auth)")
for verbo, cam in [("GET", "/usuarios"), ("GET", "/usuarios/1"), ("POST", "/usuarios"), ("PUT", "/usuarios/1"), ("DELETE", "/usuarios/" + N),
                   ("POST", f"/usuarios/{N}/reativar"), ("POST", f"/usuarios/{N}/senha"), ("GET", "/perfis"), ("GET", "/perfis/catalogo"), ("GET", "/perfis/1"),
                   ("POST", "/perfis"), ("PUT", "/perfis/" + N), ("DELETE", "/perfis/" + N), ("GET", "/dashboard"), ("GET", "/auditoria"),
                   ("GET", "/auditoria/1"), ("GET", "/auditoria/indicadores")]:
    res = {"anon": a(verbo, cam)[0]}
    res.update({k: a(verbo, cam, tk=t)[0] for k, t in TK.items()})
    certo = res["anon"] == 401 and res["VENDEDOR"] == res["FINANCEIRO"] == 403 and res["ADMINISTRADOR"] not in (401, 403, 500)
    print(("  " if certo else "FALHA "), verbo, cam, res)
    if not certo:
        erros.append((verbo, cam))
for verbo, cam in [("GET", "/auth/me"), ("POST", "/auth/logout"), ("POST", "/auth/senha")]:
    ok(f"{verbo} {cam} exige sessao", a(verbo, cam)[0] == 401)
print("== tentativas de contornar a autenticacao")
for cam in ("/auth/login/../../clientes", "/auth/login;x/../clientes", "//clientes", "/clientes/", "/clientes;a=b", "/auth/login/x", "/health", "/CLIENTES", "/%63lientes"):
    for m in ("GET", "HEAD"):
        s, b = a(m, cam)
        ok(f"{m} {cam} anonimo -> {s}", s >= 400)
print("   POST imagem anonimo sem tipo de imagem:", [(ct, a("POST", "/produtos/1/imagem", raw=b"\x89PNG\r\n\x1a\nxxxx", ctype=ct)) for ct in ("application/json", "image/png", "application/octet-stream", "image/gif")])

print("== escalada")
perfis = {p["nome"]: p for p in a("GET", "/perfis", tk=A)[1]}
GER = ["USUARIOS:VISUALIZAR", "USUARIOS:INCLUIR", "USUARIOS:EDITAR", "USUARIOS:EXCLUIR", "PERFIS:VISUALIZAR", "PERFIS:INCLUIR", "PERFIS:EDITAR", "PERFIS:EXCLUIR", "CLIENTES:VISUALIZAR"]
s, g = a("POST", "/perfis", {"nome": "Gerente " + X, "permissoes": GER}, A); ok("cria perfil", s == 201, g)
novo = lambda tk, l, pf=(), d=(), **extra: a("POST", "/usuarios", {"nome": "U " + l, "login": l + X, "senha": SENHA, "perfis": list(pf), "permissoes": list(d), **extra}, tk)
s, gu = novo(A, "ger", [g["id"]]); ok("cria gerente", s == 201, gu)
s, adm2 = novo(A, "adm2", [perfis["ADMINISTRADOR"]["id"]]); ok("cria admin2", s == 201, adm2)
s, vend = novo(A, "vnd", [perfis["VENDEDOR"]["id"]])
s, par = novo(A, "par", [g["id"]])
G = entrar("ger" + X, SENHA)
alvo = lambda i: f"/usuarios/{i}"
casos = [
    ("autoconcessao de perfil (PUT proprio)", "PUT", alvo(gu["id"]), {"nome": "x", "perfis": [perfis["ADMINISTRADOR"]["id"]], "permissoes": []}, (403, 422)),
    ("autoconcessao direta", "PUT", alvo(gu["id"]), {"nome": "x", "perfis": [g["id"]], "permissoes": ["AUDITORIA:VISUALIZAR"]}, (403, 422)),
    ("editar o perfil que possuo, ampliando", "PUT", f"/perfis/{g['id']}", {"nome": g["nome"], "permissoes": GER + ["PEDIDOS:EXCLUIR"]}, (403,)),
    ("criar perfil mais forte", "POST", "/perfis", {"nome": "Forte " + X, "permissoes": ["FINANCEIRO:EDITAR"]}, (403,)),
    ("editar VENDEDOR", "PUT", f"/perfis/{perfis['VENDEDOR']['id']}", {"nome": "VENDEDOR", "permissoes": ["CLIENTES:VISUALIZAR"]}, (403,)),
    ("editar ADMINISTRADOR", "PUT", "/perfis/%d" % perfis["ADMINISTRADOR"]["id"], {"nome": "ADMINISTRADOR", "permissoes": []}, (403, 422)),
    ("senha do admin", "POST", "/usuarios/1/senha", {"novaSenha": SENHA + "1"}, (403,)),
    ("senha do vendedor (mais forte)", "POST", alvo(vend["id"]) + "/senha", {"novaSenha": SENHA + "1"}, (403,)),
    ("desativar admin", "DELETE", "/usuarios/1", None, (403,)),
    ("editar admin", "PUT", "/usuarios/1", {"nome": "x", "perfis": [], "permissoes": []}, (403,)),
    ("usuario com perfil admin", "POST", "/usuarios", {"nome": "x", "login": "esc" + X, "senha": SENHA, "perfis": [perfis["ADMINISTRADOR"]["id"]], "permissoes": []}, (403,)),
    ("usuario com permissao direta que nao tenho", "POST", "/usuarios", {"nome": "x", "login": "esc" + X, "senha": SENHA, "perfis": [], "permissoes": ["DASHBOARD:VISUALIZAR"]}, (403,)),
    ("promover par", "PUT", alvo(par["id"]), {"nome": "x", "perfis": [g["id"], perfis["FINANCEIRO"]["id"]], "permissoes": []}, (403,)),
    ("permissao inexistente", "POST", "/perfis", {"nome": "Zz " + X, "permissoes": ["PRODUTOS:EXCLUIR"]}, (400,)),
    ("permissao minuscula", "POST", "/perfis", {"nome": "Zz " + X, "permissoes": ["clientes:visualizar"]}, (400,)),
    ("perfil inexistente", "POST", "/usuarios", {"nome": "x", "login": "esc" + X, "senha": SENHA, "perfis": [987654], "permissoes": []}, (400,)),
    ("perfis nulo", "POST", "/usuarios", {"nome": "x", "login": "esc" + X, "senha": SENHA, "permissoes": []}, (400,)),
]
for nome, m, p, c, esperados in casos:
    r = a(m, p, c, G); ok(f"{nome} -> {r[0]}", r[0] in esperados, r)
a("DELETE", alvo(adm2["id"]), tk=A)
r = a("POST", alvo(adm2["id"]) + "/reativar", tk=G); ok("reativar admin desativado -> 403", r[0] == 403, r)
a("POST", alvo(adm2["id"]) + "/reativar", tk=A)

print("== mass assignment")
s, m = novo(A, "mass", [], ["CLIENTES:VISUALIZAR"], ativo=False, id=1, versaoToken=9, senhaHash="x", permissoesEfetivas=["AUDITORIA:VISUALIZAR"], gerenciavel=True, administrador=True)
ok("campos extras ignorados na criacao", s == 201 and m["id"] != 1 and m["ativo"] and m["permissoesEfetivas"] == ["CLIENTES:VISUALIZAR"], m)
s, m2 = a("PUT", alvo(m["id"]), {"nome": "M", "login": "admin", "ativo": False, "senha": "outra", "perfis": [], "permissoes": ["CLIENTES:VISUALIZAR"]}, A)
ok("login/ativo/senha nao mudam no PUT", s == 200 and m2["login"] == "mass" + X and m2["ativo"] and isinstance(entrar("mass" + X, SENHA), str), m2)
s, p1 = a("POST", "/perfis", {"nome": "Mass " + X, "permissoes": ["CLIENTES:VISUALIZAR"], "sistema": True, "id": 1, "totalUsuarios": 99}, A)
ok("perfil: sistema/id ignorados", s == 201 and not p1["sistema"] and p1["id"] != 1 and p1["totalUsuarios"] == 0, p1)

print("== vazamento")
for c in ("/usuarios", "/usuarios/1", "/auth/me", "/perfis", "/auditoria?tamanho=100"):
    t = json.dumps(a("GET", c, tk=A)[1]).lower()
    ok("sem hash/senha/token em " + c, not re.search(r"pbkdf2|senhahash|eyj[a-z0-9]{10}|versaotoken|" + SENHA.lower(), t))

print("== sessao e efeito imediato")
T = entrar("mass" + X, SENHA); T2 = entrar("mass" + X, SENHA)
ok("antes 200/403", a("GET", "/clientes", tk=T)[0] == 200 and a("GET", "/produtos", tk=T)[0] == 403)
a("PUT", alvo(m["id"]), {"nome": "M", "perfis": [], "permissoes": ["PRODUTOS:VISUALIZAR"]}, A)
ok("permissao nova vale no mesmo token", a("GET", "/clientes", tk=T)[0] == 403 and a("GET", "/produtos", tk=T)[0] == 200)
ok("logout 204", a("POST", "/auth/logout", tk=T)[0] == 204)
ok("token morto apos logout; outro segue", a("GET", "/auth/me", tk=T)[0] == 401 and a("GET", "/auth/me", tk=T2)[0] == 200)
s, t3 = a("POST", "/auth/senha", {"senhaAtual": SENHA, "novaSenha": SENHA + "N"}, T2)
ok("troca de senha devolve token novo e invalida o antigo", s == 200 and a("GET", "/auth/me", tk=T2)[0] == 401 and a("GET", "/auth/me", tk=t3["token"])[0] == 200, t3)
ok("senha antiga recusada", entrar("mass" + X, SENHA)[0] == 401)
T4 = t3["token"]
ok("redefinicao derruba a sessao", a("POST", alvo(m["id"]) + "/senha", {"novaSenha": SENHA + "R"}, A)[0] in (200, 204) and a("GET", "/auth/me", tk=T4)[0] == 401)
T5 = entrar("mass" + X, SENHA + "R")
ok("desativacao derruba a sessao", a("DELETE", alvo(m["id"]), tk=A)[0] in (200, 204) and a("GET", "/auth/me", tk=T5)[0] == 401)
r = entrar("mass" + X, SENHA + "R"); ok("login inativo recusado", r[0] in (401, 422), r); print("   ", r)
a("POST", alvo(m["id"]) + "/reativar", tk=A); ok("reativado nao ressuscita token antigo", a("GET", "/auth/me", tk=T5)[0] == 401)
for n, s_ in (("curta", "Ab1"), ("sem numero", "abcdefghij"), ("sem letra", "1234567890"), ("comum", "Senha123"), ("com login", "mass" + X + "99"), ("129 caracteres", "a1" * 65), ("espacos", "        ")):
    r = a("POST", alvo(m["id"]) + "/senha", {"novaSenha": s_}, A); ok(f"politica: {n} -> {r[0]}", r[0] in (400, 422), r)

print("== ultimo administrador")
r = a("DELETE", "/usuarios/1", tk=A); ok("autodesativacao 422", r[0] == 422, r)
rodadas = []
for i in range(12):
    l1, l2 = f"ca{i}", f"cb{i}"
    u1, u2 = novo(A, l1, [perfis["ADMINISTRADOR"]["id"]])[1], novo(A, l2, [perfis["ADMINISTRADOR"]["id"]])[1]
    t1, t2 = entrar(l1 + X, SENHA), entrar(l2 + X, SENHA)
    # cada um remove o outro ao mesmo tempo (um desativa, outro rebaixa)
    with ThreadPoolExecutor(2) as ex:
        f1 = ex.submit(a, "DELETE", alvo(u2["id"]), None, t1)
        f2 = ex.submit(a, "PUT", alvo(u1["id"]), {"nome": "x", "perfis": [], "permissoes": []}, t2)
        rodadas.append((f1.result()[0], f2.result()[0]))
print("   pares simultaneos:", rodadas)
ok("nunca os dois conseguem", all(not (x < 300 and y < 300) for x, y in rodadas), rodadas)
# deixa o banco com dois administradores e os faz se removerem
todos = [u for pg in range(5) for u in a("GET", f"/usuarios?ativo=true&perfilId={perfis['ADMINISTRADOR']['id']}&tamanho=100&pagina={pg}", tk=A)[1]["conteudo"]]
for u in todos:
    if u["id"] not in (1, adm2["id"]):
        a("DELETE", alvo(u["id"]), tk=A)
D2 = entrar("adm2" + X, SENHA)
with ThreadPoolExecutor(2) as ex:
    f1 = ex.submit(a, "DELETE", alvo(adm2["id"]), None, A); f2 = ex.submit(a, "DELETE", alvo(1), None, D2)
    fim = (f1.result()[0], f2.result()[0])
print("   ultimos dois, simultaneo:", fim)
if a("GET", "/auth/me", tk=A)[0] == 401:
    a("POST", "/usuarios/1/reativar", tk=D2)
ok("restou administrador", sorted(fim)[0] in (200, 204) and sorted(fim)[1] >= 400, fim)
print("\nTOTAL DE FALHAS:", len(erros), erros)
