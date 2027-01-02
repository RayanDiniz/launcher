package com.rayandiniz.launcher.celular

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.StateListDrawable
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.DragEvent
import android.view.GestureDetector
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.AbsListView
import android.widget.AdapterView
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextClock
import android.widget.TextView
import com.rayandiniz.launcher.App
import com.rayandiniz.launcher.BaseActivity
import com.rayandiniz.launcher.Categoria
import com.rayandiniz.launcher.Fontes
import com.rayandiniz.launcher.Organizacao
import com.rayandiniz.launcher.R
import com.rayandiniz.launcher.botaoIcone
import com.rayandiniz.launcher.chip
import com.rayandiniz.launcher.dp
import com.rayandiniz.launcher.dpf
import com.rayandiniz.launcher.fundo
import com.rayandiniz.launcher.fundoInterativo
import com.rayandiniz.launcher.rotuloDeSecao
import com.rayandiniz.launcher.texto
import kotlin.math.abs

/**
 * Tela inicial do celular com a cara da Edição Móvel do Upaon: os apps abertos por último em cima,
 * a grade de ícones no quadrado arredondado do Upaon embaixo, e a barra translúcida com a busca.
 * Deslizar para cima no fim da tela (ou tocar na busca) abre a busca, com categorias e pastas.
 */
class InicioActivity : BaseActivity() {

    override val ehTv = false

    /** Filtro escolhido na busca: Todos, uma categoria ou uma pasta. */
    private sealed class Filtro {
        object Todos : Filtro()
        data class DaCategoria(val categoria: Categoria) : Filtro()
        data class DaPasta(val nome: String) : Filtro()
    }

    private var filtro: Filtro = Filtro.Todos

    private lateinit var pagina: LinearLayout
    private lateinit var rolagem: ScrollView
    private lateinit var hora: TextClock
    private lateinit var data: TextClock
    private lateinit var rotuloRecentes: TextView
    private lateinit var listaRecentes: LinearLayout
    private lateinit var rotuloFavoritos: TextView
    private lateinit var gradeFavoritos: GridView
    private lateinit var rotuloApps: TextView
    private lateinit var gradeInicio: GridView
    private lateinit var barra: LinearLayout

    private lateinit var busca: LinearLayout
    private lateinit var campo: EditText
    private lateinit var chips: LinearLayout
    private lateinit var gradeBusca: GridView
    private lateinit var vazioBusca: TextView

    private val adaptadorFavoritos = Adaptador()
    private val adaptadorInicio = Adaptador()
    private val adaptadorBusca = Adaptador()
    private lateinit var gestos: GestureDetector

