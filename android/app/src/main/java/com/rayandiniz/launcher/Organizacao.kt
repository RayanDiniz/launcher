package com.rayandiniz.launcher

import java.text.Normalizer
import java.util.Locale

/** Um app instalado que aparece na tela de apps. Sem nada do Android, para dar para testar. */
data class App(
    /** "pacote/atividade": identifica o app nos favoritos, nas pastas e nos escondidos. */
    val chave: String,
    val pacote: String,
    val atividade: String,
    val nome: String,
    /** Categoria que o próprio app declara no Android 8 ou mais novo (-1 quando não declara). */
    val codigoCategoria: Int = -1,
    /** true quando o app tem a versão de TV (abre pela categoria LEANBACK_LAUNCHER). */
    val deTv: Boolean = false,
    /** true para apps do sistema que não dá para desinstalar. */
    val fixo: Boolean = false,
)

/** As categorias automáticas, na ordem em que aparecem na tela. */
enum class Categoria(val titulo: String) {
    COMUNICACAO("Comunicação"),
    SOCIAL("Social"),
    INTERNET("Internet"),
    FOTOS("Fotos e câmera"),
    VIDEO("Vídeo"),
    MUSICA("Música e áudio"),
    JOGOS("Jogos"),
    MAPAS("Mapas e transporte"),
    NOTICIAS("Notícias"),
    PRODUTIVIDADE("Produtividade"),
    FERRAMENTAS("Ferramentas"),
    OUTROS("Outros"),
}

object Organizacao {

    /** Minúsculas e sem acento, para a busca achar "camera" em "Câmera". */
    fun normalizar(texto: String): String =
        Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replace(MARCAS, "")
            .lowercase(Locale.ROOT)
            .trim()

    private val MARCAS = Regex("\\p{M}+")

    /**
     * Palavras que aparecem no pacote ou no nome do app. A primeira categoria que bate vence,
     * por isso a ordem importa (WhatsApp fica em Comunicação, e não em Social).
     */
    private val PALAVRAS: List<Pair<Categoria, List<String>>> = listOf(
        Categoria.COMUNICACAO to listOf(
            "whatsapp", "telegram", "messag", "mensage", "mms", "sms", "dialer", "contacts", "contatos",
            "telefone", "phone", "signal", "gmail", "email", "e-mail", "outlook", "discord", "skype",
            "meet", "zoom", "teams",
        ),
        Categoria.SOCIAL to listOf(
            "instagram", "facebook", "tiktok", "musically", "twitter", "threads", "linkedin", "kwai",
            "snapchat", "pinterest", "reddit",
        ),
        Categoria.INTERNET to listOf(
            "chrome", "browser", "firefox", "com.opera", "navegador", "brave", "duckduckgo", "emmx", "sbrowser",
        ),
        Categoria.FOTOS to listOf("camera", "gallery", "galeria", "photos", "fotos", "picsart", "snapseed", "lightroom"),
        Categoria.VIDEO to listOf(
            "youtube", "netflix", "primevideo", "amazon.avod", "disney", "globoplay", "hbo", "capcut",
            "video", "vlc", "twitch", "plutotv", "crunchyroll",
        ),
        Categoria.MUSICA to listOf("spotify", "music", "musica", "deezer", "soundcloud", "podcast", "radio", "recorder", "gravador"),
        Categoria.JOGOS to listOf("game", "jogo", "supercell", "roblox", "freefire"),
        Categoria.MAPAS to listOf("maps", "mapas", "waze", "ubercab", "taxis99", "moovit"),
        Categoria.NOTICIAS to listOf("news", "noticias", "globo.g1"),
        Categoria.PRODUTIVIDADE to listOf(
            "docs", "sheets", "slides", "microsoft.office", "android.apps.drive", "pdf", "notion", "trello",
            "dropbox", "onedrive",
        ),
        Categoria.FERRAMENTAS to listOf(
            "settings", "configura", "calculator", "calculadora", "clock", "relogio", "calendar", "agenda",
            "documentsui", "filemanager", "files", "arquivos", "notes", "notas", "keep", "flashlight", "lanterna",
            "weather", "clima", "scanner", "authenticator", "autenticador", "vending", "com.rayandiniz",
        ),
    )

    /** Código da categoria do Android (ApplicationInfo.CATEGORY_*) para a nossa. */
    private fun categoriaDoSistema(codigo: Int): Categoria? = when (codigo) {
        0 -> Categoria.JOGOS
        1 -> Categoria.MUSICA
        2 -> Categoria.VIDEO
        3 -> Categoria.FOTOS
        4 -> Categoria.SOCIAL
        5 -> Categoria.NOTICIAS
        6 -> Categoria.MAPAS
        7 -> Categoria.PRODUTIVIDADE
        8 -> Categoria.FERRAMENTAS // acessibilidade
        else -> null
    }

    fun categoriaDe(app: App): Categoria {
        val texto = normalizar(app.pacote) + " " + normalizar(app.nome)
        for ((categoria, palavras) in PALAVRAS) {
            if (palavras.any { texto.contains(it) }) return categoria
        }
        return categoriaDoSistema(app.codigoCategoria) ?: Categoria.OUTROS
    }

    /** Ordem alfabética, sem ligar para acento nem maiúscula. */
    fun ordenar(apps: List<App>): List<App> =
        apps.sortedWith(compareBy({ normalizar(it.nome) }, { it.chave }))

    /**
     * Busca pelo nome. Primeiro os que começam com o termo, depois os que têm uma palavra
     * começando com ele, depois os que só contêm. Termo vazio devolve a lista como está.
     */
    fun buscar(apps: List<App>, termo: String): List<App> {
        val t = normalizar(termo)
        if (t.isEmpty()) return apps
        val comeco = mutableListOf<App>()
        val palavra = mutableListOf<App>()
        val meio = mutableListOf<App>()
        for (app in apps) {
            val nome = normalizar(app.nome)
            when {
                nome.startsWith(t) -> comeco += app
                nome.split(' ', '-', '.', '_').any { it.startsWith(t) } -> palavra += app
                nome.contains(t) -> meio += app
            }
        }
        return comeco + palavra + meio
    }

    /** Categorias que têm pelo menos um app, na ordem do enum, com os apps de cada uma. */
    fun agrupar(apps: List<App>): Map<Categoria, List<App>> {
        val grupos = apps.groupBy { categoriaDe(it) }
        return Categoria.entries.filter { grupos.containsKey(it) }.associateWith { grupos.getValue(it) }
    }
}
