package com.rayandiniz.launcher

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import kotlin.math.max

/** Nome que aparece no menu para cada fundo. */
fun nomeDoFundo(fundo: String): String = when (fundo) {
    "upaon" -> "Upaon (o degradê do sistema)"
    "sistema" -> "O papel de parede do aparelho"
    "grade" -> "ZinidTech Grade"
    "brilho" -> "ZinidTech Brilho"
    "linhas" -> "ZinidTech Linhas"
    else -> "Liso"
}

/**
 * Os fundos desenhados pelo próprio app (não ocupam espaço em imagem e ficam nítidos em qualquer tela).
 * Todos partem do degradê do Upaon no tema em uso (claro ou escuro); Grade, Brilho e Linhas
 * põem por cima os desenhos da ZinidTech, com um só destaque vermelho.
 * @param dp quantos pixels tem 1 dp nesta tela.
 */
class FundoZinid(private val tipo: String, private val dp: Float, private val p: Paleta = Tema.atual) : Drawable() {

    private val base = Paint()
    private val brilho1 = Paint(Paint.ANTI_ALIAS_FLAG)
    private val brilho2 = Paint(Paint.ANTI_ALIAS_FLAG)
    private val traco = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * dp
        color = Tema.comOpacidade(p.texto, if (p.escuro) 0x10 else 0x14)
    }
    private val tracoVermelho = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * dp
        color = Tema.comOpacidade(p.marca, 0x66)
    }
    private val caixa = RectF()

    override fun onBoundsChange(b: Rect) {
        super.onBoundsChange(b)
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        val cor = if (tipo == "liso") p.fundoTopo else p.fundoBase
        base.shader = LinearGradient(0f, 0f, 0f, h, p.fundoTopo, cor, Shader.TileMode.CLAMP)
        val r = max(w, h)
        val forte = if (p.escuro) 0x59 else 0x33
        val fraco = if (p.escuro) 0x2E else 0x1F
        when (tipo) {
            "brilho" -> {
                brilho1.shader = RadialGradient(w * 0.1f, h * 0.95f, r * 0.75f, Tema.comOpacidade(p.marca, forte), Tema.comOpacidade(p.marca, 0), Shader.TileMode.CLAMP)
                brilho2.shader = RadialGradient(w * 0.95f, h * 0.05f, r * 0.55f, Tema.comOpacidade(p.destaque, fraco), Tema.comOpacidade(p.destaque, 0), Shader.TileMode.CLAMP)
            }
            "grade", "linhas" -> {
                brilho1.shader = RadialGradient(w * 1.0f, 0f, r * 0.6f, Tema.comOpacidade(p.marca, fraco), Tema.comOpacidade(p.marca, 0), Shader.TileMode.CLAMP)
                brilho2.shader = null
            }
            else -> {
                brilho1.shader = null
                brilho2.shader = null
            }
        }
    }

    override fun draw(c: Canvas) {
        val b = bounds
        c.drawRect(b, base)
        when (tipo) {
            "grade" -> desenharGrade(c, b)
            "linhas" -> desenharLinhas(c, b)
        }
        if (brilho1.shader != null) c.drawRect(b, brilho1)
        if (brilho2.shader != null) c.drawRect(b, brilho2)
    }

    /** Quadrados arredondados como os ícones do Upaon, bem apagados, com alguns em vermelho. */
    private fun desenharGrade(c: Canvas, b: Rect) {
        val passo = 64f * dp
        val lado = 22f * dp
        val raio = lado * 16f / 60f
        var linha = 0
        var y = b.top + passo * 0.6f
        while (y < b.bottom) {
            var coluna = 0
            var x = b.left + passo * 0.5f
            while (x < b.right) {
                caixa.set(x, y, x + lado, y + lado)
                // Um em cada 23, sempre nos mesmos lugares: o destaque vermelho.
                val vermelho = (linha * 7 + coluna * 5) % 23 == 3
                c.drawRoundRect(caixa, raio, raio, if (vermelho) tracoVermelho else traco)
                x += passo
                coluna++
            }
            y += passo
            linha++
        }
    }

    /** Linhas finas na diagonal e uma em vermelho. */
    private fun desenharLinhas(c: Canvas, b: Rect) {
        val passo = 28f * dp
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        var i = 0
        var x = -h
        while (x < w) {
            c.drawLine(x, h, x + h, 0f, if (i == 9) tracoVermelho else traco)
            x += passo
            i++
        }
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(filtro: ColorFilter?) {}
    @Deprecated("Exigido pela classe Drawable.")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}
