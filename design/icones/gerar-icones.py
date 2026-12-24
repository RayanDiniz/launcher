#!/usr/bin/env python3
"""Gera os ícones do Início (launcher da ZinidTech) a partir do mesmo desenho.

O desenho: quatro quadrados arredondados (a grade de apps), em branco,
com um único quadrado em vermelho ZinidTech. Segue design/icones/ESTILO.md.

Uso: python3 design/icones/gerar-icones.py   (precisa do Pillow)
Escreve:
  android/app/src/main/res/drawable/ic_launcher_foreground.xml, ic_launcher_monochrome.xml
  android/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml, mipmap-anydpi/ic_launcher.xml
  android/app/src/tv/res/drawable-xhdpi/banner.png   (banner da TV, 320x180)
  design/icones/inicio.svg, inicio-1024.png
  play-store/icone-512.png, play-store/banner-tv-1280x720.png
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

RAIZ = Path(__file__).resolve().parents[2]
RES = RAIZ / "android/app/src/main/res"
FONTE = RAIZ / "android/app/src/main/assets/fontes/Inter-Bold.otf"

FUNDO = "#101114"
FUNDO_ALTO = "#1C1D23"
BRANCO = "#FFFFFF"
VERMELHO = "#E32636"

# Grade no espaço de 108 (ícone adaptativo do Android): 44 de lado, centralizada.
LADO, VAO, RAIO, TRACO = 18.0, 8.0, 5.0, 5.0
INICIO = 54 - (LADO * 2 + VAO) / 2
QUADRADOS = [  # (x, y, vermelho?)
    (INICIO, INICIO, False),
    (INICIO + LADO + VAO, INICIO, True),
    (INICIO, INICIO + LADO + VAO, False),
    (INICIO + LADO + VAO, INICIO + LADO + VAO, False),
]


def caminho(x, y, s=LADO, r=RAIO):
    f = lambda v: f"{v:g}"
    return (f"M{f(x + r)},{f(y)}H{f(x + s - r)}A{f(r)},{f(r)} 0,0 1,{f(x + s)} {f(y + r)}"
            f"V{f(y + s - r)}A{f(r)},{f(r)} 0,0 1,{f(x + s - r)} {f(y + s)}"
            f"H{f(x + r)}A{f(r)},{f(r)} 0,0 1,{f(x)} {f(y + s - r)}"
            f"V{f(y + r)}A{f(r)},{f(r)} 0,0 1,{f(x + r)} {f(y)}Z")


def paths_xml(mono=False):
    linhas = []
    for x, y, vermelho in QUADRADOS:
        cor = BRANCO if (mono or not vermelho) else VERMELHO
        linhas.append(
            f'    <path android:pathData="{caminho(x, y)}" android:strokeColor="{cor}" '
            f'android:strokeWidth="{TRACO:g}" android:strokeLineJoin="round" />')
    return "\n".join(linhas)


def vetor(conteudo, tamanho="108dp"):
    return ('<?xml version="1.0" encoding="utf-8"?>\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            f'    android:width="{tamanho}" android:height="{tamanho}"\n'
            '    android:viewportWidth="108" android:viewportHeight="108">\n'
            f"{conteudo}\n</vector>\n")


def escrever(caminho_arq, texto):
    caminho_arq.parent.mkdir(parents=True, exist_ok=True)
    caminho_arq.write_text(texto, encoding="utf-8")


def android():
    escrever(RES / "drawable/ic_launcher_foreground.xml", vetor(paths_xml()))
    escrever(RES / "drawable/ic_launcher_monochrome.xml", vetor(paths_xml(mono=True)))
    escrever(RES / "mipmap-anydpi-v26/ic_launcher.xml",
             '<?xml version="1.0" encoding="utf-8"?>\n'
             '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
             '    <background android:drawable="@color/ic_launcher_background" />\n'
             '    <foreground android:drawable="@drawable/ic_launcher_foreground" />\n'
             '    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />\n'
             '</adaptive-icon>\n')
    # Android 5 a 7: ícone quadrado com cantos redondos, desenho maior.
    fundo = f'    <path android:pathData="{caminho(4, 4, 100, 22.5)}" android:fillColor="{FUNDO}" />'
    grupo = ('    <group android:scaleX="1.35" android:scaleY="1.35" '
             'android:pivotX="54" android:pivotY="54">\n' + paths_xml() + "\n    </group>")
    escrever(RES / "mipmap-anydpi/ic_launcher.xml", vetor(fundo + "\n" + grupo, "48dp"))


def svg():
    quadrados = "\n".join(
        f'  <rect x="{x:g}" y="{y:g}" width="{LADO:g}" height="{LADO:g}" rx="{RAIO:g}" fill="none" '
        f'stroke="{VERMELHO if v else BRANCO}" stroke-width="{TRACO:g}"/>' for x, y, v in QUADRADOS)
    texto = (f'<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 108 108">\n'
             f'  <defs><linearGradient id="fundo" x1="0" y1="0" x2="0" y2="1">'
             f'<stop offset="0" stop-color="{FUNDO_ALTO}"/><stop offset="1" stop-color="{FUNDO}"/>'
             f'</linearGradient></defs>\n'
             f'  <rect width="108" height="108" rx="24.3" fill="url(#fundo)"/>\n'
             f'  <g transform="translate(54 54) scale(1.18) translate(-54 -54)">\n{quadrados}\n  </g>\n</svg>\n')
    escrever(RAIZ / "design/icones/inicio.svg", texto)


def desenhar(img, cx, cy, escala):
    """Desenha a grade com centro em (cx, cy); escala = pixels por unidade de 108."""
    d = ImageDraw.Draw(img)
    for x, y, v in QUADRADOS:
        x0 = cx + (x - 54) * escala
        y0 = cy + (y - 54) * escala
        d.rounded_rectangle([x0, y0, x0 + LADO * escala, y0 + LADO * escala], radius=RAIO * escala,
                            outline=VERMELHO if v else BRANCO, width=max(1, round(TRACO * escala)))


def degrade(w, h):
    img = Image.new("RGB", (w, h), FUNDO)
    d = ImageDraw.Draw(img)
    a = tuple(int(FUNDO_ALTO[i:i + 2], 16) for i in (1, 3, 5))
    b = tuple(int(FUNDO[i:i + 2], 16) for i in (1, 3, 5))
    for linha in range(h):
        t = linha / max(1, h - 1)
        d.line([(0, linha), (w, linha)], fill=tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)))
    return img


def icone_png(tamanho, destino, cantos=True):
    s = tamanho * 4  # desenha grande e reduz, para suavizar as bordas
    img = degrade(s, s).convert("RGBA")
    desenhar(img, s / 2, s / 2, s / 108 * 1.18)
    if cantos:
        mascara = Image.new("L", (s, s), 0)
        ImageDraw.Draw(mascara).rounded_rectangle([0, 0, s - 1, s - 1], radius=s * 0.225, fill=255)
        img.putalpha(mascara)
    img = img.resize((tamanho, tamanho), Image.LANCZOS)
    destino.parent.mkdir(parents=True, exist_ok=True)
    img.save(destino)


def banner_png(w, h, destino):
    s = 4
    img = degrade(w * s, h * s).convert("RGBA")
    altura_grade = h * s * 0.42
    escala = altura_grade / 44
    cx = w * s * 0.27
    cy = h * s / 2
    desenhar(img, cx, cy, escala)
    d = ImageDraw.Draw(img)
    fonte = ImageFont.truetype(str(FONTE), int(h * s * 0.24))
    x = cx + altura_grade * 0.5 + w * s * 0.06
    caixa = d.textbbox((0, 0), "Início", font=fonte)
    y = cy - (caixa[1] + caixa[3]) / 2
    d.text((x, y), "Início", font=fonte, fill=BRANCO)
    d.text((x + caixa[2], y), ".", font=fonte, fill=VERMELHO)
    img = img.resize((w, h), Image.LANCZOS)
    destino.parent.mkdir(parents=True, exist_ok=True)
    img.save(destino)


if __name__ == "__main__":
    android()
    svg()
    icone_png(1024, RAIZ / "design/icones/inicio-1024.png")
    icone_png(512, RAIZ / "play-store/icone-512.png", cantos=False)
    banner_png(320, 180, RAIZ / "android/app/src/tv/res/drawable-xhdpi/banner.png")
    banner_png(1280, 720, RAIZ / "play-store/banner-tv-1280x720.png")
    print("Ícones gerados.")
