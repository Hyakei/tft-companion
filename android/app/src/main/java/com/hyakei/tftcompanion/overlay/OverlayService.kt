package com.hyakei.tftcompanion.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.os.IBinder
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyakei.tftcompanion.data.local.SyncMetaKeys
import com.hyakei.tftcompanion.data.sync.MetaRepository
import com.hyakei.tftcompanion.ui.AcademyApp
import com.hyakei.tftcompanion.ui.components.HexagonShape
import com.hyakei.tftcompanion.ui.theme.TftColors
import com.hyakei.tftcompanion.ui.theme.TftCompanionTheme
import kotlin.math.abs

/**
 * Foreground service hosting the floating overlay: the same AcademyApp
 * composable as the full-screen app, inside a draggable/resizable
 * WindowManager panel that minimizes to a bubble. All UI + geometry state
 * lives in [OverlayStateHolder], so rotation and minimize never reset it.
 */
class OverlayService : Service() {

    private val holder = OverlayStateHolder()
    private lateinit var windowManager: OverlayWindowManager
    private lateinit var repository: MetaRepository

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        repository = MetaRepository(this)
        windowManager = OverlayWindowManager(this, holder)
        startForegroundWithNotification()
        showMain()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (holder.minimized) showBubble() else showMain()
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        windowManager.onConfigurationChanged()
    }

    override fun onDestroy() {
        isRunning = false
        windowManager.destroy()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun showMain() {
        windowManager.showMain {
            TftCompanionTheme {
                OverlayPanel(
                    repository = repository,
                    holder = holder,
                    onDrag = { dx, dy -> windowManager.moveMainBy(dx, dy) },
                    onResize = { dx, dy -> windowManager.resizeMainBy(dx, dy) },
                    onMinimize = { showBubble() },
                    onClose = { stopSelf() },
                    onSearchFocusChanged = { windowManager.setSearchFocused(it) }
                )
            }
        }
    }

    private fun showBubble() {
        windowManager.showBubble {
            TftCompanionTheme {
                OverlayBubble(
                    onDrag = { dx, dy -> windowManager.moveBubbleBy(dx, dy) },
                    onTap = { showMain() }
                )
            }
        }
    }

    private fun startForegroundWithNotification() {
        val channelId = "tft_overlay"
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                channelId,
                "TFT Companion Overlay",
                NotificationManager.IMPORTANCE_LOW
            )
        )
        val notification: Notification = Notification.Builder(this, channelId)
            .setContentTitle("TFT Companion overlay")
            .setContentText("Tier list floating over your game")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 1001

        /** Lets the main app toggle the overlay on/off. */
        @Volatile
        var isRunning: Boolean = false
            private set
    }
}

@Composable
private fun OverlayPanel(
    repository: MetaRepository,
    holder: OverlayStateHolder,
    onDrag: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit,
    onMinimize: () -> Unit,
    onClose: () -> Unit,
    onSearchFocusChanged: (Boolean) -> Unit
) {
    val comps by repository.comps.collectAsState(initial = emptyList())
    val items by repository.items.collectAsState(initial = emptyList())
    val patchState = remember { androidx.compose.runtime.mutableStateOf("") }
    LaunchedEffect(Unit) {
        repository.seedIfEmpty()
        patchState.value = repository.metaValue(SyncMetaKeys.PATCH) ?: ""
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(16.dp))
            .background(TftColors.Background)
            .border(1.dp, TftColors.Gold, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Drag handle bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TftColors.Surface)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount.x, dragAmount.y)
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.DragHandle,
                    contentDescription = "Drag overlay",
                    tint = TftColors.Gold,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "TFT Companion",
                    color = TftColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 8.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = "Minimize to bubble",
                    tint = TftColors.Gold,
                    modifier = Modifier
                        .size(26.dp)
                        .clickable { onMinimize() }
                        .padding(2.dp)
                )
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close overlay",
                    tint = TftColors.Gold,
                    modifier = Modifier
                        .size(26.dp)
                        .clickable { onClose() }
                        .padding(2.dp)
                )
            }
            if (comps.isEmpty()) {
                Text(
                    text = "Loading meta data…",
                    color = TftColors.TextPrimary,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                AcademyApp(
                    comps = comps,
                    items = items,
                    state = holder.tierListState,
                    patchLabel = if (patchState.value.isEmpty()) {
                        "Patch —"
                    } else {
                        "Patch ${patchState.value}"
                    },
                    updatedLabel = "Overlay",
                    modifier = Modifier.weight(1f),
                    onSearchFocusChanged = onSearchFocusChanged
                )
            }
        }
        // Resize grip: clearly visible gold corner triangle with grip
        // lines, padded inside the window so it is never clipped.
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp)
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(TftColors.Surface)
                .border(1.dp, TftColors.Gold, RoundedCornerShape(10.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onResize(dragAmount.x, dragAmount.y)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.foundation.Canvas(modifier = Modifier.size(24.dp)) {
                val gold = TftColors.Gold
                // filled corner triangle
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width, 0f)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(path, gold.copy(alpha = 0.35f))
                // grip lines
                for (i in 1..3) {
                    val offset = i * size.width / 4f
                    drawLine(
                        color = gold,
                        start = androidx.compose.ui.geometry.Offset(size.width - offset, size.height),
                        end = androidx.compose.ui.geometry.Offset(size.width, size.height - offset),
                        strokeWidth = 4f
                    )
                }
            }
        }
    }
}

@Composable
private fun OverlayBubble(
    onDrag: (Float, Float) -> Unit,
    onTap: () -> Unit
) {
    var totalDrag = remember { 0f }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(HexagonShape)
            .background(TftColors.Gold)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onDragEnd = { if (abs(totalDrag) < 24f) onTap() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        totalDrag += abs(dragAmount.x) + abs(dragAmount.y)
                        onDrag(dragAmount.x, dragAmount.y)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "T",
            color = Color.Black,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}
