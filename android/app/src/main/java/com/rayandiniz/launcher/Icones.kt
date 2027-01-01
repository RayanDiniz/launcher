package com.rayandiniz.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build

/**
 * Os ícones com a cara do Upaon: todos no mesmo quadrado arredondado (raio de 16 em 60 pontos),
 * como na tela inicial do sistema.
 */
object Icones {

    private fun quadrado(lado: Int): Path {
        val raio = Tema.raioDoIcone(lado)
        return Path().apply { addRoundRect(RectF(0f, 0f, lado.toFloat(), lado.toFloat()), raio, raio, Path.Direction.CW) }
    }

    /**
     * O ícone do próprio app recortado no quadrado do Upaon. Ícones adaptáveis (Android 8+) enchem o quadrado;
     * os antigos ficam no meio de uma placa da cor dos cards do tema.
     */
    fun upaon(d: Drawable, lado: Int, p: Paleta): Bitmap {
        val n = lado.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.clipPath(quadrado(n))
        val desenho = d.constantState?.newDrawable()?.mutate() ?: d
        if (Build.VERSION.SDK_INT >= 26 && desenho is AdaptiveIconDrawable) {
            // Só os 2/3 do meio de um ícone adaptável aparecem; o resto é sobra para a máscara.
            val sobra = n / 4
            for (camada in listOfNotNull(desenho.background, desenho.foreground)) {
                camada.setBounds(-sobra, -sobra, n + sobra, n + sobra)
                camada.draw(c)
            }
        } else {
            c.drawColor(if (p.escuro) p.controleForte else p.elevada)
            val margem = n / 8
            desenho.setBounds(margem, margem, n - margem, n - margem)
            desenho.draw(c)
        }
        return bmp
    }

    /** A inicial do app em branco num quadrado colorido, igual aos ícones da tela inicial do Upaon. */
    fun letra(nome: String, lado: Int): Bitmap {
        val n = lado.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val fundo = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Tema.corDoIcone(nome) }
        val raio = Tema.raioDoIcone(n)
        c.drawRoundRect(RectF(0f, 0f, n.toFloat(), n.toFloat()), raio, raio, fundo)
        val inicial = inicialDe(nome)
        val letra = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = n * 26f / 60f
            textAlign = Paint.Align.CENTER
            typeface = try { Fontes.negrito } catch (e: UninitializedPropertyAccessException) { null }
        }
        val y = n / 2f - (letra.descent() + letra.ascent()) / 2f
        c.drawText(inicial, n / 2f, y, letra)
        return bmp
    }

    /** A primeira letra (ou símbolo) do nome, em maiúscula. */
    fun inicialDe(nome: String): String {
        val texto = nome.trim()
        if (texto.isEmpty()) return "?"
        val fim = texto.offsetByCodePoints(0, 1)
        return texto.substring(0, fim).uppercase()
    }
}
