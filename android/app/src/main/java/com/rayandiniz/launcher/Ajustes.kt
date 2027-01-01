package com.rayandiniz.launcher

import org.json.JSONArray
import org.json.JSONObject

/** Como a tela aparece: tema, papel de parede, ícones, colunas, relógio, data e recentes. */
data class Aparencia(
    /** "upaon" (o degradê do Upaon), "liso", "sistema" (o papel de parede do aparelho) ou um dos fundos da ZinidTech: "grade", "brilho", "linhas". */
    val fundo: String = FUNDO_PADRAO,
    /** "pequeno", "medio" ou "grande". */
    val icone: String = "medio",
    /** 4, 5 ou 6 colunas; 0 = automático pela largura da tela. */
    val colunas: Int = 0,
    /** "grande", "pequeno" ou "escondido". */
    val relogio: String = "pequeno",
    val data: Boolean = true,
    /** "claro" (o padrão do Upaon), "escuro" ou "sistema" (segue o modo escuro do Android). */
    val tema: String = "claro",
    /** "upaon" (o ícone do app no quadrado arredondado do Upaon), "letras" (a inicial em cor, como no Upaon hoje) ou "original". */
    val formato: String = "upaon",
    /** Mostra os últimos apps abertos em cima da grade, como os "Abertos" do Upaon. */
    val recentes: Boolean = true,
) {
    companion object {
        const val FUNDO_PADRAO = "upaon"
        val FUNDOS = listOf("upaon", "sistema", "grade", "brilho", "linhas", "liso")
        val ICONES = listOf("pequeno", "medio", "grande")
        val COLUNAS = listOf(0, 4, 5, 6)
        val RELOGIOS = listOf("grande", "pequeno", "escondido")
        val TEMAS = listOf("claro", "escuro", "sistema")
        val FORMATOS = listOf("upaon", "letras", "original")

        /** Corrige valores desconhecidos (de um arquivo antigo ou estragado) para o padrão. */
        fun limpa(a: Aparencia) = Aparencia(
            fundo = a.fundo.takeIf { it in FUNDOS } ?: FUNDO_PADRAO,
            icone = a.icone.takeIf { it in ICONES } ?: "medio",
            colunas = a.colunas.takeIf { it in COLUNAS } ?: 0,
            relogio = a.relogio.takeIf { it in RELOGIOS } ?: "pequeno",
            data = a.data,
            tema = a.tema.takeIf { it in TEMAS } ?: "claro",
            formato = a.formato.takeIf { it in FORMATOS } ?: "upaon",
            recentes = a.recentes,
        )
    }
}

/**
 * O que você organizou: favoritos (em ordem), apps escondidos e pastas.
 * É imutável: cada mudança devolve um Ajustes novo, o que facilita o Desfazer.
 */
