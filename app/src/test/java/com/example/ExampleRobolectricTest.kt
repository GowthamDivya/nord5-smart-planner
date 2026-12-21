package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.reminders.SystemStatusHelper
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
    fun `app name matches MyDay`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("MyDay", appName)
    }

    @Test
    fun `system status helper returns valid diagnostics`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val status = SystemStatusHelper.checkStatus(context)
        assertTrue(status.manufacturerName.isNotBlank())
    }

    @Test
    fun `backup json round-trips all seeded activities`() {
        val seed = com.example.data.local.SeedData.defaultActivities()
            .mapIndexed { idx, a -> a.copy(id = idx + 1L) }
        val json = com.example.data.backup.BackupManager.toJson(seed, emptyList(), emptyList())
        val restored = com.example.data.backup.BackupManager.fromJson(json).getOrNull()
        org.junit.Assert.assertNotNull(restored)
        assertEquals(seed.size, restored!!.activities.size)
        assertEquals("Java and DSA learning", restored.activities.first { it.title.contains("DSA") }.title)
    }
}