    override fun onCreate(estado: Bundle?) {
        super.onCreate(estado)
        montarInicio()
        montarBusca()
        gestos = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            // Segurar num lugar vazio da tela inicial abre a aparência (tema, papel de parede, ícones).
            override fun onLongPress(e: MotionEvent) {
                if (busca.visibility == View.VISIBLE || !lugarVazio(e)) return
                pagina.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                abrirAparencia()
            }

            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (abs(vy) < abs(vx) || abs(vy) < dpf(600f)) return false
                // Para cima, quando a tela inicial já está no fim: abre a busca.
                if (vy < 0 && busca.visibility != View.VISIBLE && !rolagem.canScrollVertically(1)) {
                    abrirBusca(focarCampo = false)
                    return true
                }
                if (vy > 0 && busca.visibility == View.VISIBLE && !gradeBusca.canScrollVertically(-1)) {
                    fecharBusca()
                    return true
                }
                return false
            }
        })
    }

    private fun dentro(v: View, e: MotionEvent): Boolean {
        if (v.visibility != View.VISIBLE || v.width == 0) return false
        val local = IntArray(2)
        v.getLocationOnScreen(local)
        return e.rawX >= local[0] && e.rawX < local[0] + v.width && e.rawY >= local[1] && e.rawY < local[1] + v.height
    }

    private fun itemNaGrade(grade: GridView, e: MotionEvent): Boolean {
        if (!dentro(grade, e)) return false
        val local = IntArray(2)
        grade.getLocationOnScreen(local)
        return grade.pointToPosition((e.rawX - local[0]).toInt(), (e.rawY - local[1]).toInt()) != AdapterView.INVALID_POSITION
    }

    /** true quando o toque não está num ícone, num recente, no relógio nem na barra de baixo. */
    private fun lugarVazio(e: MotionEvent): Boolean {
        if (dentro(barra, e) || dentro(hora, e)) return false
        for (i in 0 until listaRecentes.childCount) if (dentro(listaRecentes.getChildAt(i), e)) return false
        return !itemNaGrade(gradeFavoritos, e) && !itemNaGrade(gradeInicio, e)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (::gestos.isInitialized && gestos.onTouchEvent(ev)) {
            // Cancela o toque embaixo para o deslizar não abrir um app por engano.
            val cancelar = MotionEvent.obtain(ev).apply { action = MotionEvent.ACTION_CANCEL }
            super.dispatchTouchEvent(cancelar)
            cancelar.recycle()
            return true
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun margens(esquerda: Int, topo: Int, direita: Int, baixo: Int) {
        // A barra de baixo vai até a borda da tela, como a do Upaon; o que tem nela fica acima da navegação.
        raiz.setPadding(esquerda, topo, direita, 0)
        barra.setPadding(dp(16), dp(10), dp(16), dp(10) + baixo)
        busca.setPadding(0, 0, 0, baixo)
    }

    override fun margemDoAviso(): Int = (if (::barra.isInitialized) barra.height else 0) + dp(12)

    // ----- Tela inicial -----

    private fun montarInicio() {
        pagina = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val conteudo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(20), dp(16), dp(24))
        }
        hora = TextClock(this).apply {
            format24Hour = "HH:mm"
            format12Hour = "h:mm"
            typeface = Fontes.semi
            setTextColor(paleta.texto)
            includeFontPadding = false
            setPadding(dp(4), 0, 0, 0)
            setOnClickListener { abrirRelogio() }
            isFocusable = false // sem o destaque do sistema quando o foco anda pelo teclado
        }
        data = TextClock(this).apply {
            format24Hour = "EEEE, d 'de' MMMM"
            format12Hour = "EEEE, d 'de' MMMM"
            textSize = 14f
            typeface = Fontes.regular
            setTextColor(paleta.textoSuave)
            setPadding(dp(4), dp(6), 0, 0)
        }
        conteudo.addView(hora, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        conteudo.addView(data)

        rotuloRecentes = rotuloDeSecao("Recentes")
        listaRecentes = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        conteudo.addView(rotuloRecentes)
        conteudo.addView(listaRecentes)

        rotuloFavoritos = rotuloDeSecao("Favoritos")
        gradeFavoritos = gradeDeApps(adaptadorFavoritos, expandida = true).apply { prepararArraste(this) }
        conteudo.addView(rotuloFavoritos)
        conteudo.addView(gradeFavoritos)

        rotuloApps = rotuloDeSecao("Apps")
        gradeInicio = gradeDeApps(adaptadorInicio, expandida = true)
        conteudo.addView(rotuloApps)
        conteudo.addView(gradeInicio)

        rolagem = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            isFillViewport = true
            addView(conteudo)
        }
        pagina.addView(rolagem, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // A barra de baixo do Upaon: translúcida, com a busca, todos os apps e os ajustes.
        barra = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(paleta.barra)
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }
        val pilula = texto(15f, cor = paleta.textoSuave).apply {
            text = "Buscar apps"
            gravity = Gravity.CENTER_VERTICAL
            setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_buscar, 0, 0, 0)
            if (Build.VERSION.SDK_INT >= 23) compoundDrawableTintList = ColorStateList.valueOf(paleta.textoSuave)
            compoundDrawablePadding = dp(12)
            setPadding(dp(16), 0, dp(16), 0)
            background = StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_pressed), fundo(paleta.controleForte, dpf(12f), dp(1), paleta.borda))
                addState(intArrayOf(android.R.attr.state_focused), fundo(paleta.campo, dpf(12f), dp(2), paleta.destaque))
                addState(intArrayOf(), fundo(paleta.campo, dpf(12f), dp(1), paleta.borda))
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { abrirBusca(focarCampo = true) }
        }
        barra.addView(pilula, LinearLayout.LayoutParams(0, dp(44), 1f))
        barra.addView(botaoIcone(R.drawable.ic_apps, "Todos os apps") { abrirBusca(focarCampo = false) },
            LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginStart = dp(8) })
        barra.addView(botaoIcone(R.drawable.ic_ajustes, "Ajustes") { abrirAjustes() },
            LinearLayout.LayoutParams(dp(48), dp(48)))
        pagina.addView(barra)

        raiz.addView(pagina, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    /** Um app aberto por último, como os "Abertos" do Upaon: o ícone, o nome e um "×" que tira da lista. */
    private fun cartaoRecente(app: App): View {
        val cartao = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = fundoInterativo(paleta.elevada, dpf(10f), dp(2))
            setPadding(dp(12), 0, 0, 0)
            isClickable = true
            isFocusable = true
            contentDescription = app.nome
            setOnClickListener { abrirApp(app, it) }
            setOnLongClickListener { opcoesDoApp(app); true }
        }
        val icone = ImageView(this)
        cartao.addView(icone, LinearLayout.LayoutParams(dp(28), dp(28)))
        catalogo.icone(app, icone, dp(28), ajustes.aparencia.formato)
        cartao.addView(texto(15f).apply {
            text = app.nome
            setPadding(dp(12), 0, dp(8), 0)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        cartao.addView(texto(20f, cor = paleta.textoSuave).apply {
            text = "×"
            gravity = Gravity.CENTER
            contentDescription = "Tirar ${app.nome} dos recentes"
            background = fundoInterativo(Color.TRANSPARENT, dpf(10f), dp(2))
            isClickable = true
            isFocusable = true
            setOnClickListener { salvar(ajustes.tirarRecente(app.chave)) }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))
        return cartao
    }

    // ----- Arrastar favoritos -----

    private var origemArraste = -1

    /**
     * Nos favoritos, segurar e arrastar muda a ordem. Segurar e soltar no mesmo lugar abre as opções do app.
     */
    private fun prepararArraste(grade: GridView) {
        grade.setOnItemLongClickListener { _, view, posicao, _ ->
            val app = adaptadorFavoritos.getItem(posicao)
            origemArraste = posicao
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            val dados = ClipData.newPlainText("app", app.chave)
            val sombra = View.DragShadowBuilder(view)
            val comecou = if (Build.VERSION.SDK_INT >= 24) {
                view.startDragAndDrop(dados, sombra, app.chave, 0)
            } else {
                @Suppress("DEPRECATION")
                view.startDrag(dados, sombra, app.chave, 0)
            }
            if (comecou) view.alpha = 0.3f else opcoesDoApp(app)
            true
        }
        grade.setOnDragListener { _, e ->
            when (e.action) {
                DragEvent.ACTION_DRAG_STARTED -> e.localState is String
                DragEvent.ACTION_DROP -> {
                    val chave = e.localState as? String ?: return@setOnDragListener false
                    var destino = grade.pointToPosition(e.x.toInt(), e.y.toInt())
                    // Soltar depois do último ícone leva o app para o fim.
                    if (destino == AdapterView.INVALID_POSITION) destino = adaptadorFavoritos.count - 1
                    val origem = origemArraste
                    grade.post {
                        if (destino == origem) {
                            adaptadorFavoritos.itemOuNulo(origem)?.let { opcoesDoApp(it) }
                        } else {
                            salvar(ajustes.moverFavoritoPara(chave, destino))
                        }
                    }
                    true
                }
                DragEvent.ACTION_DRAG_ENDED -> {
                    for (i in 0 until grade.childCount) grade.getChildAt(i).alpha = 1f
                    origemArraste = -1
                    true
                }
                else -> true
            }
        }
    }

    private fun abrirRelogio() {
        val intent = Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(intent)
        } catch (e: Exception) {
            // Sem app de relógio: não faz nada.
        }
    }

    // ----- Busca (todos os apps, categorias e pastas) -----

    private fun montarBusca() {
        busca = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            // Quase opaca: com a grade de ícones atrás, mais transparência deixaria os nomes confusos.
            setBackgroundColor((0xFA shl 24) or (paleta.superficie and 0xFFFFFF))
            visibility = View.GONE
            isClickable = true // não deixa o toque passar para a tela de trás
        }
        val topo = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(16), dp(8), dp(12))
        }
        campo = EditText(this).apply {
            hint = "Buscar apps"
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_GO
            textSize = 16f
            typeface = Fontes.regular
            setTextColor(paleta.texto)
            setHintTextColor(paleta.textoApagado)
            setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_buscar, 0, 0, 0)
            if (Build.VERSION.SDK_INT >= 23) compoundDrawableTintList = ColorStateList.valueOf(paleta.textoSuave)
            compoundDrawablePadding = dp(12)
            setPadding(dp(16), 0, dp(16), 0)
            // O campo em uso ganha a borda azul-maré, como no Upaon.
            background = StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), fundo(paleta.campo, dpf(12f), dp(2), paleta.destaque))
                addState(intArrayOf(), fundo(paleta.campo, dpf(12f), dp(1), paleta.borda))
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) = mostrarBusca()
            })
            setOnEditorActionListener { _, acao, evento ->
                val enter = evento?.keyCode == KeyEvent.KEYCODE_ENTER && evento.action == KeyEvent.ACTION_DOWN
                if (acao == EditorInfo.IME_ACTION_GO || enter) {
                    // Enter abre o primeiro resultado.
                    adaptadorBusca.itemOuNulo(0)?.let { abrirApp(it, null) }
                    true
                } else {
                    false
                }
            }
        }
        topo.addView(campo, LinearLayout.LayoutParams(0, dp(48), 1f))
        topo.addView(botaoIcone(R.drawable.ic_ajustes, "Ajustes") { abrirAjustes() },
            LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginStart = dp(4) })
        busca.addView(topo)

        chips = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(16), 0, dp(16), 0)
        }
        busca.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(chips)
        })

        val area = FrameLayout(this)
        gradeBusca = gradeDeApps(adaptadorBusca, expandida = false).apply {
            setPadding(dp(8), dp(12), dp(8), dp(16))
            clipToPadding = false
            setOnScrollListener(object : AbsListView.OnScrollListener {
                override fun onScrollStateChanged(v: AbsListView, estado: Int) {
                    if (estado == AbsListView.OnScrollListener.SCROLL_STATE_TOUCH_SCROLL) esconderTeclado()
                }
                override fun onScroll(v: AbsListView, primeiro: Int, visiveis: Int, total: Int) {}
            })
        }
        vazioBusca = textoVazio("")
        area.addView(gradeBusca, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        area.addView(vazioBusca, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        busca.addView(area, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        raiz.addView(busca, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun gradeDeApps(adaptador: Adaptador, expandida: Boolean): GridView =
        (if (expandida) GradeExpandida(this) else GridView(this)).apply {
            adapter = adaptador
            numColumns = colunas()
            stretchMode = GridView.STRETCH_COLUMN_WIDTH
            verticalSpacing = dp(4)
            selector = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            setOnItemClickListener { _, view, posicao, _ -> abrirApp(adaptador.getItem(posicao), view) }
            setOnItemLongClickListener { _, _, posicao, _ ->
                opcoesDoApp(adaptador.getItem(posicao))
                true
            }
        }

    /** 4 colunas no celular, como a grade do Upaon; mais numa tela larga. */
    private fun colunas(): Int {
        val escolhidas = ajustes.aparencia.colunas
        return if (escolhidas > 0) escolhidas else (resources.configuration.screenWidthDp / 90).coerceIn(4, 8)
    }

    private fun tamanhoDoIcone(): Int = when (ajustes.aparencia.icone) {
        "pequeno" -> dp(48)
        "grande" -> dp(64)
        else -> dp(56)
    }

    /** Relógio, data, colunas, ícones e sombra dos textos conforme a aparência escolhida. */
    private fun aplicarAparencia() {
        val ap = ajustes.aparencia
        hora.visibility = if (ap.relogio == "escondido") View.GONE else View.VISIBLE
        hora.textSize = if (ap.relogio == "grande") 64f else 36f
        data.visibility = if (ap.data) View.VISIBLE else View.GONE
        val colunas = colunas()
        for (g in listOf(gradeFavoritos, gradeInicio, gradeBusca)) if (g.numColumns != colunas) g.numColumns = colunas
        // Com o papel de parede do aparelho, uma sombra leve deixa os textos legíveis em fotos.
        val sombra = comPapelDeParede
        val corSombra = if (paleta.escuro) 0xB3000000.toInt() else 0xCCFFFFFF.toInt()
        for (t in listOf<TextView>(hora, data, rotuloRecentes, rotuloFavoritos, rotuloApps)) {
            if (sombra) t.setShadowLayer(dpf(4f), 0f, dpf(1f), corSombra) else t.setShadowLayer(0f, 0f, 0f, 0)
        }
        for (a in listOf(adaptadorFavoritos, adaptadorInicio)) a.sombra = if (sombra) corSombra else 0
        for (a in listOf(adaptadorFavoritos, adaptadorInicio, adaptadorBusca)) {
            a.tamanho = tamanhoDoIcone()
            a.formato = ap.formato
        }
    }

    private fun abrirBusca(focarCampo: Boolean) {
        if (busca.visibility != View.VISIBLE) {
            busca.visibility = View.VISIBLE
            busca.alpha = 0f
            busca.translationY = dpf(32f)
            // Rápido e sem quicar, como as animações do Upaon (nenhuma passa de 350 ms).
            busca.animate().alpha(1f).translationY(0f).setDuration(180).start()
        }
        if (focarCampo) {
            campo.requestFocus()
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(campo, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    private fun fecharBusca(animar: Boolean = true) {
        esconderTeclado()
        if (busca.visibility != View.VISIBLE) return
        if (campo.text.isNotEmpty()) campo.setText("")
        if (animar) {
            busca.animate().alpha(0f).translationY(dpf(32f)).setDuration(150).withEndAction {
                busca.visibility = View.GONE
            }.start()
        } else {
            busca.visibility = View.GONE
        }
        gradeBusca.setSelection(0)
    }

    private fun esconderTeclado() {
        campo.clearFocus()
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(campo.windowToken, 0)
    }

    // O botão de início do sistema volta para a tela inicial (e, se ela já está na frente, para o topo).
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (busca.visibility == View.VISIBLE) {
            fecharBusca(animar = hasWindowFocus())
        } else if (hasWindowFocus()) {
            rolagem.smoothScrollTo(0, 0)
        }
    }

    @Deprecated("Voltar no Android 5 a 12; nas versões novas o sistema chama o mesmo método.")
    override fun onBackPressed() {
        // Tela inicial não fecha com Voltar; só fecha a busca.
        if (busca.visibility == View.VISIBLE) fecharBusca()
    }

    override fun onStop() {
        super.onStop()
        // Depois de abrir um app, volta para a tela inicial limpa.
        if (::busca.isInitialized) fecharBusca(animar = false)
    }

    // ----- Atualização -----

    override fun atualizar() {
        aplicarAparencia()
        val visiveis = visiveis()
        val porChave = visiveis.associateBy { it.chave }

        val recentes = if (ajustes.aparencia.recentes) ajustes.recentes.mapNotNull { porChave[it] } else emptyList()
        listaRecentes.removeAllViews()
        for (app in recentes) {
            listaRecentes.addView(cartaoRecente(app), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply {
                bottomMargin = dp(8)
            })
        }

        val favs = favoritos()
        adaptadorFavoritos.trocar(favs)
        val chavesFav = favs.map { it.chave }.toSet()
        val resto = visiveis.filter { it.chave !in chavesFav }
        adaptadorInicio.trocar(resto)

        // Como no Upaon, os nomes das seções só aparecem quando há mais de uma.
        val secoes = listOf(recentes.isNotEmpty(), favs.isNotEmpty(), resto.isNotEmpty()).count { it }
        rotuloRecentes.visibility = if (recentes.isNotEmpty()) View.VISIBLE else View.GONE
        listaRecentes.visibility = rotuloRecentes.visibility
        rotuloFavoritos.visibility = if (favs.isNotEmpty()) View.VISIBLE else View.GONE
        gradeFavoritos.visibility = rotuloFavoritos.visibility
        rotuloApps.visibility = if (resto.isNotEmpty() && secoes > 1) View.VISIBLE else View.GONE
        gradeInicio.visibility = if (resto.isNotEmpty()) View.VISIBLE else View.GONE
        gradeInicio.setPadding(0, if (rotuloApps.visibility == View.GONE) dp(20) else 0, 0, 0)

        montarChips()
        mostrarBusca()
    }

    override fun aoApagarPasta(nome: String) {
        if (filtro == Filtro.DaPasta(nome)) filtro = Filtro.Todos
    }

    private fun montarChips() {
        chips.removeAllViews()
        val apps = visiveis()
        val grupos = Organizacao.agrupar(apps)
        // Se o filtro escolhido não existe mais (categoria vazia, pasta apagada), volta para Todos.
        filtro = when (val f = filtro) {
            is Filtro.DaCategoria -> if (grupos.containsKey(f.categoria)) f else Filtro.Todos
            is Filtro.DaPasta -> if (f.nome in ajustes.pastas) f else Filtro.Todos
            Filtro.Todos -> f
        }
        fun adicionar(texto: String, f: Filtro?, aoSegurar: (() -> Unit)? = null, aoTocar: (() -> Unit)? = null) {
            val c = chip(texto, f != null && f == filtro)
            c.setOnClickListener {
                if (aoTocar != null) aoTocar() else {
                    filtro = f ?: Filtro.Todos
                    if (campo.text.isNotEmpty()) campo.setText("")
                    montarChips()
                    mostrarBusca()
                    gradeBusca.setSelection(0)
                }
            }
            if (aoSegurar != null) c.setOnLongClickListener { aoSegurar(); true }
            chips.addView(c, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40)).apply { marginEnd = dp(8) })
        }
        adicionar("Todos", Filtro.Todos)
        for (nome in ajustes.pastas.keys) adicionar("▸ $nome", Filtro.DaPasta(nome), aoSegurar = { opcoesDaPasta(nome) })
        for (categoria in grupos.keys) adicionar(categoria.titulo, Filtro.DaCategoria(categoria))
        adicionar("+ Pasta", null, aoTocar = {
            pedirNome("Nova pasta", "") { nome ->
                filtro = Filtro.DaPasta(nome)
                salvar(ajustes.criarPasta(nome))
            }
        })
    }

    private fun mostrarBusca() {
        val todos = visiveis()
        val termo = campo.text.toString()
        val lista = if (termo.isNotBlank()) {
            Organizacao.buscar(todos, termo)
        } else {
            when (val f = filtro) {
                Filtro.Todos -> todos
                is Filtro.DaCategoria -> todos.filter { Organizacao.categoriaDe(it) == f.categoria }
                is Filtro.DaPasta -> {
                    val chaves = ajustes.pastas[f.nome].orEmpty().toSet()
                    todos.filter { it.chave in chaves }
                }
            }
        }
        adaptadorBusca.trocar(lista)
        val mensagem = when {
            !catalogo.carregado -> ""
            lista.isNotEmpty() -> ""
            termo.isNotBlank() -> "Nenhum app com \"${termo.trim()}\"."
            filtro is Filtro.DaPasta -> "Pasta vazia. Segure um app e toque em Mover para pasta."
            else -> "Nenhum app aqui."
        }
        vazioBusca.text = mensagem
        vazioBusca.visibility = if (mensagem.isEmpty()) View.GONE else View.VISIBLE
    }

    // ----- Adaptador da grade: ícone em cima, nome embaixo, como na tela inicial do Upaon -----

    private inner class Adaptador : BaseAdapter() {
        private var itens: List<App> = emptyList()

        /** Tamanho do ícone em pixels (muda em Aparência). */
        var tamanho = 0
            set(valor) {
                if (field == valor) return
                field = valor
                notifyDataSetChanged()
            }

        /** "upaon", "letras" ou "original" (muda em Aparência). */
        var formato = "upaon"
            set(valor) {
                if (field == valor) return
                field = valor
                notifyDataSetChanged()
            }

        /** Cor da sombra nos nomes (0 = sem sombra), para ler sobre o papel de parede do aparelho. */
        var sombra = 0
            set(valor) {
                if (field == valor) return
                field = valor
                notifyDataSetChanged()
            }

        fun trocar(novos: List<App>) {
            if (novos == itens) return
            itens = novos
            notifyDataSetChanged()
        }

        fun itemOuNulo(posicao: Int): App? = itens.getOrNull(posicao)

        override fun getCount() = itens.size
        override fun getItem(posicao: Int) = itens[posicao]
        override fun getItemId(posicao: Int) = itens[posicao].chave.hashCode().toLong()
        override fun hasStableIds() = true

        override fun getView(posicao: Int, reaproveitar: View?, pai: ViewGroup): View {
            val celula = (reaproveitar as? LinearLayout) ?: criarCelula()
            val icone = celula.getChildAt(0) as ImageView
            val nome = celula.getChildAt(1) as TextView
            val app = itens[posicao]
            nome.text = app.nome
            celula.contentDescription = app.nome
            celula.alpha = 1f
            val lado = if (tamanho > 0) tamanho else dp(56)
            val lp = icone.layoutParams
            if (lp.width != lado) {
                lp.width = lado
                lp.height = lado
                icone.layoutParams = lp
            }
            if (sombra != 0) nome.setShadowLayer(dpf(3f), 0f, dpf(1f), sombra) else nome.setShadowLayer(0f, 0f, 0f, 0)
            catalogo.icone(app, icone, lado, formato)
            return celula
        }

        private fun criarCelula() = LinearLayout(this@InicioActivity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(2), dp(6), dp(2), dp(8))
            background = fundoInterativo(Color.TRANSPARENT, dpf(14f), dp(2))
            addView(ImageView(context), LinearLayout.LayoutParams(dp(56), dp(56)))
            addView(texto(12f, linhas = 2).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(0, dp(6), 0, 0)
                setLineSpacing(0f, 1.1f)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
    }
}

/** Grade que mostra todos os itens de uma vez, para rolar junto com a tela inicial. */
class GradeExpandida(contexto: Context) : GridView(contexto) {
    override fun onMeasure(larguraSpec: Int, alturaSpec: Int) {
        super.onMeasure(larguraSpec, MeasureSpec.makeMeasureSpec(Int.MAX_VALUE shr 2, MeasureSpec.AT_MOST))
    }
}
