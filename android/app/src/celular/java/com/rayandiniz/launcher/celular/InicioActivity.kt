package com.rayandiniz.launcher.celular

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.GestureDetector
import android.view.DragEvent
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
import android.widget.TextClock
import android.widget.TextView
import com.rayandiniz.launcher.App
import com.rayandiniz.launcher.BaseActivity
import com.rayandiniz.launcher.Categoria
import com.rayandiniz.launcher.Cores
import com.rayandiniz.launcher.Fontes
import com.rayandiniz.launcher.Organizacao
import com.rayandiniz.launcher.R
import com.rayandiniz.launcher.botaoIcone
import com.rayandiniz.launcher.chip
import com.rayandiniz.launcher.dp
import com.rayandiniz.launcher.dpf
import com.rayandiniz.launcher.fundo
import com.rayandiniz.launcher.fundoInterativo
import com.rayandiniz.launcher.texto
import com.rayandiniz.launcher.tituloComPonto
import kotlin.math.abs

/**
 * Tela inicial do celular: relógio, favoritos e busca. Deslizar para cima (ou tocar em Apps)
 * abre a lista de todos os apps, com busca, categorias e pastas.
 */
class InicioActivity : BaseActivity() {

    override val ehTv = false

    /** Filtro escolhido na lista de apps: Todos, uma categoria ou uma pasta. */
    private sealed class Filtro {
        object Todos : Filtro()
        data class DaCategoria(val categoria: Categoria) : Filtro()
        data class DaPasta(val nome: String) : Filtro()
    }

    private var filtro: Filtro = Filtro.Todos

    private lateinit var inicio: LinearLayout
    private lateinit var hora: TextClock
    private lateinit var data: TextClock
    private lateinit var tituloFavoritos: TextView
    private lateinit var barra: LinearLayout
    private lateinit var gradeFavoritos: GridView
    private lateinit var vazioFavoritos: TextView

    private lateinit var gaveta: LinearLayout
    private lateinit var busca: EditText
    private lateinit var chips: LinearLayout
    private lateinit var gradeApps: GridView
    private lateinit var vazioApps: TextView

    private val adaptadorFavoritos = Adaptador()
    private val adaptadorApps = Adaptador()
    private lateinit var gestos: GestureDetector

