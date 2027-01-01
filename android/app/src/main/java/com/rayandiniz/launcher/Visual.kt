package com.rayandiniz.launcher

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.TextView

/**
 * As cores do Upaon, o sistema da ZinidTech (upaon-os, libs/libtela/src/tema.rs e docs/24-temas.md).
 * O azul-maré é o único destaque; o vermelho da marca fica só em detalhes. O claro é o padrão, como no Upaon.
 */
class Paleta(
    val escuro: Boolean,
    /** O fundo da tela, num degradê do topo para a base. */
    val fundoTopo: Int,
    val fundoBase: Int,
    /** Painéis e a busca. */
    val superficie: Int,
    /** Um nível acima: cards, menus, avisos. */
    val elevada: Int,
    /** Botões e pílulas. */
    val controle: Int,
    val controleForte: Int,
    /** Campos de texto. */
    val campo: Int,
    val texto: Int,
    val textoSuave: Int,
    val textoApagado: Int,
    val borda: Int,
    /** O azul-maré: foco, seleção e botão principal. */
    val destaque: Int,
    val sobreDestaque: Int,
    /** O vermelho da ZinidTech. */
    val marca: Int,
    /** A barra de baixo, já com a opacidade do Upaon (o fundo aparece um pouco atrás). */
    val barra: Int,
)

object Tema {
    val CLARO = Paleta(
        escuro = false,
        fundoTopo = 0xFFF3F5F7.toInt(), fundoBase = 0xFFE6E9ED.toInt(),
        superficie = 0xFFFAFBFC.toInt(), elevada = 0xFFFFFFFF.toInt(),
        controle = 0xFFEDEFF2.toInt(), controleForte = 0xFFE1E5EA.toInt(), campo = 0xFFFFFFFF.toInt(),
        texto = 0xFF1A1D22.toInt(), textoSuave = 0xFF5B626C.toInt(), textoApagado = 0xFF9AA0A8.toInt(),
        borda = 0xFFD8DCE1.toInt(),
        destaque = 0xFF2566C8.toInt(), sobreDestaque = 0xFFFFFFFF.toInt(),
        marca = 0xFFE32636.toInt(),
        barra = comOpacidade(0xF5F6F8, 214),
    )

    val ESCURO = Paleta(
        escuro = true,
        fundoTopo = 0xFF191C21.toInt(), fundoBase = 0xFF101216.toInt(),
        superficie = 0xFF1E2126.toInt(), elevada = 0xFF262A30.toInt(),
        controle = 0xFF2B2F36.toInt(), controleForte = 0xFF353A42.toInt(), campo = 0xFF15171B.toInt(),
        texto = 0xFFE4E7EB.toInt(), textoSuave = 0xFF9AA2AD.toInt(), textoApagado = 0xFF6B727C.toInt(),
        borda = 0xFF2E333A.toInt(),
        destaque = 0xFF5A9BF0.toInt(), sobreDestaque = 0xFF0F1722.toInt(),
        marca = 0xFFE32636.toInt(),
        barra = comOpacidade(0x111317, 222),
    )

    /** As cores dos ícones de letra, as mesmas da tela inicial do Upaon no celular (sistema/vitral/src/movel.rs). */
    val CORES_DOS_ICONES = intArrayOf(
        0xFF2566C8.toInt(), 0xFF1F9D8A.toInt(), 0xFFD9822B.toInt(),
        0xFF8A4FD1.toInt(), 0xFFC8484F.toInt(), 0xFF3C8D3F.toInt(),
    )

    /** A paleta em uso. Troca quando a tela abre ou quando você muda o tema em Aparência. */
    @Volatile var atual: Paleta = CLARO

    fun comOpacidade(rgb: Int, opacidade: Int): Int = (opacidade shl 24) or (rgb and 0xFFFFFF)

    /** "claro", "escuro" ou "sistema" (segue o modo escuro do Android). */
    fun escolher(contexto: Context, tema: String): Paleta = when (tema) {
        "escuro" -> ESCURO
        "sistema" -> {
            val noite = contexto.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            if (noite == Configuration.UI_MODE_NIGHT_YES) ESCURO else CLARO
        }
        else -> CLARO
    }

    /** A cor do ícone de letra de um app: a soma dos bytes do nome, como no Upaon, para cada app ter a sua. */
    fun corDoIcone(nome: String): Int {
        val soma = nome.toByteArray(Charsets.UTF_8).sumOf { it.toInt() and 0xFF }
        return CORES_DOS_ICONES[soma % CORES_DOS_ICONES.size]
    }

    /** O raio do quadrado dos ícones do Upaon: 16 de 60 pontos. */
    fun raioDoIcone(lado: Int): Float = lado * 16f / 60f
}

/** Inter, a fonte do Upaon, que vai junto com o app e funciona sem internet. */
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

fun fundo(cor: Int, raio: Float, borda: Int = 0, corBorda: Int = Color.TRANSPARENT): GradientDrawable =
    GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = raio
        setColor(cor)
        if (borda > 0) setStroke(borda, corBorda)
    }

/**
 * Fundo que reage ao toque e ao foco do controle, como no Upaon: o foco é um contorno azul-maré
 * de 3 dp (nunca só uma cor), e o toque escurece um pouco.
 */
fun Context.fundoInterativo(cor: Int, raio: Float, bordaFoco: Int = dp(3)): Drawable {
    val p = Tema.atual
    val foco = fundo(if (Color.alpha(cor) == 0) Color.TRANSPARENT else p.elevada, raio, bordaFoco, p.destaque)
    return StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_focused), foco)
        addState(intArrayOf(android.R.attr.state_selected), foco)
        addState(intArrayOf(android.R.attr.state_pressed), fundo(Tema.comOpacidade(p.controleForte, 0xE6), raio))
        addState(intArrayOf(), fundo(cor, raio))
    }
}

fun Context.texto(
    tamanhoSp: Float,
    fonte: Typeface = Fontes.regular,
    cor: Int = Tema.atual.texto,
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

/** O rótulo de uma seção, como "Abertos" e "Apps" na tela inicial do Upaon. */
fun Context.rotuloDeSecao(titulo: String): TextView = texto(13f, Fontes.semi, Tema.atual.textoSuave).apply {
    text = titulo
    setPadding(dp(4), dp(20), 0, dp(10))
}

/** Botão redondo de ícone, com 48 dp (o alvo de toque do Upaon é 44). */
fun Context.botaoIcone(icone: Int, descricao: String, aoTocar: (View) -> Unit): ImageView =
    ImageView(this).apply {
        setImageResource(icone)
        imageTintList = ColorStateList.valueOf(Tema.atual.texto)
        contentDescription = descricao
        scaleType = ImageView.ScaleType.CENTER
        background = fundoInterativo(Color.TRANSPARENT, dpf(24f), dp(2))
        isFocusable = true
        isClickable = true
        setOnClickListener(aoTocar)
        minimumWidth = dp(48)
        minimumHeight = dp(48)
    }

/** Pílula de categoria ou pasta. Escolhida: azul-maré, como a seleção no Upaon. */
fun Context.chip(texto: String, selecionado: Boolean): TextView {
    val p = Tema.atual
    return texto(14f, Fontes.semi, if (selecionado) p.sobreDestaque else p.texto).apply {
        text = texto
        gravity = Gravity.CENTER
        setPadding(dp(16), 0, dp(16), 0)
        minHeight = dp(40)
        isFocusable = true
        isClickable = true
        background = if (selecionado) fundo(p.destaque, dpf(20f)) else fundoInterativo(p.controle, dpf(20f), dp(2))
    }
}
