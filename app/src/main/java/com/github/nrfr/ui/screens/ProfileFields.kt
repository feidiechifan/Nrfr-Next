package com.github.nrfr.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.nrfr.R
import com.github.nrfr.data.CountryPresets
import com.github.nrfr.data.PresetCarriers
import com.github.nrfr.data.Profile
import java.util.Locale

private enum class Field { Country, Carrier }
private data class Choice(val value: String, val label: String, val keywords: String = "")

@Composable
internal fun ProfileFields(value: Profile, original: Profile? = null, allowCustom: Boolean = false,
                           change: (Profile) -> Unit) {
    var field by remember { mutableStateOf<Field?>(null) }
    var customCode by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    fun country(code: String) = Locale("", code).getDisplayCountry(locale).let {
        if (it.isBlank() || it == code) code else "$it ($code)"
    }
    val carrier = PresetCarriers.presets.firstOrNull {
        it.displayName == value.carrier && it.region.isNotEmpty() && (value.country.isEmpty() || value.country == it.region)
    }
    val countryLabel = stringResource(R.string.country)
    val carrierLabel = stringResource(R.string.carrier)
    Group(home = allowCustom) {
        Item(countryLabel, when {
            customCode -> stringResource(R.string.custom)
            value.country.isEmpty() -> stringResource(R.string.pick_country)
            else -> country(value.country)
        }, home = allowCustom, icon = Icons.Default.Place, expanded = field == Field.Country) { field = Field.Country }
        if (customCode) OutlinedTextField(value.country, {
            if (it.matches(Regex("[a-zA-Z]{0,2}"))) {
                val code = it.uppercase()
                change(if (code.length == 2) PresetCarriers.changeCountry(value, code) else value.copy(country = code))
            }
        }, Modifier.fillMaxWidth().padding(12.dp), singleLine = true,
            label = { Text(stringResource(R.string.custom_country)) })
        Item(carrierLabel, when {
            customName -> stringResource(R.string.custom)
            carrier != null -> localizedCarrier(context, carrier, locale)
            else -> value.carrier.ifEmpty { stringResource(R.string.pick_carrier) }
        }, home = allowCustom, icon = Icons.Default.Phone, expanded = field == Field.Carrier) { field = Field.Carrier }
        if (customName) OutlinedTextField(value.carrier, { change(value.copy(carrier = it)) },
            Modifier.fillMaxWidth().padding(12.dp), singleLine = true,
            label = { Text(stringResource(R.string.custom_carrier)) })
    }
    val active = field ?: return
    val isCountry = active == Field.Country
    var query by remember(active) { mutableStateOf("") }
    val options = remember(active, value.country, original, locale) {
        val choices = if (isCountry) {
            CountryPresets.countries.map { Choice(it.code, country(it.code), it.name) }
        } else {
            PresetCarriers.forCountry(value.country).map {
                Choice(it.displayName, localizedCarrier(context, it, locale) + " · " + it.region,
                    it.name + " " + it.displayName + " " + country(it.region))
            }
        }
        // Keep an existing special combination selectable without making it a global preset.
        val extra = if (isCountry) original?.country else original?.takeIf { it.country == value.country }?.carrier
        if (!extra.isNullOrBlank() && choices.none { it.value == extra }) listOf(Choice(extra, extra)) + choices
        else choices
    }
    val matches = options.filter {
        (it.label + " " + it.value + " " + it.keywords).contains(query.trim(), ignoreCase = true)
    }
    AlertDialog(onDismissRequest = { field = null },
        title = { Text(if (isCountry) countryLabel else carrierLabel) },
        text = {
            Column {
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(stringResource(R.string.search_options)) })
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 310.dp)) {
                    if (allowCustom && query.isBlank()) item {
                        TextButton(onClick = {
                            if (isCountry) {
                                customCode = true
                                change(value.copy(country = ""))
                            } else {
                                customName = true
                                change(value.copy(carrier = ""))
                            }
                            field = null
                        }) { Text(stringResource(if (isCountry) R.string.custom_country else R.string.custom_carrier)) }
                    }
                    if (matches.isEmpty()) item {
                        Text(stringResource(R.string.no_options), Modifier.padding(12.dp))
                    }
                    items(matches) { option ->
                        Text(option.label, Modifier.fillMaxWidth().clickable {
                            if (isCountry) {
                                customCode = false
                                change(PresetCarriers.changeCountry(value, option.value))
                            } else {
                                customName = false
                                change(value.copy(carrier = option.value))
                            }
                            field = null
                        }.padding(vertical = 14.dp, horizontal = 8.dp))
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (isCountry) {
                    customCode = false
                    change(value.copy(country = ""))
                } else {
                    customName = false
                    change(value.copy(carrier = ""))
                }
                field = null
            }) { Text(stringResource(R.string.clear_input)) }
        },
        confirmButton = { TextButton({ field = null }) { Text(stringResource(R.string.cancel)) } })
}
