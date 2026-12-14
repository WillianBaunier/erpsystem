"""Auxiliar HTTP dos testes exploratorios de QA (somente biblioteca padrao).

Base configuravel por QA_BASE (padrao http://127.0.0.1:18080).
"""
import json
import os
import urllib.error
import urllib.request

BASE = os.environ.get("QA_BASE", "http://127.0.0.1:18080")
CONTAS = {"admin": "admin123", "vendedor": "vendedor123", "financeiro": "financeiro123"}
_tokens = {}


def req(metodo, caminho, corpo=None, quem=None, raw=None, ctype="application/json", headers=None, base=None):
    h = dict(headers or {})
    dados = raw
    if corpo is not None:
        dados = json.dumps(corpo).encode()
    if dados is not None and ctype:
        h["Content-Type"] = ctype
    if quem:
        h["Authorization"] = "Bearer " + token(quem)
    r = urllib.request.Request((base or BASE) + caminho, data=dados, method=metodo, headers=h)
    try:
        with urllib.request.urlopen(r, timeout=60) as resp:
            return resp.status, resp.read(), dict(resp.headers)
    except urllib.error.HTTPError as e:
        return e.code, e.read(), dict(e.headers)


def token(quem):
    if quem not in _tokens:
        s, b, _ = req("POST", "/api/auth/login", {"login": quem, "senha": CONTAS[quem]})
        assert s == 200, (s, b)
        _tokens[quem] = json.loads(b)["token"]
    return _tokens[quem]


def t(rotulo, metodo, caminho, corpo=None, quem=None, corte=300, **kw):
    s, b, h = req(metodo, caminho, corpo, quem, **kw)
    texto = b.decode("utf-8", "replace") if not b[:4] in (b"%PDF", b"PK\x03\x04") else f"<binario {len(b)} bytes>"
    print(f"[{rotulo}] {metodo} {caminho[:110]} ({quem or 'anonimo'}) -> {s} {texto[:corte]}")
    try:
        return s, json.loads(b)
    except Exception:
        return s, b
