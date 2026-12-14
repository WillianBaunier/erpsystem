"""Testes atraves do Nginx (QA_BASE deve apontar para ele)."""
import datetime
import time

from http_ import t, req, token

token("admin")  # 1 tentativa de login consumida
hoje = datetime.date.today().isoformat()
cods = [req("POST", "/api/auth/login", {"login": "admin", "senha": "x"})[0] for _ in range(10)]
print("login, 10 tentativas seguidas:", cods)
for cam in ("/api/auth/login", "/api//auth/login", "/api/./auth/login", "/api/x/../auth/login", "/api%2Fauth/login",
            "/API/auth/login", "/api/auth;x/login", "/api/auth/login;x"):
    s, b, _ = req("POST", cam, {"login": "admin", "senha": "admin123"})
    print("variante com limite esgotado", cam, "->", s)
time.sleep(1)
t("api geral apos 429 do login", "GET", "/api/produtos?tamanho=1", quem="admin", corte=80)
t("openapi", "GET", "/openapi", corte=80)
t("raiz", "GET", "/", corte=80)
png = b"\x89PNG\r\n\x1a\n"
time.sleep(1)
t("upload 3MB", "POST", "/api/produtos/1/imagem", quem="admin", raw=png + b"0" * (3 << 20), ctype="image/png", corte=150)
t("upload 1MB", "POST", "/api/produtos/1/imagem", quem="admin", raw=png + b"0" * (1 << 20), ctype="image/png", corte=80)
s, b, h = req("GET", f"/api/relatorios/produtos-vendidos/pdf?dataInicio={hoje}&dataFim={hoje}", quem="admin")
print("pdf via nginx", s, len(b), b[:5])
s, b, h = req("OPTIONS", "/api/clientes", headers={"Origin": "http://x.test", "Access-Control-Request-Method": "GET"})
print("preflight via nginx", s)
