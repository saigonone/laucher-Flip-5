package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.model.EssentialSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("FlipCover", appName)
    }

    @Test
    fun `manifest declares standard android home launcher intent`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addCategory(Intent.CATEGORY_DEFAULT)
        }
        val resolved = context.packageManager.queryIntentActivities(homeIntent, 0)
        assertTrue(
            "MainActivity should handle CATEGORY_HOME intent",
            resolved.any { it.activityInfo.packageName == context.packageName },
        )
    }

    @Test
    fun `essential slots contain phone messages zalo and chrome`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val labels = EssentialSlot.entries.map { context.getString(it.defaultLabelRes) }
        assertEquals(listOf("Điện thoại", "Tin nhắn", "Zalo", "Chrome"), labels)
    }
}
