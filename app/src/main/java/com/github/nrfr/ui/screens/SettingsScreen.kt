package com.github.nrfr.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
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
import com.github.nrfr.ui.Language

@Composable
fun SettingsScreen(language: Language, onLanguage: (Language) -> Unit, onStyle: (Boolean) -> Unit,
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
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (xiaomi) "Miuix" else "Material 3 Expressive", Modifier.weight(1f),
                            fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium)
                        Box(Modifier.size(18.dp)) {
                            if (checked) Icon(Icons.Default.Check, null, tint = colors.primary)
                        }
                    }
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
        Group { Item(stringResource(R.string.about), icon = Icons.Default.Info, onClick = onAbout) }
    }
}

@Composable
private fun PreviewStyle(xiaomi: Boolean) {
    val dark = isSystemInDarkTheme()
    val accent = when {
        dark && xiaomi -> Color(0xFF83AEFF)
        dark -> Color(0xFF89DCC6)
        xiaomi -> Color(0xFF1167E8)
        else -> Color(0xFF006B58)
    }
    Column(Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(13.dp))
        .background(if (dark) Color(0xFF101414) else if (xiaomi) Color(0xFFEDEEF2) else Color(0xFFE4EFEB)).padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween) {
        Box(Modifier.fillMaxWidth(if (xiaomi) .55f else .35f).height(if (xiaomi) 8.dp else 5.dp)
            .background(if (dark) Color.White else Color(0xFF465454), CircleShape))
        Row(Modifier.fillMaxWidth().height(40.dp)
            .background(if (dark) { if (xiaomi) Color(0xFF303035) else Color(0xFF144F44) } else if (xiaomi) Color.White else Color(0xFFAAF1D8),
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
