package com.tasp.keyboard.layout

import org.junit.Assert.assertEquals
import org.junit.Test

class KeyRemapStoreTest {

    @Test
    fun `resolve returns original char when unremapped`() {
        val store = KeyRemapStore.createEmpty()
        assertEquals('e', store.resolve(KeyboardMode.LETTERS, 'e'))
    }

    @Test
    fun `set then resolve returns remapped char`() {
        val store = KeyRemapStore.createEmpty()
        store.set(KeyboardMode.LETTERS, 'e', 'd')
        assertEquals('d', store.resolve(KeyboardMode.LETTERS, 'e'))
        // Other modes / keys unaffected
        assertEquals('e', store.resolve(KeyboardMode.SHIFTED, 'e'))
        assertEquals('f', store.resolve(KeyboardMode.LETTERS, 'f'))
    }

    @Test
    fun `set to same char clears the remap`() {
        val store = KeyRemapStore.createEmpty()
        store.set(KeyboardMode.LETTERS, 'e', 'd')
        store.set(KeyboardMode.LETTERS, 'e', 'e')
        assertEquals('e', store.resolve(KeyboardMode.LETTERS, 'e'))
        assertEquals(0, store.count())
    }

    @Test
    fun `clear removes a remap`() {
        val store = KeyRemapStore.createEmpty()
        store.set(KeyboardMode.LETTERS, 'e', 'd')
        store.clear(KeyboardMode.LETTERS, 'e')
        assertEquals('e', store.resolve(KeyboardMode.LETTERS, 'e'))
    }

    @Test
    fun `resetAll clears everything`() {
        val store = KeyRemapStore.createEmpty()
        store.set(KeyboardMode.LETTERS, 'e', 'd')
        store.set(KeyboardMode.SYMBOLS_1, '1', '!')
        assertEquals(2, store.count())
        store.resetAll()
        assertEquals(0, store.count())
        assertEquals('e', store.resolve(KeyboardMode.LETTERS, 'e'))
        assertEquals('1', store.resolve(KeyboardMode.SYMBOLS_1, '1'))
    }

    @Test
    fun `remaps are keyed by mode and original char`() {
        val store = KeyRemapStore.createEmpty()
        store.set(KeyboardMode.LETTERS, 'a', 'b')
        store.set(KeyboardMode.SHIFTED, 'a', 'c')
        assertEquals('b', store.resolve(KeyboardMode.LETTERS, 'a'))
        assertEquals('c', store.resolve(KeyboardMode.SHIFTED, 'a'))
    }
}
