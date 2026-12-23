package com.rayandiniz.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/** Guarda os Ajustes no aparelho (SharedPreferences), com salvamento automático. */
class Armazem(contexto: Context) {
    private val prefs = contexto.applicationContext.getSharedPreferences("inicio", Context.MODE_PRIVATE)

    var ajustes: Ajustes = Ajustes.deJson(prefs.getString("ajustes", null))
        private set

    fun salvar(novo: Ajustes) {
        ajustes = novo
        prefs.edit().putString("ajustes", novo.paraJson()).apply()
    }
}

/**
 * O que a tela do celular e a da TV têm em comum: tema, catálogo, ajustes, aviso com Desfazer,
 * menus do app e de ajustes, exportar e importar.
 */
abstract class BaseActivity : Activity() {

    companion object {
        private const val PEDIDO_EXPORTAR = 41
        private const val PEDIDO_IMPORTAR = 42
    }

    protected abstract val ehTv: Boolean
    protected lateinit var catalogo: Catalogo
    protected lateinit var armazem: Armazem
    protected lateinit var raiz: FrameLayout

    private val ouvinte: () -> Unit = { atualizar() }
    private var aviso: View? = null
    private val tempo = Handler(Looper.getMainLooper())

    /** Monta a tela de novo com a lista de apps e os ajustes atuais. */
    protected abstract fun atualizar()

    protected val ajustes: Ajustes get() = armazem.ajustes

    /** Apps que aparecem: todos, menos os escondidos. */
    protected fun visiveis(): List<App> {
        val ocultos = ajustes.ocultos
        return catalogo.apps.filter { it.chave !in ocultos }
    }

    protected fun favoritos(): List<App> {
        val porChave = catalogo.apps.associateBy { it.chave }
        return ajustes.favoritos.mapNotNull { porChave[it] }.filter { it.chave !in ajustes.ocultos }
    }

    override fun onCreate(estado: Bundle?) {
        super.onCreate(estado)
        Fontes.iniciar(this)
        armazem = Armazem(this)
        catalogo = Catalogo.de(this, ehTv)
        raiz = FrameLayout(this).apply { setBackgroundColor(Cores.FUNDO) }
        setContentView(raiz)
        telaInteira()
    }

    override fun onStart() {
        super.onStart()
        catalogo.ouvir(ouvinte)
        if (catalogo.carregado) atualizar()
        catalogo.carregar()
    }

    override fun onStop() {
        catalogo.parar(ouvinte)
        super.onStop()
    }

