package com.github.nrfr.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.github.nrfr.R
import com.github.nrfr.data.StartupPreferences
import com.github.nrfr.ui.theme.LocalAppearance
import androidx.compose.ui.res.painterResource
import com.github.nrfr.data.Profile
import com.github.nrfr.data.Profiles
import com.github.nrfr.data.PresetCarriers
import com.github.nrfr.manager.CarrierConfigManager
import com.github.nrfr.manager.PermissionMode
import com.github.nrfr.model.SimCardInfo
import kotlinx.coroutines.*
import java.util.Locale

@Composable
fun MainScreen(mode: PermissionMode, onMode: (PermissionMode) -> Unit, settings: () -> Unit, visible: Boolean) {
    val context = LocalContext.current
    var subId by rememberSaveable { mutableStateOf<Int?>(null) }
    var draft by remember { mutableStateOf(Profile("", "")) }
    var resetFields by remember { mutableIntStateOf(0) }
    fun clearDraft() {
        draft = Profile("", "")
        resetFields++
    }
    LaunchedEffect(visible, subId) { clearDraft() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) clearDraft()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val app = context.applicationContext
    val manager = remember(app, mode) { CarrierConfigManager(app, mode) }
    val scope = rememberCoroutineScope()
    var simCards by remember { mutableStateOf(emptyList<SimCardInfo>()) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<Int?>(null) }
    var failure by remember { mutableStateOf<Int?>(null) }

    val startup = remember(app) { StartupPreferences(app) }
    var initial by rememberSaveable { mutableStateOf(true) }
    var fallback by remember { mutableStateOf<Int?>(null) }
    var choosing by remember { mutableStateOf(false) }
    val profiles = remember(app) { Profiles(app) }
    fun refresh(target: SimCardInfo? = null, requested: Profile? = null,
                openPicker: Boolean = false, pick: SimCardInfo? = null) {
        if (busy) return
        busy = true
        fallback = null
        failure = null
        notice = null
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    if (target == null) return@withContext manager.getSimCards()
                    fun selected(cards: List<SimCardInfo>) = cards.find {
                        it.slot == target.slot && it.subId == target.subId
                    }
                    val before = selected(manager.getSimCards()) ?: return@withContext null
                    if (requested == null) manager.resetCarrierConfig(target.subId)
                    else manager.setCarrierConfig(target.subId, requested.country, requested.carrier)
                    // The telephony service applies changes asynchronously. Retry reads only.
                    repeat(4) { attempt ->
                        delay(350)
                        val cards = manager.getSimCards()
                        val observed = selected(cards) ?: return@withContext null
                        if (requested == null) {
                            // A reset has no known target values. Allow the service to drop stale overrides.
                            if (observed.currentConfig != before.currentConfig || attempt == 3) return@withContext cards
                        } else if (requested.matches(observed)) return@withContext cards
                    }
                    null
                }
                if (result == null) {
                    failure = R.string.unconfirmed
                    return@launch
                }
                simCards = result
                if (result.none { it.subId == subId }) subId = null
                if (result.isEmpty()) initial = true
                if (initial && result.isNotEmpty()) {
                    val modeAtLaunch = startup.mode
                    val last = startup.last
                    val selected = modeAtLaunch.resolve(result, last)
                    subId = selected?.subId
                    if (selected != null && modeAtLaunch.preferred(last)?.let { it != selected.slot } == true) {
                        fallback = selected.slot
                    }
                    initial = false
                }
                if (openPicker && result.isNotEmpty()) choosing = true
                if (pick != null && result.isNotEmpty()) {
                    val selected = result.find { it.slot == pick.slot && it.subId == pick.subId }
                    if (selected == null) {
                        subId = null
                        notice = R.string.slot_missing
                    } else {
                        subId = selected.subId
                        startup.last = selected.slot
                    }
                }
                if (target != null) {
                    startup.last = target.slot
                    clearDraft()
                    if (requested != null) {
                        profiles.record(target.slot, Profile.from(result.first { it.subId == target.subId }))
                        notice = R.string.verified
                    } else {
                        notice = R.string.reset_submitted
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (e !is Exception && e !is LinkageError) throw e
                failure = errorMessage(e, mode)
            } finally {
                busy = false
            }
        }
    }
    // Check live slot IDs without spawning su twice for every picker interaction.
    fun choose(pick: SimCardInfo? = null) {
        if (busy) return
        scope.launch {
            val unchanged = withContext(Dispatchers.IO) {
                try { manager.sameSubscriptions(simCards) }
                catch (_: Exception) { false }
                catch (_: LinkageError) { false }
            }
            if (busy) return@launch
            if (!unchanged) refresh(openPicker = pick == null, pick = pick)
            else if (pick == null) choosing = true
            else {
                subId = pick.subId
                startup.last = pick.slot
                fallback = null
                notice = null
                failure = null
            }
        }
    }
    LaunchedEffect(manager) { refresh() }

    if (!visible) return
    val card = simCards.find { it.subId == subId }
    Page(stringResource(R.string.app_name), home = true, settings = if (busy) null else settings, actions = {
        var expanded by remember { mutableStateOf(false) }
        Box {
            TextButton(onClick = { expanded = true }, enabled = !busy,
                colors = ButtonDefaults.textButtonColors(containerColor = colors.surface)) {
                if (LocalConfiguration.current.screenWidthDp / LocalConfiguration.current.fontScale > 350)
                    Icon(Icons.Default.Lock, stringResource(R.string.permission), Modifier.size(16.dp))
                Text(mode.name, Modifier.padding(start = 6.dp))
                Icon(Icons.Default.ArrowDropDown, null)
            }
            DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                listOf(PermissionMode.Root, PermissionMode.Shizuku).forEach { option ->
                    DropdownMenuItem(text = { Text(option.name) }, onClick = {
                        expanded = false
                        if (mode != option) onMode(option)
                    })
                }
            }
        }
    }, footer = {
        if (simCards.isNotEmpty()) {
            Action(stringResource(R.string.reset), Modifier.weight(1f).fillMaxHeight(), !busy && card != null, secondary = true) {
                if (card != null) refresh(card)
            }
            Action(stringResource(R.string.save), Modifier.weight(if (miui) 1f else 1.35f).fillMaxHeight(),
                !busy && card != null && draft.valid) {
                if (card != null) refresh(card, draft)
            }
        }
    }) {
        if (busy) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(stringResource(if (simCards.isEmpty()) R.string.loading else R.string.applying), Modifier.padding(vertical = 18.dp))
            if (simCards.isEmpty()) return@Page
        }
        if (failure != null || simCards.isEmpty()) {
            Surface(shape = RoundedCornerShape(if (miui) 20.dp else 28.dp), color = colors.surface.homeSurface()) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.Lock, null, tint = colors.primary)
                    Text(mode.name, style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(failure ?: R.string.no_sim), color = colors.onSurface)
                }
            }
            Spacer(Modifier.height(16.dp))
            Action(stringResource(R.string.retry), Modifier.fillMaxWidth()) { refresh() }
            if (simCards.isEmpty()) {
                if (mode == PermissionMode.Root && failure != null) {
                    TextButton({ onMode(PermissionMode.Shizuku) }, Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.compat))
                    }
                }
                return@Page
            }
        }
        SimPanel(card, simCards, !busy, choosing,
            open = { choose() }, dismiss = { choosing = false },
            select = { choose(it) })
        fallback?.let {
            Text(stringResource(R.string.slot_fallback, it), Modifier.padding(10.dp),
                color = colors.primary, style = MaterialTheme.typography.bodyMedium)
        }
        notice?.let { message ->
            Text(stringResource(message), Modifier.padding(start = 10.dp, end = 10.dp, top = 14.dp),
                color = colors.primary, style = MaterialTheme.typography.bodyMedium)
        }
        if (card != null) {
            Favorites(profiles, card, busy) { refresh(card, it) }
        }
        if (busy) return@Page
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Heading(stringResource(R.string.overrides))
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { clearDraft() }) { Text(stringResource(R.string.clear_input)) }
        }
        key(subId, resetFields) {
            ProfileFields(draft, allowCustom = true) {
                draft = it
                notice = null
            }
        }
        Text(stringResource(R.string.hint), Modifier.background(colors.background.copy(alpha = .48f), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun SimPanel(card: SimCardInfo?, cards: List<SimCardInfo>, enabled: Boolean,
                     expanded: Boolean, open: () -> Unit, dismiss: () -> Unit, select: (SimCardInfo) -> Unit) {
    val country = card?.currentConfig?.get("国家码")?.uppercase()
    val carrier = card?.currentConfig?.get("运营商名称")
    val title = card?.let { "SIM ${it.slot}  ·  ${it.carrierName}" } ?: stringResource(R.string.select_sim)
    val ink = colors.onPrimaryContainer
    val prefs = LocalAppearance.current
    val status = stringResource(if (card == null) R.string.no_selection else R.string.no_override)
    BoxWithConstraints {
        Column(Modifier.fillMaxWidth().animateContentSize().clip(RoundedCornerShape(if (miui) 20.dp else 34.dp))
            .background(colors.primaryContainer.homeSurface())
            .clickable(enabled = enabled) { if (expanded) dismiss() else open() }
            .padding(horizontal = if (miui) 15.dp else 20.dp, vertical = if (miui) 14.dp else 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = ink,
                    fontSize = if (miui) 15.sp else 17.sp)
                Icon(if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, null, tint = ink)
            }
            Spacer(Modifier.height(12.dp))
            val wide = this@BoxWithConstraints.maxWidth > 275.dp && LocalConfiguration.current.fontScale < 1.5f
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (miui && country != null && wide) {
                    Text(country, color = colors.primary, fontSize = 36.sp,
                        lineHeight = 40.sp, fontWeight = FontWeight.Bold)
                    Box(Modifier.width(1.dp).height(32.dp).background(ink.copy(alpha = .18f)))
                }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.current), color = ink.copy(alpha = .78f),
                        style = MaterialTheme.typography.labelMedium)
                    if (country != null && (!miui || !wide)) Text(country, color = if (miui) ink else colors.primary,
                        fontSize = 46.sp, lineHeight = 48.sp,
                        fontWeight = FontWeight.Bold)
                    if (carrier != null || country == null) Text(carrier ?: status, color = ink,
                        style = MaterialTheme.typography.bodyLarge)
                }
                val size = if (miui) 52.dp else 68.dp
                if (wide) when (prefs.badge) {
                    1 -> Image(painterResource(R.drawable.next_art), null, Modifier.size(size).clip(
                        if (miui) RoundedCornerShape(14.dp) else CircleShape))
                    2 -> Icon(Icons.Default.Place, null, Modifier.size(size * .7f), tint = colors.primary)
                    else -> SimBadge(size)
                }
            }
        }
        DropdownMenu(expanded, dismiss, Modifier.width(maxWidth)) {
            cards.forEach { sim ->
                DropdownMenuItem(text = {
                    Column(Modifier.padding(vertical = 6.dp)) {
                        Text("SIM ${sim.slot}  ·  ${sim.carrierName}", fontWeight = FontWeight.Medium)
                        val summary = listOfNotNull(sim.currentConfig["国家码"]?.uppercase(),
                            sim.currentConfig["运营商名称"]).joinToString(" · ")
                        Text(summary.ifEmpty { stringResource(R.string.no_override) },
                            fontSize = 14.sp, color = colors.onSurfaceVariant)
                    }
                }, trailingIcon = {
                    if (sim.subId == card?.subId) Icon(Icons.Default.Check, null, tint = colors.primary)
                }, onClick = { dismiss(); select(sim) })
            }
        }
    }
}

