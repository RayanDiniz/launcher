package com.rayandiniz.launcher

import android.app.Activity
import android.app.ActivityOptions
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.LruCache
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import java.util.concurrent.Executors

/**
 * Lista os apps instalados, guarda os ícones em memória e abre os apps.
 * Um só para o app todo: a lista fica pronta e a tela inicial volta na hora.
 */
class Catalogo private constructor(contexto: Context, private val tv: Boolean) {

    companion object {
        private const val LEANBACK = "android.intent.category.LEANBACK_LAUNCHER"

        @Volatile private var unico: Catalogo? = null

        fun de(contexto: Context, tv: Boolean): Catalogo =
            unico ?: synchronized(this) { unico ?: Catalogo(contexto.applicationContext, tv).also { unico = it } }
    }

    private val app = contexto
    private val pm: PackageManager = contexto.packageManager
    private val principal = Handler(Looper.getMainLooper())
    private val lista = Executors.newSingleThreadExecutor()
    private val desenhos = Executors.newFixedThreadPool(2)

    /** Ícones já desenhados no tamanho da tela, até 1/8 da memória do app. */
    private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
    private val semBanner = HashSet<String>()

    @Volatile var apps: List<App> = emptyList()
        private set
    @Volatile var carregado = false
        private set

    private val ouvintes = LinkedHashSet<() -> Unit>()

    fun ouvir(ouvinte: () -> Unit) { ouvintes += ouvinte }
    fun parar(ouvinte: () -> Unit) { ouvintes -= ouvinte }

