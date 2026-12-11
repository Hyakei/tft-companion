package com.hyakei.tftcompanion

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hyakei.tftcompanion.data.local.SyncMetaKeys
import com.hyakei.tftcompanion.data.sync.MetaRepository
import com.hyakei.tftcompanion.data.sync.SyncManager
import com.hyakei.tftcompanion.data.sync.SyncResult
import com.hyakei.tftcompanion.overlay.OverlayService
import com.hyakei.tftcompanion.ui.AcademyApp
import com.hyakei.tftcompanion.ui.TierListState
import com.hyakei.tftcompanion.ui.theme.TftColors
import com.hyakei.tftcompanion.ui.theme.TftCompanionTheme

/**
 * Entry point: Room-backed meta data (seeded from assets, synced via
 * manifest hashes) rendered by the Academy UI, plus the floating overlay
 * launcher.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TftCompanionTheme {
                MetaApp()
            }
        }
    }
}

@Composable
private fun MetaApp() {
    val context = LocalContext.current
    val repository = remember { MetaRepository(context) }
    val state = remember { TierListState() }
    val comps by repository.comps.collectAsState(initial = emptyList())
    val items by repository.items.collectAsState(initial = emptyList())
    var patch by remember { mutableStateOf("") }
    var syncLabel by remember { mutableStateOf("Offline cache") }

    LaunchedEffect(Unit) {
        repository.seedIfEmpty()
        patch = repository.metaValue(SyncMetaKeys.PATCH) ?: ""
        syncLabel = "Syncing…"
        syncLabel = when (val result = SyncManager(repository).sync()) {
            is SyncResult.Updated -> "Updated · Patch ${result.patch}"
            SyncResult.UpToDate -> "Up to date"
            is SyncResult.Failed -> "Offline cache"
        }
        patch = repository.metaValue(SyncMetaKeys.PATCH) ?: patch
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TftColors.Background)
    ) {
        if (comps.isEmpty()) {
            Text(
                text = "Loading meta data…",
                color = TftColors.TextPrimary,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(16.dp)
            )
        } else {
            AcademyApp(
                comps = comps,
                items = items,
                state = state,
                patchLabel = if (patch.isEmpty()) "Patch —" else "Patch $patch",
                updatedLabel = syncLabel
            )
        }
        OverlayLauncher(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }
}

@Composable
private fun OverlayLauncher(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var running by remember { mutableStateOf(OverlayService.isRunning) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(TftColors.Gold)
            .border(1.dp, TftColors.Gold, RoundedCornerShape(999.dp))
            .clickable {
                if (running) {
                    context.stopService(Intent(context, OverlayService::class.java))
                    running = false
                } else if (Settings.canDrawOverlays(context)) {
                    context.startForegroundService(
                        Intent(context, OverlayService::class.java)
                    )
                    running = true
                } else {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                    )
                }
            }
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Text(
            text = if (running) "Matikan Overlay" else "Floating Overlay",
            color = Color.Black,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
