package com.rayandiniz.launcher.tv

import android.content.Context
import android.content.res.ColorStateList
import android.os.Build
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import com.rayandiniz.launcher.App
import com.rayandiniz.launcher.BaseActivity
import com.rayandiniz.launcher.Fontes
import com.rayandiniz.launcher.R
import com.rayandiniz.launcher.dp
import com.rayandiniz.launcher.dpf
import com.rayandiniz.launcher.fundoInterativo
import com.rayandiniz.launcher.texto
import com.rayandiniz.launcher.rotuloDeSecao

/**
 * Tela inicial da smart TV e da TV box: favoritos numa linha e todos os apps numa grade grande,
 * feitos para o controle remoto. Segurar OK (ou apertar Menu) num app abre as opções dele.
 */
class TvActivity : BaseActivity() {

    override val ehTv = true

    private lateinit var linhaFavoritos: LinearLayout
    private lateinit var rolagemFavoritos: HorizontalScrollView
    private lateinit var vazioFavoritos: TextView
    private lateinit var grade: GridView
    private lateinit var botaoAjustes: TextView
    private val adaptador = Adaptador()
    private var selecionadoNaGrade: View? = null

    private val larguraCard get() = dp(160)
    private val alturaCard get() = dp(90)
    /** Só escolhe o foco inicial uma vez, depois que a lista de apps chegou. */
    private var focoEscolhido = false

    override fun onCreate(estado: Bundle?) {
        super.onCreate(estado)
        val conteudo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            // Margem de segurança da TV (algumas cortam a borda da imagem).
            setPadding(dp(48), dp(27), dp(48), 0)
        }