data class Ajustes(
    val favoritos: List<String> = emptyList(),
    val ocultos: Set<String> = emptySet(),
    /** Nome da pasta -> apps dentro dela, na ordem em que as pastas foram criadas. */
    val pastas: Map<String, List<String>> = emptyMap(),
    val aparencia: Aparencia = Aparencia(),
    /** Os últimos apps abertos pelo Início, do mais novo para o mais velho. */
    val recentes: List<String> = emptyList(),
) {
    fun ehFavorito(chave: String) = chave in favoritos

    fun alternarFavorito(chave: String): Ajustes =
        if (ehFavorito(chave)) copy(favoritos = favoritos - chave)
        else copy(favoritos = favoritos + chave, ocultos = ocultos - chave)

    /** Move um favorito para a frente (delta -1) ou para trás (delta +1). */
    fun moverFavorito(chave: String, delta: Int): Ajustes {
        val i = favoritos.indexOf(chave)
        if (i < 0) return this
        val destino = (i + delta).coerceIn(0, favoritos.size - 1)
        if (destino == i) return this
        val lista = favoritos.toMutableList()
        lista.removeAt(i)
        lista.add(destino, chave)
        return copy(favoritos = lista)
    }

    /** Põe o favorito na posição dada (usado ao arrastar o ícone na tela inicial). */
    fun moverFavoritoPara(chave: String, posicao: Int): Ajustes {
        val i = favoritos.indexOf(chave)
        if (i < 0) return this
        val destino = posicao.coerceIn(0, favoritos.size - 1)
        if (destino == i) return this
        val lista = favoritos.toMutableList()
        lista.removeAt(i)
        lista.add(destino, chave)
        return copy(favoritos = lista)
    }

    fun comAparencia(nova: Aparencia) = copy(aparencia = Aparencia.limpa(nova))

    /** Guarda o app como o mais recente (no máximo [MAXIMO_RECENTES]). */
    fun registrarRecente(chave: String): Ajustes {
        val lista = (listOf(chave) + (recentes - chave)).take(MAXIMO_RECENTES)
        return if (lista == recentes) this else copy(recentes = lista)
    }

    fun tirarRecente(chave: String) = copy(recentes = recentes - chave)

    /** Esconder tira dos favoritos e dos recentes, para o app sumir de toda a tela. */
    fun esconder(chave: String) = copy(ocultos = ocultos + chave, favoritos = favoritos - chave, recentes = recentes - chave)

    fun mostrar(chave: String) = copy(ocultos = ocultos - chave)

    fun pastaDe(chave: String): String? = pastas.entries.firstOrNull { chave in it.value }?.key

    fun existePasta(nome: String): Boolean {
        val alvo = Organizacao.normalizar(nome)
        return pastas.keys.any { Organizacao.normalizar(it) == alvo }
    }

    fun criarPasta(nome: String): Ajustes {
        val limpo = limparNome(nome)
        if (limpo.isEmpty() || existePasta(limpo)) return this
        return copy(pastas = pastas + (limpo to emptyList()))
    }

    /** Põe o app numa pasta (cria a pasta se não existir) ou tira de todas, com pasta = null. Um app fica em uma pasta só. */
    fun moverParaPasta(chave: String, pasta: String?): Ajustes {
        val novo = LinkedHashMap<String, List<String>>()
        for ((nome, apps) in pastas) novo[nome] = apps - chave
        if (pasta != null) {
            val limpo = limparNome(pasta)
            if (limpo.isEmpty()) return copy(pastas = novo)
            val existente = novo.keys.firstOrNull { Organizacao.normalizar(it) == Organizacao.normalizar(limpo) } ?: limpo
            novo[existente] = (novo[existente] ?: emptyList()) + chave
        }
        return copy(pastas = novo)
    }

    fun renomearPasta(antigo: String, novoNome: String): Ajustes {
        val limpo = limparNome(novoNome)
        if (limpo.isEmpty() || antigo !in pastas) return this
        if (Organizacao.normalizar(limpo) != Organizacao.normalizar(antigo) && existePasta(limpo)) return this
        val novo = LinkedHashMap<String, List<String>>()
        for ((nome, apps) in pastas) novo[if (nome == antigo) limpo else nome] = apps
        return copy(pastas = novo)
    }

    /** Apagar a pasta não apaga os apps: eles só voltam a ficar fora de pasta. */
    fun apagarPasta(nome: String) = copy(pastas = pastas - nome)

    fun paraJson(): String {
        val pastasJson = JSONObject()
        for ((nome, apps) in pastas) pastasJson.put(nome, JSONArray(apps))
        return JSONObject()
            .put("app", ID_APP)
            .put("versao", VERSAO)
            .put("favoritos", JSONArray(favoritos))
            .put("ocultos", JSONArray(ocultos.sorted()))
            .put("pastas", pastasJson)
            .put("aparencia", JSONObject()
                .put("fundo", aparencia.fundo)
                .put("icone", aparencia.icone)
                .put("colunas", aparencia.colunas)
                .put("relogio", aparencia.relogio)
                .put("data", aparencia.data)
                .put("tema", aparencia.tema)
                .put("formato", aparencia.formato)
                .put("recentes", aparencia.recentes))
            .put("recentes", JSONArray(recentes))
            .toString(2)
    }

    companion object {
        const val ID_APP = "inicio-zinidtech"
        const val TAMANHO_MAXIMO_PASTA = 24
        const val MAXIMO_RECENTES = 3
        /** 2: a versão com a cara do Upaon (tema, formato dos ícones e recentes). */
        const val VERSAO = 2
        private const val FUNDO_UPAON = "upaon"

        fun limparNome(nome: String): String =
            nome.replace(Regex("\\s+"), " ").trim().take(TAMANHO_MAXIMO_PASTA)

        /** Lê o que foi salvo no aparelho. Texto vazio ou estragado vira Ajustes vazio. */
        fun deJson(texto: String?): Ajustes = deJsonOuNulo(texto, exigirId = false) ?: Ajustes()

        /**
         * Lê um arquivo importado. Devolve null se não for um arquivo de ajustes do Início
         * (com exigirId, o campo "app" precisa ser o deste app).
         */
        fun deJsonOuNulo(texto: String?, exigirId: Boolean = true): Ajustes? {
            if (texto.isNullOrBlank()) return null
            return try {
                val json = JSONObject(texto)
                if (exigirId && json.optString("app") != ID_APP) return null
                val pastas = LinkedHashMap<String, List<String>>()
                json.optJSONObject("pastas")?.let { obj ->
                    val nomes = obj.keys()
                    while (nomes.hasNext()) {
                        val nome = nomes.next()
                        val limpo = limparNome(nome)
                        if (limpo.isEmpty() || pastas.keys.any { Organizacao.normalizar(it) == Organizacao.normalizar(limpo) }) continue
                        pastas[limpo] = lista(obj.optJSONArray(nome)).distinct()
                    }
                }
                val ap = json.optJSONObject("aparencia")
                val padrao = Aparencia()
                var aparencia = if (ap == null) padrao else Aparencia.limpa(Aparencia(
                    fundo = ap.optString("fundo", padrao.fundo),
                    icone = ap.optString("icone", padrao.icone),
                    colunas = ap.optInt("colunas", padrao.colunas),
                    relogio = ap.optString("relogio", padrao.relogio),
                    data = ap.optBoolean("data", padrao.data),
                    tema = ap.optString("tema", padrao.tema),
                    formato = ap.optString("formato", padrao.formato),
                    recentes = ap.optBoolean("recentes", padrao.recentes),
                ))
                // Na versão 1 o padrão era o papel de parede do aparelho e o relógio grande; na cara do Upaon,
                // quem ainda estava no padrão passa para o degradê do Upaon e o relógio pequeno.
                if (json.optInt("versao", 1) < 2 && ap != null) {
                    if (aparencia.fundo == "sistema") aparencia = aparencia.copy(fundo = FUNDO_UPAON)
                    if (aparencia.relogio == "grande") aparencia = aparencia.copy(relogio = "pequeno")
                }
                val ocultos = lista(json.optJSONArray("ocultos")).toSet()
                Ajustes(
                    favoritos = lista(json.optJSONArray("favoritos")).distinct(),
                    ocultos = ocultos,
                    pastas = pastas,
                    aparencia = aparencia,
                    recentes = lista(json.optJSONArray("recentes")).distinct().filter { it !in ocultos }.take(MAXIMO_RECENTES),
                )
            } catch (e: Exception) {
                null
            }
        }

        private fun lista(array: JSONArray?): List<String> {
            if (array == null) return emptyList()
            val saida = ArrayList<String>(array.length())
            for (i in 0 until array.length()) {
                val valor = array.optString(i, "")
                if (valor.contains('/')) saida += valor
            }
            return saida
        }
    }
}
