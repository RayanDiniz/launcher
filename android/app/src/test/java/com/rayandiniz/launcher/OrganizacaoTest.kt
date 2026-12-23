package com.rayandiniz.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class OrganizacaoTest {

    private fun app(pacote: String, nome: String, codigo: Int = -1) =
        App("$pacote/.Main", pacote, ".Main", nome, codigo)

    @Test
    fun normalizaSemAcentoEMinusculo() {
        assertEquals("camera", Organizacao.normalizar("  Câmera "))
        assertEquals("configuracoes", Organizacao.normalizar("Configurações"))
    }

    @Test
    fun categoriasPorPalavra() {
        assertEquals(Categoria.COMUNICACAO, Organizacao.categoriaDe(app("com.whatsapp", "WhatsApp", 4)))
        assertEquals(Categoria.SOCIAL, Organizacao.categoriaDe(app("com.instagram.android", "Instagram")))
        assertEquals(Categoria.SOCIAL, Organizacao.categoriaDe(app("com.zhiliaoapp.musically", "TikTok")))
        assertEquals(Categoria.INTERNET, Organizacao.categoriaDe(app("com.android.chrome", "Chrome")))
        assertEquals(Categoria.VIDEO, Organizacao.categoriaDe(app("com.google.android.youtube", "YouTube")))
        assertEquals(Categoria.MUSICA, Organizacao.categoriaDe(app("com.spotify.music", "Spotify")))
        assertEquals(Categoria.FOTOS, Organizacao.categoriaDe(app("com.rayandiniz.camera", "Câmera")))
        assertEquals(Categoria.FERRAMENTAS, Organizacao.categoriaDe(app("com.rayandiniz.calculadora", "Calculadora")))
        assertEquals(Categoria.FERRAMENTAS, Organizacao.categoriaDe(app("com.android.settings", "Configurações")))
        assertEquals(Categoria.PRODUTIVIDADE, Organizacao.categoriaDe(app("com.google.android.apps.docs", "Drive")))
    }

    @Test
    fun usaCategoriaDoSistemaQuandoNenhumaPalavraBate() {
        assertEquals(Categoria.JOGOS, Organizacao.categoriaDe(app("com.exemplo.xyz", "Corrida", 0)))
        assertEquals(Categoria.OUTROS, Organizacao.categoriaDe(app("com.exemplo.xyz", "Banco Tal")))
    }

    @Test
    fun ordenaSemLigarParaAcento() {
        val lista = Organizacao.ordenar(listOf(app("c", "Zoom"), app("a", "Ágenda"), app("b", "banco")))
        assertEquals(listOf("Ágenda", "banco", "Zoom"), lista.map { it.nome })
    }

    @Test
    fun buscaComecoAntesDoMeio() {
        val apps = listOf(app("a", "Google Maps"), app("b", "Mapas offline"), app("c", "Câmera"), app("d", "Ampliador"))
        assertEquals(listOf("Mapas offline", "Google Maps"), Organizacao.buscar(apps, "ma").map { it.nome })
        assertEquals(listOf("Ampliador"), Organizacao.buscar(apps, "lia").map { it.nome })
        assertEquals(listOf("Câmera"), Organizacao.buscar(apps, "camera").map { it.nome })
        assertEquals(apps, Organizacao.buscar(apps, "  "))
    }

    @Test
    fun agrupaSoCategoriasComApps() {
        val grupos = Organizacao.agrupar(listOf(app("com.whatsapp", "WhatsApp"), app("com.x", "X")))
        assertEquals(listOf(Categoria.COMUNICACAO, Categoria.OUTROS), grupos.keys.toList())
    }
}
