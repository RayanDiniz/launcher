package com.rayandiniz.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.WindowManager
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
import android.view.WindowInsetsController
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
    /** A paleta com que esta tela foi montada. Se o tema mudar, a tela é montada de novo. */
    protected lateinit var paleta: Paleta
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
        Tema.atual = Tema.escolher(this, ajustes.aparencia.tema)
        paleta = Tema.atual
        catalogo = Catalogo.de(this, ehTv)
        raiz = FrameLayout(this).apply { setBackgroundColor(paleta.fundoTopo) }
        setContentView(raiz)
        telaInteira()
    }

    override fun onStart() {
        super.onStart()
        // O tema "sistema" segue o modo escuro do Android, que pode ter mudado com a tela fechada.
        if (Tema.escolher(this, ajustes.aparencia.tema) !== paleta) {
            recreate()
            return
        }
        Tema.atual = paleta
        aplicarFundo()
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
        iconesDasBarras()
        raiz.setOnApplyWindowInsetsListener { _, insets: WindowInsets ->
            margens(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            insets
        }
    }

    /** Afasta a tela das barras do sistema. O celular deixa a barra de baixo ir até a borda. */
    protected open fun margens(esquerda: Int, topo: Int, direita: Int, baixo: Int) {
        raiz.setPadding(esquerda, topo, direita, baixo)
    }

    /**
     * No tema claro, os ícones da barra de status e da barra de navegação do Android ficam escuros,
     * como a barra de status do Upaon.
     */
    @Suppress("DEPRECATION")
    private fun iconesDasBarras() {
        val claro = !paleta.escuro
        if (Build.VERSION.SDK_INT >= 30) {
            val mascara = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            window.insetsController?.setSystemBarsAppearance(if (claro) mascara else 0, mascara)
        } else if (Build.VERSION.SDK_INT >= 23) {
            var flags = window.decorView.systemUiVisibility
            flags = if (claro) flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR else flags and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
            if (Build.VERSION.SDK_INT >= 26) {
                flags = if (claro) flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else flags and View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR.inv()
            }
            window.decorView.systemUiVisibility = flags
        }
    }

    protected fun salvar(novo: Ajustes) {
        val temaAntes = ajustes.aparencia.tema
        armazem.salvar(novo)
        if (novo.aparencia.tema != temaAntes && Tema.escolher(this, novo.aparencia.tema) !== paleta) {
            recreate()
            return
        }
        aplicarFundo()
        atualizar()
    }

    /** Abre o app e guarda ele nos recentes (a tela mostra quando você voltar). */
    protected fun abrirApp(app: App, origem: View?) {
        catalogo.abrir(this, app, origem)
        armazem.salvar(ajustes.registrarRecente(app.chave))
    }

    // ----- Papel de parede -----

    private var fundoAplicado: String? = null

    /** Fundo em uso. Na TV não há papel de parede do aparelho, então "sistema" vira o degradê do Upaon. */
    protected val fundoAtual: String
        get() = ajustes.aparencia.fundo.let { if (ehTv && it == "sistema") "upaon" else it }

    protected val comPapelDeParede: Boolean get() = fundoAtual == "sistema"

    private fun aplicarFundo() {
        val f = fundoAtual
        if (f == fundoAplicado) return
        fundoAplicado = f
        if (f == "sistema") {
            // Mostra o papel de parede do aparelho por trás, um pouco escurecido para os nomes continuarem legíveis.
            window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            // Um véu da cor do tema, para os nomes continuarem fáceis de ler.
            raiz.background = ColorDrawable(Tema.comOpacidade(paleta.fundoTopo, if (paleta.escuro) 0x73 else 0x80))
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            window.setBackgroundDrawable(ColorDrawable(paleta.fundoTopo))
            raiz.background = FundoZinid(f, dpf(1f), paleta)
        }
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
            background = fundo(paleta.elevada, dpf(12f), dp(1), paleta.borda)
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
                setTextColor(paleta.destaque)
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
            Gravity.BOTTOM).apply { setMargins(dp(16), 0, dp(16), margemDoAviso()) }
        raiz.addView(barra, lp)
        aviso = barra
        tempo.removeCallbacksAndMessages(null)
        tempo.postDelayed({ esconderAviso() }, 5000)
    }

    /** Quanto o aviso fica acima da borda de baixo. O celular põe acima da barra de busca. */
    protected open fun margemDoAviso(): Int = dp(16)

    private fun esconderAviso() {
        aviso?.let { raiz.removeView(it) }
        aviso = null
    }

    // ----- Caixas de diálogo no tema do Upaon (claro ou escuro) -----

    protected fun dialogo(): AlertDialog.Builder =
        AlertDialog.Builder(this,
            if (paleta.escuro) android.R.style.Theme_DeviceDefault_Dialog_Alert
            else android.R.style.Theme_DeviceDefault_Light_Dialog_Alert)

    protected fun mostrar(builder: AlertDialog.Builder): AlertDialog {
        val d = builder.create()
        d.setOnShowListener {
            d.window?.setBackgroundDrawable(fundo(paleta.elevada, dpf(16f)))
            for (qual in intArrayOf(AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL)) {
                d.getButton(qual)?.apply {
                    setTextColor(if (qual == AlertDialog.BUTTON_POSITIVE) paleta.destaque else paleta.textoSuave)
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
            setTextColor(paleta.texto)
            setHintTextColor(paleta.textoApagado)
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
        itens += "Aparência" to { abrirAparencia() }
        itens += "Apps escondidos (${ajustes.ocultos.size})" to { appsEscondidos() }
        if (!ehTv) itens += "Pastas (${ajustes.pastas.size})" to { gerenciarPastas() }
        itens += "Escolher a tela inicial" to { catalogo.escolherTelaInicial(this) }
        itens += "Exportar ajustes" to { exportar() }
        itens += "Importar ajustes" to { importar() }
        itens += "Sobre" to { sobre() }
        mostrar(dialogo().setTitle("Ajustes").setItems(itens.map { it.first }.toTypedArray()) { _, i -> itens[i].second() })
    }

    /** Tema, papel de parede, ícones, colunas, relógio, data e recentes. Na TV, tema, papel de parede e ícones. */
    protected fun abrirAparencia() {
        val ap = ajustes.aparencia
        val itens = mutableListOf<Pair<String, () -> Unit>>()
        itens += "Tema: ${nomeDoTema(ap.tema)}" to {
            escolher("Tema", Aparencia.TEMAS, ap.tema, ::nomeDoTema) {
                salvar(ajustes.comAparencia(ajustes.aparencia.copy(tema = it)))
            }
        }
        itens += "Papel de parede: ${nomeDoFundo(fundoAtual)}" to { escolherFundo() }
        itens += "Ícones: ${nomeDoFormato(ap.formato)}" to {
            escolher("Ícones", Aparencia.FORMATOS, ap.formato, ::nomeDoFormato) {
                salvar(ajustes.comAparencia(ajustes.aparencia.copy(formato = it)))
            }
        }
        if (comPapelDeParede) itens += "Trocar o papel de parede do aparelho" to { trocarPapelDoAparelho() }
        if (!ehTv) {
            itens += "Tamanho dos ícones: ${nomeDoIcone(ap.icone)}" to {
                escolher("Tamanho dos ícones", Aparencia.ICONES, ap.icone, ::nomeDoIcone) {
                    salvar(ajustes.comAparencia(ajustes.aparencia.copy(icone = it)))
                }
            }
            itens += "Colunas: ${nomeDasColunas(ap.colunas)}" to {
                escolher("Colunas", Aparencia.COLUNAS, ap.colunas, ::nomeDasColunas) {
                    salvar(ajustes.comAparencia(ajustes.aparencia.copy(colunas = it)))
                }
            }
            itens += "Relógio: ${nomeDoRelogio(ap.relogio)}" to {
                escolher("Relógio", Aparencia.RELOGIOS, ap.relogio, ::nomeDoRelogio) {
                    salvar(ajustes.comAparencia(ajustes.aparencia.copy(relogio = it)))
                }
            }
            itens += (if (ap.data) "Esconder a data" else "Mostrar a data") to {
                salvar(ajustes.comAparencia(ajustes.aparencia.copy(data = !ap.data)))
            }
            itens += (if (ap.recentes) "Esconder os recentes" else "Mostrar os recentes") to {
                salvar(ajustes.comAparencia(ajustes.aparencia.copy(recentes = !ap.recentes)))
            }
        }
        mostrar(dialogo().setTitle("Aparência").setItems(itens.map { it.first }.toTypedArray()) { _, i -> itens[i].second() })
    }

    private fun escolherFundo() {
        val opcoes = Aparencia.FUNDOS.filter { !(ehTv && it == "sistema") }
        escolher("Papel de parede", opcoes, fundoAtual, ::nomeDoFundo) {
            salvar(ajustes.comAparencia(ajustes.aparencia.copy(fundo = it)))
        }
    }

    /** Abre a tela do Android para escolher o papel de parede do aparelho. */
    private fun trocarPapelDoAparelho() {
        try {
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Papel de parede"))
        } catch (e: Exception) {
            Toast.makeText(this, "Este aparelho não tem um app para trocar o papel de parede.", Toast.LENGTH_LONG).show()
        }
    }

    private fun <T> escolher(titulo: String, opcoes: List<T>, atual: T, nome: (T) -> String, aoEscolher: (T) -> Unit) {
        mostrar(dialogo().setTitle(titulo)
            .setSingleChoiceItems(opcoes.map(nome).toTypedArray(), opcoes.indexOf(atual)) { d, i ->
                d.dismiss()
                if (opcoes[i] != atual) aoEscolher(opcoes[i])
            })
    }

    private fun nomeDoTema(v: String) = when (v) { "escuro" -> "Escuro"; "sistema" -> "Igual ao do aparelho"; else -> "Claro (padrão do Upaon)" }
    private fun nomeDoFormato(v: String) = when (v) {
        "letras" -> "Letras coloridas do Upaon"
        "original" -> "Originais dos apps"
        else -> "Formato do Upaon"
    }
    private fun nomeDoIcone(v: String) = when (v) { "pequeno" -> "Pequeno"; "grande" -> "Grande"; else -> "Médio" }
    private fun nomeDasColunas(v: Int) = if (v == 0) "Automático" else "$v colunas"
    private fun nomeDoRelogio(v: String) = when (v) { "pequeno" -> "Pequeno"; "escondido" -> "Escondido"; else -> "Grande" }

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
            .setMessage("Tela inicial da ZinidTech${if (ehTv) " para TV" else ""}, versão $versao, com a cara do Upaon.\n\n" +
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

    protected fun textoVazio(mensagem: String): TextView = texto(14f, cor = paleta.textoSuave, linhas = 0).apply {
        text = mensagem
        gravity = Gravity.CENTER
        setPadding(dp(24), dp(24), dp(24), dp(24))
    }
}
