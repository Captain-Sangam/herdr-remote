package dev.herdrremote.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.herdrremote.HerdrRemoteApp
import dev.herdrremote.R
import dev.herdrremote.ui.theme.Ink
import dev.herdrremote.ui.theme.InkButton
import dev.herdrremote.ui.theme.InkDivider
import dev.herdrremote.ui.theme.InkGroup
import dev.herdrremote.ui.theme.InkHeader
import dev.herdrremote.ui.theme.InkIcon
import dev.herdrremote.ui.theme.InkNote
import dev.herdrremote.ui.theme.InkSwitch
import dev.herdrremote.ui.theme.NoteKind
import dev.herdrremote.ui.theme.SectionHeading
import dev.herdrremote.watch.WatchService

/**
 * How the phone reaches an endpoint: the daemon lists private addresses, then Tailscale ones (a
 * 100.64.0.0/10 address or the MagicDNS name).
 */
fun endpointKind(endpoint: String): String {
    val o = endpoint.split('.')
    val cgnat = o.size == 4 && o[0] == "100" && (o[1].toIntOrNull() ?: 0) in 64..127
    return if (cgnat || endpoint.endsWith(".ts.net")) "Tailscale" else "Wi-Fi"
}

@Composable
fun SettingsScreen(
    app: HerdrRemoteApp,
    onForget: () -> Unit,
    onUsage: () -> Unit,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val state by app.repository.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        InkHeader("Settings", hub = hub(state), trailing = trailing)
        Column(
            Modifier.weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Ink.space.pad)
                .padding(bottom = 18.dp)
        ) {
            SectionHeading("Pairing")
            InkGroup {
                val endpoints = app.store.endpoints
                if (endpoints.isEmpty()) SettingRow(R.drawable.ic_ink_server, "Hub", "None")
                endpoints.forEachIndexed { i, it ->
                    if (i > 0) InkDivider()
                    SettingRow(R.drawable.ic_ink_server, it, endpointKind(it))
                }
                InkDivider()
                SettingRow(R.drawable.ic_ink_phone, "Device ID", app.store.deviceId ?: "-")
            }
            WatchSettings(app)
            InkButton(
                "Usage limits",
                onUsage,
                Modifier.fillMaxWidth().padding(top = 12.dp),
                icon = R.drawable.ic_ink_gauge,
            )
            InkButton(
                "Forget this Mac",
                {
                    app.forgetMac()
                    onForget()
                },
                Modifier.fillMaxWidth().padding(top = 12.dp),
                icon = R.drawable.ic_ink_error,
                bold = true,
            )
            Hint("The Mac keeps this phone listed until you revoke it there.")
        }
    }
}

/** A settings row: an icon, the value, a caption under it and an optional control. */
@Composable
fun SettingRow(
    @DrawableRes icon: Int,
    title: String,
    meta: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 69.dp).padding(vertical = Ink.space.s),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        InkIcon(icon, tint = Ink.colors.accent)
        Column(Modifier.weight(1f)) {
            Text(title, style = Ink.type.body, color = Ink.colors.text)
            if (meta != null) Text(meta, style = Ink.type.caption, color = Ink.colors.muted)
        }
        trailing()
    }
}

@Composable
fun Hint(text: String) {
    Text(
        text,
        Modifier.padding(top = 14.dp),
        style = Ink.type.caption,
        color = Ink.colors.muted,
    )
}

@Composable
fun WatchSettings(app: HerdrRemoteApp) {
    val context = LocalContext.current
    var watch by remember { mutableStateOf(app.store.watch) }
    var note by remember { mutableStateOf<String?>(null) }
    fun turnOn() {
        app.store.watch = true
        watch = true
        note = null
        WatchService.start(context)
        val pm = context.getSystemService(PowerManager::class.java)
        if (!pm.isIgnoringBatteryOptimizations(context.packageName)) {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:${context.packageName}"),
                    )
                )
            }
        }
    }
    val ask =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) turnOn()
            else {
                watch = false
                app.store.watch = false
                note =
                    "Notifications are off for this app, so background watching cannot alert you. Allow them in the system settings to turn this on."
            }
        }
    SectionHeading("Notifications")
    InkGroup {
        SettingRow(
            R.drawable.ic_ink_bell,
            "Agent alerts",
            "When an agent needs you or finishes",
            Modifier.toggleable(
                value = watch,
                role = Role.Switch,
                onValueChange = { on ->
                    if (!on) {
                        app.store.watch = false
                        watch = false
                        note = null
                        WatchService.stop(context)
                        return@toggleable
                    }
                    if (
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                    )
                        turnOn()
                    else ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
            ),
        ) {
            InkSwitch(watch)
        }
    }
    note?.let { InkNote(it, NoteKind.Error, Modifier.padding(top = 10.dp)) }
    Hint(
        "Alerts require a connection to your hub. An expanded alert shows the command only while the phone is unlocked."
    )
}