        val topo = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topo.addView(texto(28f, Fontes.semi).apply { text = getString(R.string.app_name) },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        topo.addView(TextClock(this).apply {
            format24Hour = "EEE, d MMM  HH:mm"
            format12Hour = "EEE, d MMM  h:mm a"
            textSize = 20f
            typeface = Fontes.semi
            setTextColor(paleta.textoSuave)
            isFocusable = false
        })
        botaoAjustes = texto(16f, Fontes.semi).apply {
            text = "Ajustes"
            gravity = Gravity.CENTER
            setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_ajustes, 0, 0, 0)
            if (Build.VERSION.SDK_INT >= 23) compoundDrawableTintList = ColorStateList.valueOf(paleta.texto)
            compoundDrawablePadding = dp(8)
            setPadding(dp(16), 0, dp(20), 0)
            background = fundoInterativo(paleta.controle, dpf(12f))
            isFocusable = true
            isClickable = true
            setOnClickListener { abrirAjustes() }
        }
        topo.addView(botaoAjustes, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)).apply { marginStart = dp(24) })
        conteudo.addView(topo)

        conteudo.addView(rotulo("Favoritos"))
        val areaFav = FrameLayout(this)
        linhaFavoritos = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            clipChildren = false
            clipToPadding = false
        }
        rolagemFavoritos = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipChildren = false
            clipToPadding = false
            addView(linhaFavoritos)
        }
        vazioFavoritos = textoVazio("Segure OK num app (ou aperte Menu) e escolha Favoritar para ele aparecer aqui.").apply {
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, 0, 0)
        }
        areaFav.addView(rolagemFavoritos)
        areaFav.addView(vazioFavoritos, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, alturaCard + dp(40)))
        conteudo.addView(areaFav)

        conteudo.addView(rotulo("Apps"))
        grade = GridView(this).apply {
            adapter = adaptador
            numColumns = GridView.AUTO_FIT
            columnWidth = larguraCard
            stretchMode = GridView.STRETCH_SPACING_UNIFORM
            verticalSpacing = dp(16)
            horizontalSpacing = dp(12)
            setPadding(dp(8), dp(8), dp(8), dp(27))
            clipToPadding = false
            clipChildren = false
            selector = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
            isVerticalScrollBarEnabled = false
            setOnItemClickListener { _, view, posicao, _ -> abrirApp(adaptador.getItem(posicao), view) }
            setOnItemLongClickListener { _, _, posicao, _ ->
                opcoesDoApp(adaptador.getItem(posicao))
                true
            }
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, view: View?, posicao: Int, id: Long) = destacar(view)
                override fun onNothingSelected(p: AdapterView<*>?) = destacar(null)
            }
            setOnFocusChangeListener { _, temFoco -> destacar(if (temFoco) selectedView else null) }
        }
        conteudo.addView(grade, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        raiz.addView(conteudo, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    /** Os nomes das seções como na tela inicial do Upaon, um pouco maiores para ler de longe. */
    private fun rotulo(titulo: String) = rotuloDeSecao(titulo).apply {
        textSize = 16f
        setPadding(dp(8), dp(24), 0, dp(4))
    }

    /** O card com foco na grade cresce um pouco, como nas TVs. */
    private fun destacar(view: View?) {
        selecionadoNaGrade?.animate()?.scaleX(1f)?.scaleY(1f)?.setDuration(120)?.start()
        selecionadoNaGrade = view
        if (view != null && grade.hasFocus()) view.animate().scaleX(1.06f).scaleY(1.06f).setDuration(120).start()
    }

    override fun atualizar() {
        val focado = currentFocus?.tag as? App
        linhaFavoritos.removeAllViews()
        val favs = favoritos()
        for (app in favs) {
            val card = criarCard(app)
            card.isFocusable = true
            card.isClickable = true
            card.isLongClickable = true
            card.tag = app
            card.setOnClickListener { abrirApp(app, it) }
            card.setOnLongClickListener { opcoesDoApp(app); true }
            card.setOnFocusChangeListener { v, temFoco ->
                val escala = if (temFoco) 1.06f else 1f
                v.animate().scaleX(escala).scaleY(escala).setDuration(120).start()
            }
            linhaFavoritos.addView(card, LinearLayout.LayoutParams(larguraCard, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(16)
            })
            if (focado != null && focado.chave == app.chave) card.post { card.requestFocus() }
        }
        vazioFavoritos.visibility = if (favs.isEmpty() && catalogo.carregado) View.VISIBLE else View.GONE
        rolagemFavoritos.visibility = if (favs.isEmpty()) View.GONE else View.VISIBLE
        adaptador.trocar(visiveis())
        if (catalogo.carregado && (!focoEscolhido || currentFocus == null)) {
            focoEscolhido = true
            grade.post { focoInicial() }
        }
    }

    private fun focoInicial() {
        if (linhaFavoritos.childCount > 0) linhaFavoritos.getChildAt(0).requestFocus()
        else if (adaptador.count > 0) {
            grade.requestFocus()
            grade.setSelection(0)
        } else botaoAjustes.requestFocus()
    }

    // O botão Início do controle volta para o começo da tela.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        rolagemFavoritos.scrollTo(0, 0)
        grade.setSelection(0)
        focoInicial()
    }

    @Deprecated("Voltar no Android 5 a 12; nas versões novas o sistema chama o mesmo método.")
    override fun onBackPressed() {
        // Tela inicial não fecha com Voltar.
    }

    /** O botão Menu do controle abre as opções do app com foco. */
    override fun onKeyUp(codigo: Int, evento: KeyEvent): Boolean {
        if (codigo == KeyEvent.KEYCODE_MENU) {
            val app = (currentFocus?.tag as? App) ?: if (grade.hasFocus()) grade.selectedItem as? App else null
            if (app != null) {
                opcoesDoApp(app)
                return true
            }
        }
        return super.onKeyUp(codigo, evento)
    }

    /** Card 16:9: banner da TV, ou o ícone no meio quando o app não tem banner; nome embaixo. */
    private fun criarCard(app: App?): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            clipChildren = false
            clipToPadding = false
        }
        val imagem = Proporcao16x9(this).apply {
            background = fundoInterativo(paleta.superficie, dpf(12f), dp(3))
            isDuplicateParentStateEnabled = true
            setPadding(dp(3), dp(3), dp(3), dp(3))
            clipToOutline = true
        }
        val banner = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        val icone = ImageView(this).apply { visibility = View.GONE }
        imagem.addView(banner, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        imagem.addView(icone, FrameLayout.LayoutParams(dp(56), dp(56), Gravity.CENTER))
        card.addView(imagem, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        card.addView(texto(13f, Fontes.semi, paleta.textoSuave).apply {
            setPadding(dp(4), dp(8), dp(4), 0)
            isDuplicateParentStateEnabled = true
        })
        if (app != null) preencher(card, app)
        return card
    }

    private fun preencher(card: LinearLayout, app: App) {
        val imagem = card.getChildAt(0) as ViewGroup
        val banner = imagem.getChildAt(0) as ImageView
        val icone = imagem.getChildAt(1) as ImageView
        val nome = card.getChildAt(1) as TextView
        nome.text = app.nome
        card.contentDescription = app.nome
        banner.visibility = View.VISIBLE
        icone.visibility = View.GONE
        icone.setImageDrawable(null)
        catalogo.banner(app, banner, larguraCard, alturaCard) {
            banner.visibility = View.GONE
            icone.visibility = View.VISIBLE
            catalogo.icone(app, icone, dp(56), ajustes.aparencia.formato)
        }
    }

    private inner class Adaptador : BaseAdapter() {
        private var itens: List<App> = emptyList()

        fun trocar(novos: List<App>) {
            if (novos == itens) return
            itens = novos
            notifyDataSetChanged()
        }

        override fun getCount() = itens.size
        override fun getItem(posicao: Int) = itens[posicao]
        override fun getItemId(posicao: Int) = itens[posicao].chave.hashCode().toLong()
        override fun hasStableIds() = true

        override fun getView(posicao: Int, reaproveitar: View?, pai: ViewGroup): View {
            val card = (reaproveitar as? LinearLayout) ?: criarCard(null)
            card.scaleX = 1f
            card.scaleY = 1f
            preencher(card, itens[posicao])
            return card
        }
    }
}

/** Moldura que mantém a proporção 16:9 da TV, pela largura. */
class Proporcao16x9(contexto: Context) : FrameLayout(contexto) {
    override fun onMeasure(larguraSpec: Int, alturaSpec: Int) {
        val largura = MeasureSpec.getSize(larguraSpec)
        super.onMeasure(larguraSpec, MeasureSpec.makeMeasureSpec(largura * 9 / 16, MeasureSpec.EXACTLY))
    }
}
