package com.tasp.keyboard.ime

import android.graphics.RectF
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** Contracts for Apple-style fat-finger + undershoot bias + sticky hysteresis. */
class AppleHitboxContractTest {

    private fun geomTwoKeys(): KeyboardGeometry {
        val a = KeyRect(RectF(10f, 10f, 50f, 50f), 'a')
        val s = KeyRect(RectF(54f, 10f, 94f, 50f), 's')
        return KeyboardGeometry(
            keyRects = listOf(a, s),
            shiftRect = RectF(),
            modeRect = RectF(),
            emojiRect = RectF(),
            backspaceRect = RectF(),
            spaceRect = RectF(10f, 60f, 200f, 100f),
            enterRect = RectF(),
            commaRect = RectF(),
            periodRect = RectF()
        )
    }

    @Test
    fun touch_in_gap_resolves_to_a_key() {
        val g = geomTwoKeys()
        val grid = FastHitGrid()
        grid.rebuild(g, 300, 120)
        val hit = grid.hitKey(52f, 30f)
        assertNotNull(hit)
        assert(hit!!.char == 'a' || hit.char == 's')
    }

    @Test
    fun sticky_resists_tiny_jitter() {
        val g = geomTwoKeys()
        val grid = FastHitGrid()
        grid.rebuild(g, 300, 120)
        val a = g.keyRects[0]
        val sticky = grid.hitKeySticky(30f, 30f, a, 40f)
        assertEquals('a', sticky?.char)
        val still = grid.hitKeySticky(40f, 30f, a, 40f)
        assertEquals('a', still?.char)
    }
}
