package com.rayandiniz.launcher

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.text.SpannableString
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.TextView

/** Cores do padrão visual dos apps da ZinidTech (zinidtech-apps/padrao/PADRAO-VISUAL.md). */
object Cores {
    const val FUNDO = 0xFF101114.toInt()
    const val PAINEL = 0xFF17181D.toInt()
    const val SUPERFICIE = 0xFF202127.toInt()
    const val SUPERFICIE_ALTA = 0xFF2A2B32.toInt()
    const val BORDA = 0xFF303139.toInt()
    const val BRANCO = Color.WHITE
    const val CINZA = 0xFFA1A1AA.toInt()
    const val CINZA_FRACO = 0xFF71717A.toInt()
    const val VERMELHO = 0xFFE32636.toInt()
    const val VERMELHO_ESCURO = 0xFFC91D2B.toInt()
    const val VERMELHO_SUAVE = 0x33E32636
}

/** Inter, que vai junto com o app e funciona sem internet. */
object Fontes {
    @Volatile private var carregadas = false
    lateinit var regular: Typeface; private set
    lateinit var semi: Typeface; private set
    lateinit var negrito: Typeface; private set

    fun iniciar(contexto: Context) {
        if (carregadas) return
        synchronized(this) {
            if (carregadas) return
            val assets = contexto.applicationContext.assets
            regular = carregar(assets, "fontes/Inter-Regular.otf", Typeface.NORMAL)
            semi = carregar(assets, "fontes/Inter-SemiBold.otf", Typeface.BOLD)
            negrito = carregar(assets, "fontes/Inter-Bold.otf", Typeface.BOLD)
            carregadas = true
        }
    }

    private fun carregar(assets: android.content.res.AssetManager, arquivo: String, reserva: Int): Typeface =
        try {
            Typeface.createFromAsset(assets, arquivo)
        } catch (e: Exception) {
            Typeface.create(Typeface.SANS_SERIF, reserva)
        }
}

fun Context.dp(valor: Int): Int = (valor * resources.displayMetrics.density + 0.5f).toInt()
fun Context.dpf(valor: Float): Float = valor * resources.displayMetrics.density

/** Título com o ponto vermelho da marca: "Apps." */
fun tituloComPonto(texto: String): CharSequence {
    val s = SpannableString("$texto.")
    s.setSpan(ForegroundColorSpan(Cores.VERMELHO), s.length - 1, s.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    return s
}

fun fundo(cor: Int, raio: Float, borda: Int = 0, corBorda: Int = Color.TRANSPARENT): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = raio
        setColor(cor)
        if (borda > 0) setStroke(borda, corBorda)
    }

/**
 * Fundo que reage ao toque e ao foco do controle remoto:
 * parado = cor dada; tocado = superfície alta; com foco ou selecionado = borda vermelha.
 */
fun Context.fundoInterativo(cor: Int, raio: Float, bordaFoco: Int = dp(3)): Drawable {
    val foco = fundo(Cores.SUPERFICIE_ALTA, raio, bordaFoco, Cores.VERMELHO)
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_focused), foco)
        addState(intArrayOf(android.R.attr.state_selected), foco)
        addState(intArrayOf(android.R.attr.state_pressed), fundo(Cores.SUPERFICIE_ALTA, raio))
        addState(intArrayOf(), fundo(cor, raio))
    }
}

fun Context.texto(
    tamanhoSp: Float,
    fonte: Typeface = Fontes.regular,
    cor: Int = Cores.BRANCO,
    linhas: Int = 1,
): TextView = TextView(this).apply {
    setTextSize(TypedValue.COMPLEX_UNIT_SP, tamanhoSp)
    typeface = fonte
    setTextColor(cor)
    includeFontPadding = false
    if (linhas > 0) {
        maxLines = linhas
        ellipsize = TextUtils.TruncateAt.END
    }
}

/** Botão redondo de ícone, com 48 dp (toque mínimo do padrão). */
fun Context.botaoIcone(icone: Int, descricao: String, aoTocar: (View) -> Unit): ImageView =
    ImageView(this).apply {
        setImageResource(icone)
        imageTintList = ColorStateList.valueOf(Cores.BRANCO)
        contentDescription = descricao
        scaleType = ImageView.ScaleType.CENTER
        background = fundoInterativo(Color.TRANSPARENT, dpf(24f), dp(2))
        isFocusable = true
        isClickable = true
        setOnClickListener(aoTocar)
        minimumWidth = dp(48)
        minimumHeight = dp(48)
    }

/** Pílula (chip) de categoria ou pasta. Selecionada: borda vermelha e fundo vermelho suave. */
fun Context.chip(texto: String, selecionado: Boolean): TextView = texto(14f, Fontes.semi).apply {
    text = texto
    gravity = Gravity.CENTER
    setPadding(dp(16), 0, dp(16), 0)
    minHeight = dp(40)
    isFocusable = true
    isClickable = true
    background = if (selecionado) {
        fundo(Cores.VERMELHO_SUAVE, dpf(20f), dp(1), Cores.VERMELHO)
    } else {
        fundoInterativo(Cores.SUPERFICIE, dpf(20f), dp(2))
    }
}
