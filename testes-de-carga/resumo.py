"""Gera o CSV do Aggregate Report e o resumo do run a partir do Dashboard do JMeter.

Uso: python3 resumo.py <dashboard>/statistics.json <saida>.csv
Termina com erro se alguma requisicao falhar ou se o p95 passar de 5 s (RNF04).
"""
import csv
import json
import os
import sys

LIMITE_P95_MS = 5000
COLUNAS = [("# Samples", "sampleCount"), ("Average", "meanResTime"), ("Median", "medianResTime"),
           ("90% Line", "pct1ResTime"), ("95% Line", "pct2ResTime"), ("99% Line", "pct3ResTime"),
           ("Min", "minResTime"), ("Max", "maxResTime"), ("Error %", "errorPct"), ("Throughput", "throughput"),
           ("Received KB/sec", "receivedKBytesPerSec"), ("Sent KB/sec", "sentKBytesPerSec")]

with open(sys.argv[1], encoding="utf-8") as arquivo:
    estatisticas = json.load(arquivo)
rotulos = sorted(r for r in estatisticas if r != "Total") + ["Total"]

with open(sys.argv[2], "w", newline="", encoding="utf-8") as arquivo:
    escritor = csv.writer(arquivo)
    escritor.writerow(["Label"] + [titulo for titulo, _ in COLUNAS])
    for rotulo in rotulos:
        escritor.writerow([rotulo] + [round(estatisticas[rotulo][campo], 2) for _, campo in COLUNAS])

linhas = ["| Endpoint | Amostras | Erros % | Media (ms) | p95 (ms) | Req/s |", "|---|---:|---:|---:|---:|---:|"]
for rotulo in rotulos:
    e = estatisticas[rotulo]
    linhas.append(f"| {rotulo} | {int(e['sampleCount'])} | {e['errorPct']:.2f} | {e['meanResTime']:.0f} | "
                  f"{e['pct2ResTime']:.0f} | {e['throughput']:.1f} |")
total = estatisticas["Total"]
passou = total["sampleCount"] > 0 and total["errorPct"] == 0 and total["pct2ResTime"] < LIMITE_P95_MS
linhas += ["", f"**Resultado: {'PASSOU' if passou else 'FALHOU'}** (criterio: 0% de erro e p95 abaixo de 5 s)"]
texto = "\n".join(linhas)
print(texto)
if os.environ.get("GITHUB_STEP_SUMMARY"):
    with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as saida:
        saida.write(texto + "\n")
sys.exit(0 if passou else 1)
