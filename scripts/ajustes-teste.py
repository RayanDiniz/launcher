#!/usr/bin/env python3
"""Monta o arquivo de ajustes do Início para as fotos do emulador.

Uso: ajustes-teste.py <prefs-atual.xml ou vazio> <componentes.txt> <fundo> <saida.xml> [tema] [formato]
Põe até 4 apps nos favoritos, 2 nos recentes e escolhe o fundo, o tema e o formato dos ícones, sem mexer no resto.
"""
import html
import json
import re
import sys

atual, componentes, fundo, saida = sys.argv[1:5]
tema = sys.argv[5] if len(sys.argv) > 5 else "claro"
formato = sys.argv[6] if len(sys.argv) > 6 else "upaon"
dados = {}
try:
    texto = open(atual, encoding="utf-8").read()
    m = re.search(r'<string name="ajustes">(.*?)</string>', texto, re.S)
    if m:
        dados = json.loads(html.unescape(m.group(1)))
except Exception:
    pass

linhas = [l.strip() for l in open(componentes, encoding="utf-8") if "/" in l and "rayandiniz" not in l]
chaves = []
for l in linhas:
    pacote, atividade = l.split("/", 1)
    if atividade.startswith("."):
        atividade = pacote + atividade
    chaves.append(f"{pacote}/{atividade}")

dados["app"] = "inicio-zinidtech"
dados["versao"] = 2
dados["favoritos"] = chaves[:4]
dados["recentes"] = chaves[6:8]
dados.setdefault("ocultos", [])
dados.setdefault("pastas", {"Trabalho": chaves[4:6]})
dados["aparencia"] = {"fundo": fundo, "icone": "medio", "colunas": 0, "relogio": "pequeno", "data": True,
                      "tema": tema, "formato": formato, "recentes": True}

valor = html.escape(json.dumps(dados, ensure_ascii=False), quote=True)
open(saida, "w", encoding="utf-8").write(
    "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n"
    f'<map>\n    <string name="ajustes">{valor}</string>\n</map>\n')
print("favoritos:", dados["favoritos"], "recentes:", dados["recentes"], "fundo:", fundo, "tema:", tema, "formato:", formato)
