package ar.gob.santacruzdellago.vscl.core.notifications

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class ClaimNotifierTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val resolved = PushMessage.ClaimEvent(
        "c-1",
        "R-2026-000123",
        "Bache",
        PushChannel.MIS_RECLAMOS,
        "MEDIA",
        "STATUS",
        "RESUELTO",
    )

    @Before
    fun setUp() {
        NotificationChannels.register(context, PushApp.VECINO)
    }

    @Test
    fun `crea los canales de cada app con la importancia esperada`() {
        assertEquals(setOf("mis_reclamos", "urgentes"), manager.notificationChannels.map { it.id }.toSet())
        assertEquals(NotificationManager.IMPORTANCE_HIGH, manager.getNotificationChannel("urgentes").importance)
        assertEquals("Mis reclamos", manager.getNotificationChannel("mis_reclamos").name)
    }

    @Test
    fun `muestra el aviso con texto y deep link al reclamo`() {
        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ClaimNotifier(context, PushApp.VECINO).show(resolved)

        val notification = shadowOf(manager).allNotifications.single()
        val shadow = shadowOf(notification)
        assertEquals("Bache · R-2026-000123", shadow.contentTitle)
        assertEquals("¡Reclamo resuelto! Contanos cómo te fue.", shadow.contentText)
        assertEquals("mis_reclamos", notification.channelId)
        val intent = shadowOf(notification.contentIntent).savedIntent
        assertEquals("vscl://reclamos/c-1", intent.dataString)
        assertEquals(context.packageName, intent.`package`)
    }

    @Test
    fun `el mismo reclamo reemplaza su aviso`() {
        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val notifier = ClaimNotifier(context, PushApp.VECINO)
        notifier.show(resolved)
        notifier.show(resolved.copy(status = "REABIERTO"))
        assertEquals(1, shadowOf(manager).allNotifications.size)
    }

    @Test
    fun `sin permiso no muestra nada`() {
        shadowOf(context as Application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ClaimNotifier(context, PushApp.VECINO).show(resolved)
        assertTrue(shadowOf(manager).allNotifications.isEmpty())
    }
}
