package com.rayandiniz.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AjustesTest {

    private val a = "com.a/.Main"
    private val b = "com.b/.Main"
    private val c = "com.c/.Main"

    @Test
    fun favoritarEDesfavoritar() {
        val x = Ajustes().alternarFavorito(a).alternarFavorito(b)
        assertEquals(listOf(a, b), x.favoritos)
        assertEquals(listOf(b), x.alternarFavorito(a).favoritos)
    }

    @Test
    fun moverFavorito() {
        val x = Ajustes(favoritos = listOf(a, b, c))
        assertEquals(listOf(b, a, c), x.moverFavorito(b, -1).favoritos)
        assertEquals(listOf(a, c, b), x.moverFavorito(b, 1).favoritos)
        assertEquals(listOf(a, b, c), x.moverFavorito(a, -1).favoritos)
    }

    @Test
    fun esconderTiraDosFavoritos() {
        val x = Ajustes(favoritos = listOf(a, b)).esconder(a)
        assertEquals(listOf(b), x.favoritos)
        assertTrue(a in x.ocultos)
        assertFalse(a in x.mostrar(a).ocultos)
    }

    @Test
    fun appFicaEmUmaPastaSo() {
        val x = Ajustes().moverParaPasta(a, "Trabalho").moverParaPasta(a, "Casa")
        assertEquals("Casa", x.pastaDe(a))
        assertEquals(emptyList<String>(), x.pastas["Trabalho"])
        assertNull(x.moverParaPasta(a, null).pastaDe(a))
    }

    @Test
    fun pastaSemNomeRepetido() {
        val x = Ajustes().criarPasta("Trabalho").criarPasta("trabalho").criarPasta("  ")
        assertEquals(listOf("Trabalho"), x.pastas.keys.toList())
        assertEquals("Trabalho", x.moverParaPasta(a, "TRABALHO").pastaDe(a))
    }

    @Test
    fun renomearEApagarPasta() {
        val x = Ajustes().moverParaPasta(a, "Velha").criarPasta("Outra")
        val r = x.renomearPasta("Velha", "Nova")
        assertEquals(listOf("Nova", "Outra"), r.pastas.keys.toList())
        assertEquals("Nova", r.pastaDe(a))
        assertEquals(x, x.renomearPasta("Velha", "outra"))
        assertNull(r.apagarPasta("Nova").pastaDe(a))
    }

    @Test
    fun jsonIdaEVolta() {
        val x = Ajustes(listOf(b, a), setOf(c), linkedMapOf("Trabalho" to listOf(a), "Casa" to emptyList()))
        val y = Ajustes.deJsonOuNulo(x.paraJson())
        assertEquals(x, y)
        assertEquals(listOf("Trabalho", "Casa"), y!!.pastas.keys.toList())
    }

    @Test
    fun importarRecusaArquivoDeOutroApp() {
        assertNull(Ajustes.deJsonOuNulo("""{"favoritos":["com.a/.Main"]}"""))
        assertNull(Ajustes.deJsonOuNulo("não é json"))
        assertNull(Ajustes.deJsonOuNulo(""))
        assertEquals(Ajustes(), Ajustes.deJson("estragado"))
        assertEquals(listOf(a), Ajustes.deJson("""{"favoritos":["com.a/.Main","lixo"]}""").favoritos)
    }

    @Test
    fun moverFavoritoParaPosicao() {
        val x = Ajustes(favoritos = listOf(a, b, c))
        assertEquals(listOf(b, c, a), x.moverFavoritoPara(a, 2).favoritos)
        assertEquals(listOf(c, a, b), x.moverFavoritoPara(c, 0).favoritos)
        assertEquals(listOf(a, b, c), x.moverFavoritoPara(b, 1).favoritos)
        assertEquals(listOf(b, c, a), x.moverFavoritoPara(a, 99).favoritos)
    }

    @Test
    fun aparenciaIdaEVoltaECorrigeValoresDesconhecidos() {
        val x = Ajustes().comAparencia(Aparencia("sistema", "grande", 6, "pequeno", false))
        assertEquals(x, Ajustes.deJsonOuNulo(x.paraJson()))
        val estranho = Ajustes().comAparencia(Aparencia("xadrez", "gigante", 9, "digital", true))
        assertEquals(Aparencia(), estranho.aparencia)
        // Arquivo da versão 1, sem aparência: fica o padrão.
        assertEquals(Aparencia(), Ajustes.deJson("""{"favoritos":[]}""").aparencia)
    }

    @Test
    fun recentesGuardaOsTresUltimosSemRepetir() {
        val d = "com.d/.Main"
        val x = Ajustes().registrarRecente(a).registrarRecente(b).registrarRecente(a).registrarRecente(c).registrarRecente(d)
        assertEquals(listOf(d, c, a), x.recentes)
        assertEquals(listOf(d, a), x.tirarRecente(c).recentes)
        // Esconder tira dos recentes também.
        assertEquals(listOf(c, a), x.esconder(d).recentes)
    }

    @Test
    fun temaFormatoERecentesIdaEVolta() {
        val x = Ajustes(recentes = listOf(b, a))
            .comAparencia(Aparencia(fundo = "brilho", tema = "escuro", formato = "letras", recentes = false))
        assertEquals(x, Ajustes.deJsonOuNulo(x.paraJson()))
        val estranho = Ajustes().comAparencia(Aparencia(tema = "roxo", formato = "redondo"))
        assertEquals("claro", estranho.aparencia.tema)
        assertEquals("upaon", estranho.aparencia.formato)
    }

    @Test
    fun arquivoDaVersao1NoPadraoPassaParaACaraDoUpaon() {
        val antigo = """{"app":"inicio-zinidtech","versao":1,"aparencia":{"fundo":"sistema","relogio":"grande"}}"""
        val y = Ajustes.deJson(antigo).aparencia
        assertEquals("upaon", y.fundo)
        assertEquals("pequeno", y.relogio)
        // Quem tinha escolhido outro fundo continua com ele.
        val grade = """{"app":"inicio-zinidtech","versao":1,"aparencia":{"fundo":"grade","relogio":"escondido"}}"""
        assertEquals("grade", Ajustes.deJson(grade).aparencia.fundo)
        assertEquals("escondido", Ajustes.deJson(grade).aparencia.relogio)
        // Na versão 2 o papel de parede do aparelho é uma escolha e fica.
        val novo = Ajustes().comAparencia(Aparencia(fundo = "sistema", relogio = "grande"))
        assertEquals("sistema", Ajustes.deJson(novo.paraJson()).aparencia.fundo)
        assertEquals("grande", Ajustes.deJson(novo.paraJson()).aparencia.relogio)
    }
}