    /** Avisa quando um app é instalado, atualizado ou removido. */
    private val receptor = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) {
            cache.evictAll()
            synchronized(semBanner) { semBanner.clear() }
            carregar()
        }
    }

    init {
        val filtro = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= 33) {
            app.registerReceiver(receptor, filtro, Context.RECEIVER_EXPORTED)
        } else {
            app.registerReceiver(receptor, filtro)
        }
    }

    fun carregar() {
        lista.execute {
            val novos = try { listar() } catch (e: Exception) { apps }
            principal.post {
                apps = novos
                carregado = true
                ouvintes.toList().forEach { it() }
            }
        }
    }

    private fun listar(): List<App> {
        val mapa = LinkedHashMap<String, App>()
        val pacotesTv = HashSet<String>()
        fun adicionar(categoria: String, deTv: Boolean) {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(categoria)
            for (r in pm.queryIntentActivities(intent, 0)) {
                val ai = r.activityInfo ?: continue
                if (ai.packageName == app.packageName) continue
                // Na TV, se o app tem versão de TV, ela substitui a do celular.
                if (!deTv && ai.packageName in pacotesTv) continue
                if (deTv) pacotesTv += ai.packageName
                val chave = ai.packageName + "/" + ai.name
                if (chave in mapa) continue
                val nome = (r.loadLabel(pm)?.toString() ?: "").trim().ifEmpty { ai.packageName }
                val info = ai.applicationInfo
                val codigo = if (Build.VERSION.SDK_INT >= 26) info.category else -1
                val sistema = info.flags and ApplicationInfo.FLAG_SYSTEM != 0
                val atualizado = info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0
                mapa[chave] = App(chave, ai.packageName, ai.name, nome, codigo, deTv, sistema && !atualizado)
            }
        }
        if (tv) adicionar(LEANBACK, true)
        adicionar(Intent.CATEGORY_LAUNCHER, false)
        return Organizacao.ordenar(mapa.values.toList())
    }

    /**
     * Põe o ícone do app na imagem. Desenha numa linha de fundo e guarda para a próxima vez.
     * @param formato "upaon" (o ícone no quadrado arredondado do Upaon), "letras" (a inicial em cor, como
     * na tela inicial do Upaon) ou "original" (o ícone como o app manda).
     */
    fun icone(app: App, alvo: ImageView, tamanhoPx: Int, formato: String = "original") {
        val claro = !Tema.atual.escuro
        val chave = "i:$tamanhoPx:$formato:$claro:${app.chave}"
        alvo.tag = chave
        val pronto = cache.get(chave)
        if (pronto != null) {
            alvo.setImageBitmap(pronto)
            return
        }
        alvo.setImageDrawable(null)
        val paleta = Tema.atual
        desenhos.execute {
            val bmp = if (formato == "letras") {
                Icones.letra(app.nome, tamanhoPx)
            } else {
                val d = try { pm.getActivityIcon(ComponentName(app.pacote, app.atividade)) } catch (e: Exception) { pm.defaultActivityIcon }
                if (formato == "upaon") Icones.upaon(d, tamanhoPx, paleta) else paraBitmap(d, tamanhoPx, tamanhoPx)
            }
            cache.put(chave, bmp)
            principal.post { if (alvo.tag == chave) alvo.setImageBitmap(bmp) }
        }
    }

    /**
     * Banner de TV (16:9) do app. Se o app não tiver banner, chama semBanner() e a tela
     * mostra o ícone com o nome.
     */
    fun banner(app: App, alvo: ImageView, larguraPx: Int, alturaPx: Int, semBannerAqui: () -> Unit) {
        val chave = "b:$larguraPx:${app.chave}"
        alvo.tag = chave
        if (synchronized(semBanner) { app.chave in semBanner }) {
            alvo.setImageDrawable(null)
            semBannerAqui()
            return
        }
        val pronto = cache.get(chave)
        if (pronto != null) {
            alvo.setImageBitmap(pronto)
            return
        }
        alvo.setImageDrawable(null)
        desenhos.execute {
            val d: Drawable? = try {
                val ai = pm.getActivityInfo(ComponentName(app.pacote, app.atividade), 0)
                ai.loadBanner(pm) ?: ai.applicationInfo.loadBanner(pm)
            } catch (e: Exception) {
                null
            }
            if (d == null) {
                synchronized(semBanner) { semBanner += app.chave }
                principal.post { if (alvo.tag == chave) semBannerAqui() }
            } else {
                val bmp = paraBitmap(d, larguraPx, alturaPx)
                cache.put(chave, bmp)
                principal.post { if (alvo.tag == chave) alvo.setImageBitmap(bmp) }
            }
        }
    }

    private fun paraBitmap(d: Drawable, largura: Int, altura: Int): Bitmap {
        val bmp = Bitmap.createBitmap(largura.coerceAtLeast(1), altura.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val desenho = d.constantState?.newDrawable()?.mutate() ?: d
        desenho.setBounds(0, 0, largura, altura)
        desenho.draw(Canvas(bmp))
        return bmp
    }

    fun abrir(activity: Activity, app: App, origem: View?) {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(if (app.deTv) LEANBACK else Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(app.pacote, app.atividade))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        val opcoes = origem?.takeIf { it.width > 0 }?.let {
            ActivityOptions.makeScaleUpAnimation(it, 0, 0, it.width, it.height).toBundle()
        }
        try {
            activity.startActivity(intent, opcoes)
        } catch (e: Exception) {
            Toast.makeText(activity, "Não deu para abrir ${app.nome}.", Toast.LENGTH_SHORT).show()
            carregar()
        }
    }

    fun abrirInformacoes(activity: Activity, app: App) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.pacote}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        tentar(activity, intent, "Não deu para abrir as informações do app.")
    }

    fun desinstalar(activity: Activity, app: App) {
        @Suppress("DEPRECATION")
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.pacote}"))
        tentar(activity, intent, "Este aparelho não deixou desinstalar ${app.nome}.")
    }

    /** Abre a tela do sistema para escolher o app de tela inicial. */
    fun escolherTelaInicial(activity: Activity) {
        val home = Intent(Settings.ACTION_HOME_SETTINGS)
        if (home.resolveActivity(pm) != null) {
            tentar(activity, home, "")
            return
        }
        // Sem a tela própria (comum em TV): pede ao sistema para perguntar qual tela inicial usar.
        val escolha = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        tentar(activity, Intent.createChooser(escolha, "Tela inicial"), "")
    }

    private fun tentar(activity: Activity, intent: Intent, erro: String) {
        try {
            activity.startActivity(intent)
        } catch (e: Exception) {
            if (erro.isNotEmpty()) Toast.makeText(activity, erro, Toast.LENGTH_LONG).show()
        }
    }
}
