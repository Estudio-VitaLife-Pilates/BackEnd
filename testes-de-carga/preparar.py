"""Confere se a aplicacao esta pronta para o teste de carga.

Uso: python3 preparar.py http://<endereco>/api
Le CARGA_EMAIL e CARGA_SENHA do ambiente e grava PAGINA_MAX e DASHBOARD em $GITHUB_ENV.
A unica escrita possivel: criar o usuario de teste, se ele ainda nao existir.
"""
import http.cookiejar
import json
import os
import sys
import time
import urllib.error
import urllib.request


def parar(mensagem):
    print(f"::error::{mensagem}")
    sys.exit(1)


base = sys.argv[1].rstrip("/")
email = os.environ.get("CARGA_EMAIL", "")
senha = os.environ.get("CARGA_SENHA", "")
if not email or not senha:
    parar("Crie os secrets CARGA_EMAIL e CARGA_SENHA no repositorio.")

abridor = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))


def chamar(metodo, caminho, corpo=None):
    dados = json.dumps(corpo).encode() if corpo is not None else None
    pedido = urllib.request.Request(base + caminho, data=dados, method=metodo,
                                    headers={"Content-Type": "application/json", "Accept": "application/json"})
    try:
        with abridor.open(pedido, timeout=30) as resposta:
            return resposta.status, resposta.read()
    except urllib.error.HTTPError as erro:
        return erro.code, erro.read()
    except OSError:
        return 0, b""


# 1. API no ar: sem login, /usuarios/me responde 401
for _ in range(30):
    status, _corpo = chamar("GET", "/usuarios/me")
    if status == 401:
        break
    print(f"API ainda nao esta pronta (HTTP {status}); nova tentativa em 10 s")
    time.sleep(10)
else:
    parar("A API nao respondeu em 5 minutos. Confira os deploys.")
print("1/4 API no ar")

# 2. usuario de teste
credenciais = {"email": email, "senha": senha}
status, _corpo = chamar("POST", "/usuarios/login", credenciais)
if status != 200:
    criado, _corpo = chamar("POST", "/usuarios", {"nome": "Teste de Carga", **credenciais})
    print(f"usuario de teste nao entrou (HTTP {status}); cadastro respondeu HTTP {criado}")
    status, _corpo = chamar("POST", "/usuarios/login", credenciais)
    if status != 200:
        parar(f"Login do usuario de teste falhou (HTTP {status}). Confira CARGA_EMAIL e CARGA_SENHA (6 a 20 caracteres).")
print("2/4 login ok")

# 3. precisa haver aluno, senao o teste mede listas vazias
status, corpo = chamar("GET", "/alunos?page=0&size=10")
if status != 200:
    parar(f"GET /alunos respondeu HTTP {status}.")
pagina = json.loads(corpo)
if "content" not in pagina:
    parar("GET /alunos nao veio paginado: a versao publicada nao e a da develop.")
info = pagina.get("page", pagina)
if not info.get("totalElements"):
    parar("A aplicacao nao tem nenhum aluno. Cadastre pelo menos um antes de rodar o teste.")
print(f"3/4 {info['totalElements']} aluno(s) cadastrado(s)")

# 4. dashboard: se nao responder, o teste segue com os outros endpoints e avisa no resumo
status, _corpo = chamar("GET", "/dashboard/kpis")
dashboard = "true" if status == 200 else "false"
if status == 200:
    print("4/4 dashboard ok")
else:
    aviso = f"GET /dashboard/kpis ficou FORA do teste: respondeu HTTP {status}."
    print(f"::warning::{aviso}")
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as saida:
            saida.write(f"**Atencao:** {aviso}\n\n")

pagina_max = max(0, min(info.get("totalPages", 1) - 1, 17))
if os.environ.get("GITHUB_ENV"):
    with open(os.environ["GITHUB_ENV"], "a", encoding="utf-8") as saida:
        saida.write(f"PAGINA_MAX={pagina_max}\nDASHBOARD={dashboard}\n")
print(f"PAGINA_MAX={pagina_max}")
