package com.tasp.keyboard.theme

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ThemeShareManagerTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `import of a valid theme returns id and is retrievable`() {
        val json = """
            {
              "taspTheme": 1,
              "name": "Test Theme",
              "background": "#0A0A0F",
              "keyBackground": "#14141E",
              "keyPressedBackground": "#1C1C26",
              "textColor": "#FFFFFF",
              "dimTextColor": "#8E8E93",
              "accentColor": "#6D5DFC",
              "keyCornerRadius": 12.0,
              "keyBorderWidth": 0.0,
              "keyBorderColor": "#00000000"
            }
        """.trimIndent()

        val newId = ThemeShareManager.importTheme(context, json)
        assertNotNull(newId)
        assertNotNull(ThemeShareManager.exportTheme(context, newId!!))
    }

    @Test
    fun `import of a malformed payload returns null`() {
        assertNull(ThemeShareManager.importTheme(context, "not json at all"))
        assertNull(ThemeShareManager.importTheme(context, """{"other":1}"""))
        assertNull(ThemeShareManager.importTheme(context, """{"taspTheme":99}"""))
    }

    @Test
    fun `fromHex supports 6 and 8 digit forms`() {
        // Via import: 6-digit and 8-digit should both parse.
        val json6 = """
            {"taspTheme":1,"name":"a","background":"#0A0A0F",
             "keyBackground":"#14141E","keyPressedBackground":"#1C1C26",
             "textColor":"#FFFFFF","dimTextColor":"#8E8E93",
             "accentColor":"#6D5DFC"}
        """.trimIndent()
        val id6 = ThemeShareManager.importTheme(context, json6)
        assertNotNull(id6)

        val json8 = json6.replace("#0A0A0F", "#FF0A0A0F")
        val id8 = ThemeShareManager.importTheme(context, json8)
        assertNotNull(id8)
    }

    @Test
    fun `export of an unknown theme returns null`() {
        assertNull(ThemeShareManager.exportTheme(context, "does-not-exist"))
    }

    @Test
    fun `round-trip export then import keeps name`() {
        val seed = """
            {"taspTheme":1,"name":"Roundtrip","background":"#0A0A0F",
             "keyBackground":"#14141E","keyPressedBackground":"#1C1C26",
             "textColor":"#FFFFFF","dimTextColor":"#8E8E93",
             "accentColor":"#6D5DFC","keyCornerRadius":10.0}
        """.trimIndent()
        val firstId = ThemeShareManager.importTheme(context, seed)!!
        val exported = ThemeShareManager.exportTheme(context, firstId)!!
        val secondId = ThemeShareManager.importTheme(context, exported)!!
        assertEquals("Roundtrip", ThemeShareManager.exportTheme(context, secondId)?.let {
            org.json.JSONObject(it).optString("name")
        })
    }
}
