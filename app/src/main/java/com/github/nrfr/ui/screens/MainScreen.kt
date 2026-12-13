package com.github.nrfr.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.github.nrfr.R
import com.github.nrfr.data.CountryPresets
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
    var selectedCountryCode by rememberSaveable { mutableStateOf("") }
    var customCountryCode by rememberSaveable { mutableStateOf("") }
    var isCustomCountryCode by rememberSaveable { mutableStateOf(false) }
    var carrierIndex by rememberSaveable { mutableStateOf(-1) }
    val selectedCarrier = PresetCarriers.presets.getOrNull(carrierIndex)
    var customCarrierName by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val app = context.applicationContext
    val manager = remember(app, mode) { CarrierConfigManager(app, mode) }
    val scope = rememberCoroutineScope()
    var simCards by remember { mutableStateOf(emptyList<SimCardInfo>()) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<Int?>(null) }
    var failure by remember { mutableStateOf<Int?>(null) }

    val profiles = remember(app) { Profiles(app) }
    fun refresh(target: SimCardInfo? = null, requested: Profile? = null) {
        if (busy) return
        busy = true
        failure = null
        notice = null
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    if (target == null) return@withContext manager.getSimCards()
                    fun selected(cards: List<SimCardInfo>) = cards.find {
                        it.slot == target.slot && it.subId == target.subId
                    }
                    if (selected(manager.getSimCards()) == null) return@withContext null
                    if (requested == null) manager.resetCarrierConfig(target.subId)
                    else manager.setCarrierConfig(target.subId, requested.country, requested.carrier)
                    // The telephony service applies changes asynchronously. Retry reads only.
                    repeat(4) {
                        delay(350)
                        val cards = manager.getSimCards()
                        val observed = selected(cards) ?: return@withContext null
                        if (requested == null || requested.matches(observed)) return@withContext cards
                    }
                    null
                }
                if (result == null) {
                    failure = R.string.unconfirmed
                    return@launch
                }
                simCards = result
                if (simCards.none { it.subId == subId }) subId = null
                if (target != null) {
                    if (requested != null) {
                        profiles.record(target.slot, requested)
                        notice = R.string.verified
                    } else {
                        selectedCountryCode = ""
                        isCustomCountryCode = false
                        customCountryCode = ""
                        carrierIndex = -1
                        customCarrierName = ""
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
    LaunchedEffect(manager) { refresh() }

    if (!visible) return
    val card = simCards.find { it.subId == subId }
    val country = selectedCountryCode.takeIf { it.length == 2 }
    val carrier = if (selectedCarrier?.region == "") customCarrierName.takeIf { it.isNotBlank() }
        else selectedCarrier?.displayName
    val locale = LocalConfiguration.current.locales[0]
    fun region(code: String) = Locale("", code).getDisplayCountry(locale)
    fun carrierLabel(item: PresetCarriers.CarrierPreset): String =
        localizedCarrier(context, item, locale)

    Page(stringResource(R.string.app_name), settings = if (busy) null else settings, actions = {
        var expanded by remember { mutableStateOf(false) }
        Box {
            TextButton(onClick = { expanded = true }, enabled = !busy,
                colors = ButtonDefaults.textButtonColors(containerColor = colors.surface)) {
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
        if (!busy && simCards.isNotEmpty()) {
            Action(stringResource(R.string.reset), Modifier.weight(1f).fillMaxHeight(), card != null, secondary = true) {
                if (card != null) refresh(card)
            }
            Action(stringResource(R.string.save), Modifier.weight(if (miui) 1f else 1.35f).fillMaxHeight(),
                card != null && (country != null || carrier != null)) {
                if (card != null) refresh(card, Profile(country.orEmpty(), carrier.orEmpty()))
            }
        }
    }) {
        if (busy) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(stringResource(if (simCards.isEmpty()) R.string.loading else R.string.applying), Modifier.padding(vertical = 18.dp))
            if (simCards.isEmpty()) return@Page
        }
        if (failure != null || simCards.isEmpty()) {
            Surface(shape = RoundedCornerShape(if (miui) 20.dp else 28.dp), color = colors.surface) {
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
        SimPanel(card, simCards, !busy) { subId = it.subId; notice = null; failure = null }
        notice?.let { message ->
            Text(stringResource(message), Modifier.padding(start = 10.dp, end = 10.dp, top = 14.dp),
                color = colors.primary, style = MaterialTheme.typography.bodyMedium)
        }
        if (card != null) {
            Favorites(profiles, card, Profile(selectedCountryCode, carrier.orEmpty()), busy) { refresh(card, it) }
        }
        if (busy) return@Page
        Heading(stringResource(R.string.overrides))
        Group {
            Picker(stringResource(R.string.country), when {
                isCustomCountryCode -> stringResource(R.string.custom)
                country != null -> "${region(country)} ($country)"
                else -> stringResource(R.string.pick_country)
            }, Icons.Default.Place) { close ->
                DropdownMenuItem(text = { Text(stringResource(R.string.custom_country)) }, onClick = {
                    isCustomCountryCode = true
                    selectedCountryCode = customCountryCode
                    close()
                })
                CountryPresets.countries.forEach { item ->
                    DropdownMenuItem(text = { Text("${region(item.code)} (${item.code})") }, onClick = {
                        selectedCountryCode = item.code
                        isCustomCountryCode = false
                        close()
                    })
                }
            }
            if (isCustomCountryCode) {
                OutlinedTextField(customCountryCode, {
                    if (it.length <= 2 && it.all { c -> c in 'a'..'z' || c in 'A'..'Z' }) {
                        customCountryCode = it.uppercase()
                        selectedCountryCode = customCountryCode
                    }
                }, Modifier.fillMaxWidth().padding(12.dp), singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    label = { Text(stringResource(R.string.custom_country)) }, placeholder = { Text("JP") })
            }
            Picker(stringResource(R.string.carrier), selectedCarrier?.let(::carrierLabel)
                ?: stringResource(R.string.pick_carrier), Icons.Default.Phone) { close ->
                val choices = PresetCarriers.presets
                fun choose(index: Int) {
                    carrierIndex = index
                    customCarrierName = choices[index].displayName
                    close()
                }
                val custom = choices.indexOfFirst { it.region.isEmpty() }
                DropdownMenuItem(text = { Text(stringResource(R.string.custom_carrier)) }, onClick = { choose(custom) })
                choices.forEachIndexed { index, preset ->
                    if (index != custom) {
                        if (choices.getOrNull(index - 1)?.region != preset.region) {
                            Text(region(preset.region), Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                color = colors.primary, fontWeight = FontWeight.Bold)
                        }
                        DropdownMenuItem(text = { Text(carrierLabel(preset)) }, onClick = { choose(index) })
                    }
                }
            }
            if (selectedCarrier?.region == "") {
                OutlinedTextField(customCarrierName, { customCarrierName = it },
                    Modifier.fillMaxWidth().padding(12.dp), singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    label = { Text(stringResource(R.string.custom_carrier)) })
            }
        }
        Text(stringResource(R.string.hint), Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Picker(label: String, value: String, icon: ImageVector,
                   options: @Composable ColumnScope.(() -> Unit) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded, { expanded = it }) {
        Box(Modifier.menuAnchor()) {
            Item(label, value, icon = icon, expanded = expanded)
        }
        DropdownMenu(expanded, { expanded = false }, Modifier.exposedDropdownSize()) {
            options { expanded = false }
        }
    }
}

@Composable
private fun SimPanel(card: SimCardInfo?, cards: List<SimCardInfo>, enabled: Boolean, select: (SimCardInfo) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val country = card?.currentConfig?.get("国家码")?.uppercase()
    val carrier = card?.currentConfig?.get("运营商名称")
    val title = card?.let { "SIM ${it.slot}  ·  ${it.carrierName}" } ?: stringResource(R.string.select_sim)
    val ink = colors.onSurface
    BoxWithConstraints {
        Column(Modifier.fillMaxWidth().animateContentSize().clip(RoundedCornerShape(if (miui) 20.dp else 34.dp))
            .background(colors.surface)
            .clickable(enabled = enabled) { expanded = !expanded }.padding(if (miui) 20.dp else 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (miui) {
                    SimBadge()
                    Spacer(Modifier.width(14.dp))
                }
                Text(title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = ink, fontSize = 18.sp)
                Icon(if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, null, tint = ink)
            }
            if (miui) Divider(Modifier.padding(vertical = 16.dp), color = colors.surfaceVariant)
            else Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(stringResource(R.string.current), color = ink.copy(alpha = .78f), fontSize = 14.sp)
                    if (card == null || card.currentConfig.isEmpty()) {
                        Text(stringResource(if (card == null) R.string.no_selection else R.string.no_override),
                            color = ink, fontSize = if (miui) 16.sp else 21.sp, fontWeight = FontWeight.Medium)
                    }
                    if (country != null) Text(country, color = colors.primary,
                        fontSize = if (miui) 26.sp else 46.sp, lineHeight = if (miui) 30.sp else 48.sp,
                        fontWeight = FontWeight.Bold)
                    if (carrier != null) Text(carrier, color = ink, fontSize = 16.sp)
                }
                if (!miui && this@BoxWithConstraints.maxWidth > 300.dp && LocalConfiguration.current.fontScale < 1.4f) SimBadge()
            }
        }
        DropdownMenu(expanded, { expanded = false }, Modifier.width(maxWidth)) {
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
                }, onClick = { select(sim); expanded = false })
            }
        }
    }
}

@Composable
private fun SimBadge() {
    val blue = miui
    val primary = colors.primary
    val chip = colors.onPrimary
    Box(Modifier.size(if (blue) 40.dp else 82.dp)
        .background(if (blue) colors.primaryContainer else colors.onPrimaryContainer.copy(alpha = .10f),
            if (blue) RoundedCornerShape(12.dp) else CircleShape), contentAlignment = Alignment.Center) {
        Box(Modifier.rotate(if (blue) 0f else 12f)
            .size(if (blue) 18.dp else 36.dp, if (blue) 24.dp else 46.dp)
            .clip(CutCornerShape(0, 32, 0, 0))
            .background(primary, RoundedCornerShape(if (blue) 3.dp else 6.dp)), contentAlignment = Alignment.BottomCenter) {
            Column(Modifier.fillMaxWidth(.65f).fillMaxHeight(.63f).padding(bottom = if (blue) 4.dp else 8.dp),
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

private fun localizedCarrier(context: android.content.Context, item: PresetCarriers.CarrierPreset, locale: Locale): String {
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
