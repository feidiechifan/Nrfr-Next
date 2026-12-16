package com.github.nrfr.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.github.nrfr.R
import com.github.nrfr.data.Startup
import com.github.nrfr.data.StartupPreferences
import com.github.nrfr.ui.Language
import com.github.nrfr.ui.theme.*
import android.os.Build
import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.luminance

@Composable
fun SettingsScreen(language: Language, onLanguage: (Language) -> Unit, onStyle: (Boolean) -> Unit,
                   appearance: Appearance, update: (Appearance) -> Unit,
                   onAbout: () -> Unit, onBack: () -> Unit) {
    Page(stringResource(R.string.settings), back = onBack) {
        Heading(stringResource(R.string.style))
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(false, true).forEach { xiaomi ->
                val checked = xiaomi == miui
                val shape = RoundedCornerShape(if (miui) 18.dp else 26.dp)
                Column(Modifier.weight(1f).fillMaxHeight().clip(shape).background(colors.surface)
                    .border(if (checked) 2.dp else 1.dp, if (checked) colors.primary else colors.surfaceVariant, shape)
                    .clickable { onStyle(xiaomi) }.semantics { selected = checked }.padding(12.dp)) {
                    PreviewStyle(xiaomi)
                    Row(Modifier.padding(top = 8.dp).heightIn(min = 34.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (xiaomi) "Miuix" else "Material 3 Expressive", Modifier.weight(1f),
                            fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium)
                        Box(Modifier.size(18.dp)) {
                            if (checked) Icon(Icons.Default.Check, null, tint = colors.primary)
                        }
                    }
                }
            }
        }
        AppearanceControls(appearance, update)
        Personal(appearance, update)
        Heading(stringResource(R.string.startup_behavior))
        val context = LocalContext.current
        val startup = remember { StartupPreferences(context.applicationContext) }
        var selected by remember { mutableStateOf(startup.mode) }
        Group {
            Startup.entries.forEach { option ->
                Item(stringResource(option.label), stringResource(option.hint), selected = selected == option) {
                    startup.mode = option
                    selected = option
                }
            }
        }
        Heading(stringResource(R.string.language))
        Group {
            Language.entries.forEach { choice ->
                Item(choice.nativeName.ifEmpty { stringResource(R.string.follow) },
                    selected = choice == language) { onLanguage(choice) }
            }
        }
        Spacer(Modifier.height(12.dp))
        val updates = LocalUpdates.current
        Group {
            Row(Modifier.fillMaxWidth().background(if (miui) colors.surface else colors.surfaceVariant)
                .toggleable(updates.automatic, role = Role.Switch) { updates.automatic = it }
                .padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(stringResource(R.string.auto_updates), color = colors.onSurface)
                    Text(stringResource(R.string.auto_updates_hint), style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant)
                }
                Switch(updates.automatic, onCheckedChange = null)
            }
            Box {
                Item(stringResource(if (updates.available) R.string.new_release else R.string.check_updates),
                    "v" + com.github.nrfr.BuildConfig.VERSION_NAME, icon = Icons.Default.Refresh) {
                    updates.check(true)
                }
                if (updates.available) Box(Modifier.padding(9.dp).align(Alignment.TopEnd)
                    .size(9.dp).background(androidx.compose.ui.graphics.Color(0xFFE53935), androidx.compose.foundation.shape.CircleShape))
            }
        }
        Spacer(Modifier.height(10.dp))
        Group { Item(stringResource(R.string.about), icon = Icons.Default.Info, onClick = onAbout) }
    }
}