    /** O app desenha por trás das barras do sistema e cuida das margens (igual em todas as versões do Android). */
    @Suppress("DEPRECATION")
    private fun telaInteira() {
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
        } else {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }
        raiz.setOnApplyWindowInsetsListener { v, insets: WindowInsets ->
            v.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            insets
        }
    }

    protected fun salvar(novo: Ajustes) {
        armazem.salvar(novo)
        atualizar()
    }

    /** Muda os ajustes e mostra o aviso com Desfazer, que volta ao que era antes. */
    protected fun salvarComDesfazer(novo: Ajustes, mensagem: String) {
        val antes = ajustes
        salvar(novo)
        mostrarAviso(mensagem) { salvar(antes) }
    }

    // ----- Aviso com Desfazer (barra escura embaixo, some sozinha) -----

    protected fun mostrarAviso(mensagem: String, desfazer: (() -> Unit)? = null) {
        aviso?.let { raiz.removeView(it) }
        val barra = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = fundo(Cores.SUPERFICIE_ALTA, dpf(12f))
            setPadding(dp(16), dp(4), dp(4), dp(4))
            elevation = dpf(6f)
        }
        barra.addView(texto(14f, linhas = 2).apply { text = mensagem },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (desfazer != null) {
            val botao = Button(this).apply {
                text = "Desfazer"
                isAllCaps = false
                typeface = Fontes.semi
                setTextColor(Cores.VERMELHO)
                background = fundoInterativo(Color.TRANSPARENT, dpf(18f), dp(2))
                minHeight = dp(48)
                setOnClickListener {
                    esconderAviso()
                    desfazer()
                }
            }
            barra.addView(botao)
        } else {
            barra.minimumHeight = dp(48)
        }
        val lp = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM).apply { setMargins(dp(16), 0, dp(16), dp(16)) }
        raiz.addView(barra, lp)
        aviso = barra
        tempo.removeCallbacksAndMessages(null)
        tempo.postDelayed({ esconderAviso() }, 5000)
    }

    private fun esconderAviso() {
        aviso?.let { raiz.removeView(it) }
        aviso = null
    }

    // ----- Caixas de diálogo no tema escuro -----

    protected fun dialogo(): AlertDialog.Builder =
        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)

    protected fun mostrar(builder: AlertDialog.Builder): AlertDialog {
        val d = builder.create()
        d.setOnShowListener {
            d.window?.setBackgroundDrawable(fundo(Cores.PAINEL, dpf(16f)))
            for (qual in intArrayOf(AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL)) {
                d.getButton(qual)?.apply {
                    setTextColor(if (qual == AlertDialog.BUTTON_POSITIVE) Cores.VERMELHO else Cores.CINZA)
                    isAllCaps = false
                    typeface = Fontes.semi
                }
            }
        }
        d.show()
        return d
    }

    /** Menu que abre ao segurar um app (no celular) ou segurar OK / apertar Menu (na TV). */
    protected fun opcoesDoApp(app: App) {
        val fav = ajustes.ehFavorito(app.chave)
        val itens = mutableListOf<Pair<String, () -> Unit>>()
        itens += (if (fav) "Tirar dos favoritos" else "Favoritar") to {
            salvar(ajustes.alternarFavorito(app.chave))
        }
        if (fav && ajustes.favoritos.size > 1) {
            itens += "Mover para a frente" to { salvar(ajustes.moverFavorito(app.chave, -1)) }
            itens += "Mover para trás" to { salvar(ajustes.moverFavorito(app.chave, 1)) }
        }
        if (!ehTv) itens += "Mover para pasta" to { escolherPasta(app) }
        itens += "Esconder" to {
            salvarComDesfazer(ajustes.esconder(app.chave), "${app.nome} foi escondido. Ele volta em Ajustes > Apps escondidos.")
        }
        itens += "Informações do app" to { catalogo.abrirInformacoes(this, app) }
        if (!app.fixo) itens += "Desinstalar" to { catalogo.desinstalar(this, app) }
        mostrar(dialogo().setTitle(app.nome).setItems(itens.map { it.first }.toTypedArray()) { _, i -> itens[i].second() })
    }

    protected fun escolherPasta(app: App) {
        val atual = ajustes.pastaDe(app.chave)
        val nomes = ajustes.pastas.keys.toList()
        val itens = mutableListOf<Pair<String, () -> Unit>>()
        for (nome in nomes) {
            itens += (if (nome == atual) "$nome (está aqui)" else nome) to {
                if (nome != atual) salvar(ajustes.moverParaPasta(app.chave, nome))
            }
        }
        itens += "Nova pasta" to {
            pedirNome("Nova pasta", "") { nome -> salvar(ajustes.moverParaPasta(app.chave, nome)) }
        }
        if (atual != null) itens += "Tirar da pasta" to { salvar(ajustes.moverParaPasta(app.chave, null)) }
        mostrar(dialogo().setTitle("Mover ${app.nome}").setItems(itens.map { it.first }.toTypedArray()) { _, i -> itens[i].second() })
    }

    /** Pede o nome de uma pasta. Confere se não está vazio nem repetido. */
    protected fun pedirNome(titulo: String, inicial: String, ignorar: String? = null, aoConfirmar: (String) -> Unit) {
        val campo = EditText(this).apply {
            setText(inicial)
            setSelection(text.length)
            hint = "Nome da pasta"
            setSingleLine(true)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            filters = arrayOf(InputFilter.LengthFilter(Ajustes.TAMANHO_MAXIMO_PASTA))
            setTextColor(Cores.BRANCO)
            setHintTextColor(Cores.CINZA_FRACO)
            typeface = Fontes.regular
        }
        val caixa = FrameLayout(this).apply {
            setPadding(dp(24), dp(8), dp(24), 0)
            addView(campo)
        }
        val d = mostrar(dialogo().setTitle(titulo).setView(caixa)
            .setPositiveButton("Salvar", null)
            .setNegativeButton("Cancelar", null))
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val nome = Ajustes.limparNome(campo.text.toString())
            val repetido = ajustes.existePasta(nome) &&
                (ignorar == null || Organizacao.normalizar(nome) != Organizacao.normalizar(ignorar))
            when {
                nome.isEmpty() -> campo.error = "Escreva um nome."
                repetido -> campo.error = "Já existe uma pasta com esse nome."
                else -> {
                    d.dismiss()
                    aoConfirmar(nome)
                }
            }
        }
        campo.requestFocus()
    }

    /** Menu de ajustes: apps escondidos, pastas, tela inicial, exportar, importar e sobre. */
    protected fun abrirAjustes() {
        val itens = mutableListOf<Pair<String, () -> Unit>>()
        itens += "Apps escondidos (${ajustes.ocultos.size})" to { appsEscondidos() }
        if (!ehTv) itens += "Pastas (${ajustes.pastas.size})" to { gerenciarPastas() }
        itens += "Escolher a tela inicial" to { catalogo.escolherTelaInicial(this) }
        itens += "Exportar ajustes" to { exportar() }
        itens += "Importar ajustes" to { importar() }
        itens += "Sobre" to { sobre() }
        mostrar(dialogo().setTitle("Ajustes").setItems(itens.map { it.first }.toTypedArray()) { _, i -> itens[i].second() })
    }

    private fun appsEscondidos() {
        val porChave = catalogo.apps.associateBy { it.chave }
        val escondidos = ajustes.ocultos.mapNotNull { porChave[it] }.sortedBy { Organizacao.normalizar(it.nome) }
        if (escondidos.isEmpty()) {
            mostrar(dialogo().setTitle("Apps escondidos")
                .setMessage("Nenhum app escondido. Para esconder, segure um app e escolha Esconder.")
                .setPositiveButton("Ok", null))
            return
        }
        val marcados = BooleanArray(escondidos.size)
        mostrar(dialogo().setTitle("Mostrar de novo")
            .setMultiChoiceItems(escondidos.map { it.nome }.toTypedArray(), marcados) { _, i, marcado -> marcados[i] = marcado }
            .setPositiveButton("Mostrar") { _, _ ->
                var novo = ajustes
                escondidos.forEachIndexed { i, app -> if (marcados[i]) novo = novo.mostrar(app.chave) }
                salvar(novo)
            }
            .setNegativeButton("Cancelar", null))
    }

    protected fun gerenciarPastas() {
        val nomes = ajustes.pastas.keys.toList()
        if (nomes.isEmpty()) {
            mostrar(dialogo().setTitle("Pastas")
                .setMessage("Você ainda não tem pastas. Toque em + Pasta na tela de apps, ou segure um app e escolha Mover para pasta.")
                .setPositiveButton("Ok", null))
            return
        }
        mostrar(dialogo().setTitle("Pastas")
            .setItems(nomes.map { "$it (${ajustes.pastas[it]?.size ?: 0})" }.toTypedArray()) { _, i -> opcoesDaPasta(nomes[i]) })
    }

    protected fun opcoesDaPasta(nome: String) {
        mostrar(dialogo().setTitle(nome).setItems(arrayOf("Renomear", "Apagar a pasta")) { _, i ->
            if (i == 0) {
                pedirNome("Renomear pasta", nome, ignorar = nome) { novo -> salvar(ajustes.renomearPasta(nome, novo)) }
            } else {
                aoApagarPasta(nome)
                salvarComDesfazer(ajustes.apagarPasta(nome), "Pasta $nome apagada. Os apps continuam na lista.")
            }
        })
    }

    /** A tela do celular usa para voltar ao filtro Todos quando a pasta aberta é apagada. */
    protected open fun aoApagarPasta(nome: String) {}

    private fun sobre() {
        val versao = try {
            packageManager.getPackageInfo(packageName, 0).versionName
        } catch (e: Exception) {
            ""
        }
        mostrar(dialogo().setTitle(getString(R.string.app_name))
            .setMessage("Tela inicial da ZinidTech${if (ehTv) " para TV" else ""}, versão $versao.\n\n" +
                "Organiza seus apps por categoria e em pastas, com favoritos e busca.\n\n" +
                "Sem anúncios, sem conta e sem internet. Seus ajustes ficam só neste aparelho.")
            .setPositiveButton("Ok", null))
    }

    // ----- Exportar e importar (arquivo .json) -----

    private fun exportar() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("application/json")
            .putExtra(Intent.EXTRA_TITLE, "inicio-ajustes.json")
        abrirSeletor(intent, PEDIDO_EXPORTAR)
    }

    private fun importar() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("*/*")
            .putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/json", "text/plain", "application/octet-stream"))
        abrirSeletor(intent, PEDIDO_IMPORTAR)
    }

    private fun abrirSeletor(intent: Intent, pedido: Int) {
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(intent, pedido)
        } catch (e: Exception) {
            Toast.makeText(this, "Este aparelho não tem um app para escolher arquivos.", Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("API antiga, mas funciona do Android 5 em diante sem biblioteca extra.")
    override fun onActivityResult(pedido: Int, resultado: Int, dados: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(pedido, resultado, dados)
        val uri = dados?.data
        if (resultado != RESULT_OK || uri == null) return
        when (pedido) {
            PEDIDO_EXPORTAR -> try {
                contentResolver.openOutputStream(uri, "wt")?.use { it.write(ajustes.paraJson().toByteArray()) }
                mostrarAviso("Ajustes exportados.")
            } catch (e: Exception) {
                mostrarAviso("Não deu para salvar o arquivo.")
            }
            PEDIDO_IMPORTAR -> {
                val texto = try {
                    contentResolver.openInputStream(uri)?.use { entrada ->
                        entrada.bufferedReader().readText().take(2_000_000)
                    }
                } catch (e: Exception) {
                    null
                }
                val lidos = Ajustes.deJsonOuNulo(texto)
                if (lidos == null) {
                    mostrarAviso("Esse arquivo não é de ajustes do Início.")
                } else {
                    salvarComDesfazer(lidos, "Ajustes importados.")
                }
            }
        }
    }

    protected fun textoVazio(mensagem: String): TextView = texto(14f, cor = Cores.CINZA, linhas = 0).apply {
        text = mensagem
        gravity = Gravity.CENTER
        setPadding(dp(24), dp(24), dp(24), dp(24))
    }
}
