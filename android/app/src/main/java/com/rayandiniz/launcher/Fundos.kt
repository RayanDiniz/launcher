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
    "sistema" -> "O papel de parede do aparelho"
    "grade" -> "ZinidTech Grade"
    "brilho" -> "ZinidTech Brilho"
    "linhas" -> "ZinidTech Linhas"
    else -> "Liso escuro"
}

/**
 * Os papéis de parede da ZinidTech, desenhados pelo próprio app (não ocupam espaço em imagem
 * e ficam nítidos em qualquer tela). Sempre escuros, com um só destaque vermelho.
 * @param dp quantos pixels tem 1 dp nesta tela.
 */
class FundoZinid(private val tipo: String, private val dp: Float) : Drawable() {

    private val base = Paint()
    private val brilho1 = Paint(Paint.ANTI_ALIAS_FLAG)
    private val brilho2 = Paint(Paint.ANTI_ALIAS_FLAG)
    private val traco = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * dp
        color = 0x0FFFFFFF
    }
    private val tracoVermelho = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * dp
        color = 0x66E32636
    }
    private val caixa = RectF()

    override fun onBoundsChange(b: Rect) {
        super.onBoundsChange(b)
        val w = b.width().toFloat()
        val h = b.height().toFloat()
        base.shader = LinearGradient(0f, 0f, 0f, h, 0xFF1C1D23.toInt(), Cores.FUNDO, Shader.TileMode.CLAMP)
        val r = max(w, h)
        when (tipo) {
            "brilho" -> {
                brilho1.shader = RadialGradient(w * 0.1f, h * 0.95f, r * 0.75f, 0x59E32636, 0x00E32636, Shader.TileMode.CLAMP)
                brilho2.shader = RadialGradient(w * 0.95f, h * 0.05f, r * 0.55f, 0x1FE32636, 0x00E32636, Shader.TileMode.CLAMP)
            }
            else -> {
                brilho1.shader = RadialGradient(w * 1.0f, 0f, r * 0.6f, 0x2EE32636, 0x00E32636, Shader.TileMode.CLAMP)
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
        c.drawRect(b, brilho1)
        if (brilho2.shader != null) c.drawRect(b, brilho2)
    }

    /** Quadrados arredondados como os do ícone do Início, bem apagados, com alguns em vermelho. */
    private fun desenharGrade(c: Canvas, b: Rect) {
        val passo = 64f * dp
        val lado = 22f * dp
        val raio = 6f * dp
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