@Composable
private fun PreviewStyle(xiaomi: Boolean) {
    val dark = LocalDark.current
    val accent = colors.primary
    Column(Modifier.fillMaxWidth().height(74.dp).clip(RoundedCornerShape(13.dp))
        .background(if (dark) Color(0xFF101414) else if (xiaomi) Color(0xFFEDEEF2) else colors.background).padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween) {
        Box(Modifier.fillMaxWidth(if (xiaomi) .55f else .35f).height(if (xiaomi) 8.dp else 5.dp)
            .background(if (dark) Color.White else Color(0xFF465454), CircleShape))
        Row(Modifier.fillMaxWidth().height(24.dp)
            .background(if (xiaomi) colors.surface else colors.primaryContainer,
                RoundedCornerShape(if (xiaomi) 8.dp else 16.dp)).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (!xiaomi) Box(Modifier.size(18.dp).background(accent, CircleShape))
            Column(Modifier.padding(horizontal = 6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(2) { Box(Modifier.fillMaxWidth(if (it == 0) .7f else .5f).height(4.dp)
                    .background(accent.copy(alpha = .55f), CircleShape)) }
            }
        }
        Box(Modifier.fillMaxWidth(if (xiaomi) 1f else .6f).height(14.dp).align(Alignment.End)
            .background(accent, if (xiaomi) RoundedCornerShape(4.dp) else CircleShape))
    }
}

@Composable
private fun ModePreviews(selectedMode: Display, select: (Display) -> Unit) {
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val columns = if (config.screenWidthDp / config.fontScale < 345) 2 else 4
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)) {
        Display.entries.chunked(columns).forEach { modes ->
            Row(Modifier.fillMaxWidth()) {
                modes.forEach { mode ->
                    val active = selectedMode == mode
                    val shape = RoundedCornerShape(10.dp)
                    val light = Color(0xFFEAF0F6)
                    val night = Color(0xFF344052)
                    Column(Modifier.weight(1f).clip(shape).selectableChoice(active) { select(mode) }
                        .padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(44.dp, 56.dp)
                            .then(if (active) Modifier.border(2.dp, colors.primary, shape) else Modifier)
                            .padding(4.dp).clip(RoundedCornerShape(7.dp))) {
                            Row(Modifier.fillMaxSize()) {
                                val halves = when (mode) {
                                    Display.System -> listOf(light, night)
                                    Display.Light -> listOf(light)
                                    Display.Dark -> listOf(night)
                                    Display.Black -> listOf(Color.Black)
                                }
                                halves.forEach { tone ->
                                    Box(Modifier.weight(1f).fillMaxHeight().background(tone))
                                }
                            }
                            Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                val ink = if (mode == Display.Light || mode == Display.System) night else Color.White
                                Box(Modifier.size(10.dp, 3.dp).background(ink, CircleShape))
                                repeat(2) {
                                    Box(Modifier.fillMaxWidth().height(6.dp).background(
                                        if (mode == Display.Light) Color.White else Color.White.copy(alpha = .55f), CircleShape))
                                }
                            }
                            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)
                                .size(20.dp, 5.dp).background(if (mode == Display.Light) Color(0xFF506A84) else Color.White, CircleShape))
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(if (mode == Display.Black) "AMOLED" else stringResource(mode.label),
                            color = if (active) colors.primary else colors.onSurfaceVariant,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            fontSize = 12.sp, lineHeight = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppearanceControls(value: Appearance, update: (Appearance) -> Unit) {
    Heading(stringResource(R.string.appearance))
    Group {
        if (miui) {
            ModePreviews(value.display) { update(value.copy(display = it)) }
        } else {
            Options(Display.entries.map { stringResource(it.label) }, value.display.ordinal, 2) {
                update(value.copy(display = Display.entries[it]))
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Group {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.accent), Modifier.weight(1f), fontWeight = FontWeight.Medium)
            Text(stringResource(if (value.dynamic) R.string.monet else value.accent.label),
                color = colors.primary, style = MaterialTheme.typography.labelLarge)
        }
        val count = if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 350) 5 else 4
        Accent.entries.chunked(count).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                row.forEach { a ->
                    val color = if (LocalDark.current) a.dark else a.light
                    val chosen = !value.dynamic && value.accent == a
                    val name = stringResource(a.label)
                    Box(Modifier.weight(1f).height(48.dp).selectableChoice(chosen) {
                        update(value.copy(accent = a, dynamic = false))
                    }.semantics { contentDescription = name }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(38.dp)
                            .then(if (chosen) Modifier.border(2.dp, color, CircleShape) else Modifier)
                            .padding(5.dp).background(color, CircleShape),
                            contentAlignment = Alignment.Center) {
                            if (chosen) Icon(Icons.Default.Check, null, Modifier.size(18.dp), tint = if (color.luminance() > .4f) Color.Black else Color.White)
                        }
                    }
                }
                if (row.size < count) Spacer(Modifier.weight((count - row.size).toFloat()))
            }
        }
        if (miui) Divider(Modifier.padding(horizontal = 18.dp, vertical = 4.dp), color = colors.surfaceVariant)
        val enabled = Build.VERSION.SDK_INT >= 31
        Row(Modifier.fillMaxWidth().background(if (miui) colors.surface else colors.surfaceVariant)
            .clickable(enabled = enabled) { update(value.copy(dynamic = !value.dynamic)) }
            .padding(horizontal = 18.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.monet))
                if (!enabled) Text(stringResource(R.string.monet_min), style = MaterialTheme.typography.bodySmall)
            }
            Switch(value.dynamic, { update(value.copy(dynamic = it)) }, enabled = enabled)
        }
    }
}