@Composable
private fun SimBadge(size: Dp) {
    val blue = miui
    val primary = colors.primary
    val chip = colors.onPrimary
    Box(Modifier.size(size)
        .background(if (blue) colors.primaryContainer else colors.onPrimaryContainer.copy(alpha = .10f),
            if (blue) RoundedCornerShape(12.dp) else CircleShape), contentAlignment = Alignment.Center) {
        Box(Modifier.rotate(if (blue) 0f else 12f)
            .size(size * .45f, size * .60f)
            .clip(CutCornerShape(0, 32, 0, 0))
            .background(primary, RoundedCornerShape(if (blue) 3.dp else 6.dp)), contentAlignment = Alignment.BottomCenter) {
            Column(Modifier.fillMaxWidth(.65f).fillMaxHeight(.63f).padding(bottom = size * .1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)) {
                repeat(3) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        repeat(2) { Box(Modifier.weight(1f).fillMaxHeight().background(chip, RoundedCornerShape(1.dp))) }
                    }
                }
            }
        }
    }
}

private fun errorMessage(e: Throwable, mode: PermissionMode): Int {
    val detail = e.message.orEmpty()
    return when {
        e is LinkageError || "NoSuchMethod" in detail || "AbstractMethodError" in detail || "NoSuchField" in detail -> R.string.unsupported
        e is java.util.concurrent.TimeoutException || "超时" in detail -> R.string.timeout
        "服务不可用" in detail -> R.string.unavailable
        "无法读取" in detail -> R.string.cannot_read
        "请填写" in detail -> R.string.invalid
        "cannot be invoked by shell" in detail -> R.string.shell_denied
        e is SecurityException || detail.startsWith("SecurityException:") -> R.string.service_denied
        mode == PermissionMode.Shizuku -> R.string.shizuku_error
        e is java.io.IOException || "su" in detail || "Root 响应" in detail -> R.string.root_error
        else -> R.string.operation_error
    }
}

internal fun localizedCarrier(context: android.content.Context, item: PresetCarriers.CarrierPreset, locale: Locale): String {
    if (item.region.isEmpty()) return context.getString(R.string.custom)
    if (locale.language != "zh") return if (item.name.any { it.code > 127 }) item.displayName else item.name
    if (locale.script != "Hant") return item.name
    return when (item.name) {
        "中国移动" -> "中國移動"
        "中国联通" -> "中國聯通"
        "中国电信" -> "中國電信"
        "中国移动香港" -> "中國移動香港"
        "香港电讯" -> "香港電訊"
        "澳门电讯" -> "澳門電訊"
        "3澳门" -> "3澳門"
        "中华电信" -> "中華電信"
        "台湾大哥大" -> "台灣大哥大"
        "远传电信" -> "遠傳電信"
        else -> item.name
    }
}
