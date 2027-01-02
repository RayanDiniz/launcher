package com.rayandiniz.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class TemaTest {

    @Test
    fun corDoIconeIgualAoUpaon() {
        // No Upaon (vitral/src/movel.rs): a soma dos bytes do nome, resto por 6.
        // "Calculadora" soma 1115, resto 5: o verde 3C8D3F.
        assertEquals(0xFF3C8D3F.toInt(), Tema.corDoIcone("Calculadora"))
        // "Terminal" soma 828, resto 0: o azul-maré 2566C8.
        assertEquals(0xFF2566C8.toInt(), Tema.corDoIcone("Terminal"))
    }

    @Test
    fun inicialEmMaiuscula() {
        assertEquals("C", Icones.inicialDe("câmera"))
        assertEquals("É", Icones.inicialDe(" éter"))
        assertEquals("?", Icones.inicialDe("  "))
    }

    @Test
    fun raioDoQuadradoDoUpaon() {
        assertEquals(16f, Tema.raioDoIcone(60), 0.001f)
        assertEquals(32f, Tema.raioDoIcone(120), 0.001f)
    }
}
