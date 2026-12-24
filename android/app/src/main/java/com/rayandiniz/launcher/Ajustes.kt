package com.rayandiniz.launcher

import org.json.JSONArray
import org.json.JSONObject

/**
 * O que você organizou: favoritos (em ordem), apps escondidos e pastas.
 * É imutável: cada mudança devolve um Ajustes novo, o que facilita o Desfazer.
 */
data class Ajustes(
    val favoritos: List<String> = emptyList(),
    val ocultos: Set<String> = emptySet(),
    /** Nome da pasta -> apps dentro dela, na ordem em que as pastas foram criadas. */
    val pastas: Map<String, List<String>> = emptyMap(),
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

    /** Esconder tira dos favoritos, para o app sumir de toda a tela. */
    fun esconder(chave: String) = copy(ocultos = ocultos + chave, favoritos = favoritos - chave)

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
            .put("versao", 1)
            .put("favoritos", JSONArray(favoritos))
            .put("ocultos", JSONArray(ocultos.sorted()))
            .put("pastas", pastasJson)
            .toString(2)
    }

    companion object {
        const val ID_APP = "inicio-zinidtech"
        const val TAMANHO_MAXIMO_PASTA = 24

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
                Ajustes(
                    favoritos = lista(json.optJSONArray("favoritos")).distinct(),
                    ocultos = lista(json.optJSONArray("ocultos")).toSet(),
                    pastas = pastas,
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