private fun Modifier.selectableChoice(checked: Boolean, action: () -> Unit) =
    clickable(role = Role.RadioButton, onClick = action).semantics { selected = checked }

@Composable
private fun Options(labels: List<String>, index: Int, columns: Int, choose: (Int) -> Unit) {
    labels.indices.toList().chunked(columns).forEach { group ->
        Row(Modifier.fillMaxWidth().padding(horizontal = if (miui) 18.dp else 2.dp,
            vertical = if (miui) 6.dp else 2.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            group.forEach { i ->
                val active = index == i
                Box(Modifier.weight(1f).clip(if (miui) RoundedCornerShape(10.dp) else RoundedCornerShape(24.dp))
                    .background(if (active) colors.primary else colors.surfaceVariant)
                    .selectableChoice(active) { choose(i) }.heightIn(min = 48.dp).padding(5.dp),
                    contentAlignment = Alignment.Center) {
                    Text(labels[i], color = if (active) colors.onPrimary else colors.onSurface,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun Personal(value: Appearance, update: (Appearance) -> Unit) {
    val context = LocalContext.current
    val pm = context.packageManager
    val aliases = remember { listOf("ClassicIcon", "NextIcon").map { ComponentName(context.packageName, "com.github.nrfr.$it") } }
    var icon by remember { mutableIntStateOf(if (pm.getComponentEnabledSetting(aliases.first()) ==
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED) 0 else 1) }
    val labelPadding = if (miui) Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp)
        else Modifier.padding(start = 12.dp, top = 10.dp)
    Heading(stringResource(R.string.personal))
    Group {
        Text(stringResource(R.string.launcher), labelPadding)
        Options(listOf("NRFR", stringResource(R.string.art)), icon, 2) { next ->
            if (icon != next) runCatching {
                // Enable first on older devices so a launcher entry always exists.
                val changes = listOf(aliases[next] to PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    aliases[icon] to PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
                if (Build.VERSION.SDK_INT >= 33) {
                    pm.setComponentEnabledSettings(changes.map { (component, state) ->
                        PackageManager.ComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
                    })
                } else changes.forEach { (component, state) ->
                    pm.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
                }
                icon = next
            }.onFailure { android.widget.Toast.makeText(context, R.string.icon_fail, android.widget.Toast.LENGTH_SHORT).show() }
        }
        Text(stringResource(R.string.badge), labelPadding)
        Options(listOf("SIM", stringResource(R.string.art), stringResource(R.string.plain)), value.badge, 3) {
            update(value.copy(badge = it))
        }
        Text(stringResource(R.string.home_art), labelPadding)
        if (miui) {
            Options(listOf(stringResource(R.string.art_color), stringResource(R.string.art_pastel)),
                if (value.pastel) 1 else 0, 2) { update(value.copy(pastel = it == 1)) }
        } else {
            Options(listOf(stringResource(R.string.art_line), stringResource(R.string.art_geo)),
                if (value.geometry) 1 else 0, 2) { update(value.copy(geometry = it == 1)) }
        }
        Spacer(Modifier.height(if (miui) 8.dp else 6.dp))
    }
}