    override fun onCreate(estado: Bundle?) {
        super.onCreate(estado)
        montarInicio()
        montarGaveta()
        gestos = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            // Segurar num lugar vazio da tela inicial abre a aparência (papel de parede, ícones, relógio).
            override fun onLongPress(e: MotionEvent) {
                if (gaveta.visibility == View.VISIBLE || !lugarVazio(e)) return
                inicio.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                abrirAparencia()
            }

            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (abs(vy) < abs(vx) || abs(vy) < dpf(600f)) return false
                if (vy < 0 && gaveta.visibility != View.VISIBLE) {
                    abrirGaveta(focarBusca = false)
                    return true
                }
                if (vy > 0 && gaveta.visibility == View.VISIBLE && !gradeApps.canScrollVertically(-1)) {
                    fecharGaveta()
                    return true
                }
                return false
            }
        })
    }

    /** true quando o toque não está num ícone, no relógio nem na barra de baixo. */
    private fun lugarVazio(e: MotionEvent): Boolean {
        val local = IntArray(2)
        barra.getLocationOnScreen(local)
        if (e.rawY >= local[1]) return false
        if (hora.visibility == View.VISIBLE) {
            hora.getLocationOnScreen(local)
            if (e.rawY >= local[1] && e.rawY <= local[1] + hora.height && e.rawX <= local[0] + hora.width) return false
        }
        gradeFavoritos.getLocationOnScreen(local)
        val x = (e.rawX - local[0]).toInt()
        val y = (e.rawY - local[1]).toInt()
        val dentro = x >= 0 && y >= 0 && x < gradeFavoritos.width && y < gradeFavoritos.height
        return !dentro || gradeFavoritos.pointToPosition(x, y) == AdapterView.INVALID_POSITION
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (::gestos.isInitialized && gestos.onTouchEvent(ev)) {
            // Cancela o toque na lista para o deslizar não abrir um app por engano.
            val cancelar = MotionEvent.obtain(ev).apply { action = MotionEvent.ACTION_CANCEL }
            super.dispatchTouchEvent(cancelar)
            cancelar.recycle()
            return true
        }
        return super.dispatchTouchEvent(ev)
    }

    // ----- Tela inicial -----

    private fun montarInicio() {
        inicio = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(16))
        }
        hora = TextClock(this).apply {
            format24Hour = "HH:mm"
            format12Hour = "h:mm"
            textSize = 64f
            typeface = Fontes.negrito
            setTextColor(Cores.BRANCO)
            includeFontPadding = false
            setOnClickListener { abrirRelogio() }
            isFocusable = false // sem o destaque cinza do sistema quando o foco anda pelo teclado
        }
        data = TextClock(this).apply {
            format24Hour = "EEEE, d 'de' MMMM"
            format12Hour = "EEEE, d 'de' MMMM"
            textSize = 16f
            typeface = Fontes.regular
            setTextColor(Cores.CINZA)
            setPadding(0, dp(8), 0, 0)
        }
        inicio.addView(hora)
        inicio.addView(data)

        tituloFavoritos = texto(20f, Fontes.negrito).apply {
            text = tituloComPonto("Favoritos")
            setPadding(0, dp(32), 0, dp(12))
        }
        inicio.addView(tituloFavoritos)

        val area = FrameLayout(this)
        gradeFavoritos = gradeDeApps(adaptadorFavoritos).apply { prepararArraste(this) }
        vazioFavoritos = textoVazio("Abra a lista de apps, segure um app e toque em Favoritar para ele aparecer aqui.").apply {
            gravity = Gravity.CENTER_HORIZONTAL or Gravity.TOP
        }
        area.addView(gradeFavoritos, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        area.addView(vazioFavoritos, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        inicio.addView(area, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // Barra de baixo: busca e botão de todos os apps
        barra = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, 0)
        }
        val pilula = texto(16f, cor = Cores.CINZA_FRACO).apply {
            text = "Buscar apps"
            gravity = Gravity.CENTER_VERTICAL
            setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_buscar, 0, 0, 0)
            compoundDrawablePadding = dp(12)
            setPadding(dp(16), 0, dp(16), 0)
            background = fundoInterativo(Cores.PAINEL, dpf(28f), dp(2))
            isClickable = true
            isFocusable = true
            setOnClickListener { abrirGaveta(focarBusca = true) }
        }
        barra.addView(pilula, LinearLayout.LayoutParams(0, dp(56), 1f))
        barra.addView(botaoIcone(R.drawable.ic_apps, "Todos os apps") { abrirGaveta(focarBusca = false) }.apply {
            background = fundoInterativo(Cores.PAINEL, dpf(28f), dp(2))
        }, LinearLayout.LayoutParams(dp(56), dp(56)).apply { marginStart = dp(12) })
        inicio.addView(barra)

        raiz.addView(inicio, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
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

    // ----- Lista de todos os apps (gaveta) -----

    private fun montarGaveta() {
        gaveta = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xF2101114.toInt())
            visibility = View.GONE
            isClickable = true // não deixa o toque passar para a tela de trás
        }
        val topo = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(16), dp(8), dp(8))
        }
        topo.addView(texto(28f, Fontes.negrito).apply { text = tituloComPonto("Apps") },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        topo.addView(botaoIcone(R.drawable.ic_ajustes, "Ajustes") { abrirAjustes() }, LinearLayout.LayoutParams(dp(48), dp(48)))
        gaveta.addView(topo)

        busca = EditText(this).apply {
            hint = "Buscar apps"
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_GO
            textSize = 16f
            typeface = Fontes.regular
            setTextColor(Cores.BRANCO)
            setHintTextColor(Cores.CINZA_FRACO)
            setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_buscar, 0, 0, 0)
            compoundDrawablePadding = dp(12)
            setPadding(dp(16), 0, dp(16), 0)
            background = fundo(Cores.PAINEL, dpf(24f), dp(1), Cores.BORDA)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) = mostrarApps()
            })
            setOnEditorActionListener { _, acao, evento ->
                val enter = evento?.keyCode == KeyEvent.KEYCODE_ENTER && evento.action == KeyEvent.ACTION_DOWN
                if (acao == EditorInfo.IME_ACTION_GO || enter) {
                    // Enter abre o primeiro resultado.
                    (0 until adaptadorApps.count).firstOrNull()?.let { catalogo.abrir(this@InicioActivity, adaptadorApps.getItem(it), null) }
                    true
                } else {
                    false
                }
            }
        }
        gaveta.addView(busca, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply {
            setMargins(dp(16), 0, dp(16), dp(12))
        })

        chips = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(16), 0, dp(16), 0)
        }
        gaveta.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(chips)
        })

        val area = FrameLayout(this)
        gradeApps = gradeDeApps(adaptadorApps).apply {
            setPadding(dp(8), dp(12), dp(8), dp(16))
            clipToPadding = false
            setOnScrollListener(object : AbsListView.OnScrollListener {
                override fun onScrollStateChanged(v: AbsListView, estado: Int) {
                    if (estado == AbsListView.OnScrollListener.SCROLL_STATE_TOUCH_SCROLL) esconderTeclado()
                }
                override fun onScroll(v: AbsListView, primeiro: Int, visiveis: Int, total: Int) {}
            })
        }
        vazioApps = textoVazio("")
        area.addView(gradeApps, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        area.addView(vazioApps, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        gaveta.addView(area, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        raiz.addView(gaveta, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun gradeDeApps(adaptador: Adaptador) = GridView(this).apply {
        adapter = adaptador
        numColumns = colunas()
        stretchMode = GridView.STRETCH_COLUMN_WIDTH
        verticalSpacing = dp(8)
        selector = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
        isVerticalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
        setOnItemClickListener { _, view, posicao, _ ->
            catalogo.abrir(this@InicioActivity, adaptador.getItem(posicao), view)
        }
        setOnItemLongClickListener { _, _, posicao, _ ->
            opcoesDoApp(adaptador.getItem(posicao))
            true
        }
    }

    private fun colunas(): Int {
        val escolhidas = ajustes.aparencia.colunas
        return if (escolhidas > 0) escolhidas else (resources.configuration.screenWidthDp / 88).coerceIn(4, 8)
    }

    private fun tamanhoDoIcone(): Int = when (ajustes.aparencia.icone) {
        "pequeno" -> dp(44)
        "grande" -> dp(60)
        else -> dp(52)
    }

    /** Relógio, data, colunas e sombra dos textos conforme a aparência escolhida. */
    private fun aplicarAparencia() {
        val ap = ajustes.aparencia
        hora.visibility = if (ap.relogio == "escondido") View.GONE else View.VISIBLE
        hora.textSize = if (ap.relogio == "pequeno") 40f else 64f
        data.visibility = if (ap.data) View.VISIBLE else View.GONE
        val colunas = colunas()
        if (gradeFavoritos.numColumns != colunas) gradeFavoritos.numColumns = colunas
        if (gradeApps.numColumns != colunas) gradeApps.numColumns = colunas
        // Com o papel de parede do aparelho, uma sombra leve deixa os textos legíveis em fotos claras.
        val sombra = comPapelDeParede
        for (t in listOf<TextView>(hora, data, tituloFavoritos, vazioFavoritos)) {
            if (sombra) t.setShadowLayer(dpf(4f), 0f, dpf(1f), 0xB3000000.toInt()) else t.setShadowLayer(0f, 0f, 0f, 0)
        }
        adaptadorFavoritos.sombra = sombra
        adaptadorFavoritos.tamanho = tamanhoDoIcone()
        adaptadorApps.tamanho = tamanhoDoIcone()
    }

    private fun abrirGaveta(focarBusca: Boolean) {
        if (gaveta.visibility != View.VISIBLE) {
            gaveta.visibility = View.VISIBLE
            gaveta.alpha = 0f
            gaveta.translationY = dpf(48f)
            gaveta.animate().alpha(1f).translationY(0f).setDuration(160).start()
        }
        if (focarBusca) {
            busca.requestFocus()
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(busca, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    private fun fecharGaveta(animar: Boolean = true) {
        esconderTeclado()
        if (gaveta.visibility != View.VISIBLE) return
        if (busca.text.isNotEmpty()) busca.setText("")
        if (animar) {
            gaveta.animate().alpha(0f).translationY(dpf(48f)).setDuration(140).withEndAction {
                gaveta.visibility = View.GONE
            }.start()
        } else {
            gaveta.visibility = View.GONE
        }
        gradeApps.setSelection(0)
    }

    private fun esconderTeclado() {
        busca.clearFocus()
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(busca.windowToken, 0)
    }

    // O botão de início do sistema volta para a tela inicial.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        fecharGaveta(animar = gaveta.visibility == View.VISIBLE && hasWindowFocus())
    }

    @Deprecated("Voltar no Android 5 a 12; nas versões novas o sistema chama o mesmo método.")
    override fun onBackPressed() {
        // Tela inicial não fecha com Voltar; só fecha a lista de apps.
        if (gaveta.visibility == View.VISIBLE) fecharGaveta()
    }

    override fun onStop() {
        super.onStop()
        // Depois de abrir um app, volta para a tela inicial limpa.
        if (::gaveta.isInitialized) fecharGaveta(animar = false)
    }

    // ----- Atualização -----

    override fun atualizar() {
        aplicarAparencia()
        val favs = favoritos()
        adaptadorFavoritos.trocar(favs)
        vazioFavoritos.visibility = if (favs.isEmpty() && catalogo.carregado) View.VISIBLE else View.GONE
        montarChips()
        mostrarApps()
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
                    if (busca.text.isNotEmpty()) busca.setText("")
                    montarChips()
                    mostrarApps()
                    gradeApps.setSelection(0)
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

    private fun mostrarApps() {
        val todos = visiveis()
        val termo = busca.text.toString()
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
        adaptadorApps.trocar(lista)
        val mensagem = when {
            !catalogo.carregado -> ""
            lista.isNotEmpty() -> ""
            termo.isNotBlank() -> "Nenhum app com \"${termo.trim()}\"."
            filtro is Filtro.DaPasta -> "Pasta vazia. Segure um app e toque em Mover para pasta."
            else -> "Nenhum app aqui."
        }
        vazioApps.text = mensagem
        vazioApps.visibility = if (mensagem.isEmpty()) View.GONE else View.VISIBLE
    }

    // ----- Adaptador da grade: ícone em cima, nome embaixo -----

    private inner class Adaptador : BaseAdapter() {
        private var itens: List<App> = emptyList()

        /** Tamanho do ícone em pixels (muda em Aparência). */
        var tamanho = 0
            set(valor) {
                if (field == valor) return
                field = valor
                notifyDataSetChanged()
            }

        /** Sombra nos nomes, para ler sobre o papel de parede do aparelho. */
        var sombra = false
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
            val lado = if (tamanho > 0) tamanho else dp(52)
            val lp = icone.layoutParams
            if (lp.width != lado) {
                lp.width = lado
                lp.height = lado
                icone.layoutParams = lp
            }
            if (sombra) nome.setShadowLayer(dpf(3f), 0f, dpf(1f), 0xCC000000.toInt()) else nome.setShadowLayer(0f, 0f, 0f, 0)
            catalogo.icone(app, icone, lado)
            return celula
        }

        private fun criarCelula() = LinearLayout(this@InicioActivity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), dp(8), dp(4), dp(8))
            background = fundoInterativo(Color.TRANSPARENT, dpf(12f), dp(2))
            addView(ImageView(context), LinearLayout.LayoutParams(dp(52), dp(52)))
            addView(texto(12f, linhas = 2).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(0, dp(6), 0, 0)
                setLineSpacing(0f, 1.1f)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
    }
}
