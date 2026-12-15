package com.github.nrfr.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.github.nrfr.R
import kotlinx.coroutines.*
import org.commonmark.node.*
import org.commonmark.parser.Parser
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import org.commonmark.node.Text as Plain

private val section = Regex("""(?m)^##[ \t]+(简体中文|English|日本語)[ \t]*$""")
private val htmlImage = Regex("""(?i)<img\b[^>]*?\bsrc\s*=\s*["'](https://[^"'\s<>]+)["'][^>]*>""")
private val parser = Parser.builder().build()

private val component = Regex("""(?m)^###[ \t]+(Android|Desktop)[ \t]*$""")

private fun androidPart(text: String): String {
    val headings = component.findAll(text).toList()
    if (headings.isEmpty()) return text
    val index = headings.indexOfFirst { it.groupValues[1] == "Android" }
    if (index < 0) return ""
    val end = headings.getOrNull(index + 1)?.range?.first ?: text.length
    return text.substring(headings[index].range.last + 1, end).trim().removeSuffix("---").trim()
}

internal fun localizedNotes(raw: String, language: String): String {
    val clean = raw.replace("\r", "").replace(Regex("(?s)<!--.*?(?:-->|$)"), "")
        .substringBefore("<p align=\"center\">")
        .replace(htmlImage) { "\n\n![](" + it.groupValues[1] + ")\n\n" }.trim()
    val headers = section.findAll(clean).toList()
    if (headers.isEmpty()) {
        val start = component.find(clean)?.range?.first ?: return clean
        return (clean.take(start).trim() + "\n\n" + androidPart(clean)).trim()
    }
    val parts = headers.mapIndexed { i, match ->
        val end = headers.getOrNull(i + 1)?.range?.first ?: clean.length
        match.groupValues[1] to androidPart(clean.substring(match.range.last + 1, end).trim().removeSuffix("---").trim())
    }.filter { it.second.isNotBlank() }.toMap()
    val name = when (language) { "zh" -> "简体中文"; "ja" -> "日本語"; else -> "English" }
    val body = parts[name] ?: parts["English"] ?: parts.values.firstOrNull().orEmpty()
    return (clean.take(headers.first().range.first).trim() + "\n\n" + body).trim()
}

private fun Node.children() = generateSequence(firstChild) { it.next }

private fun AnnotatedString.Builder.inline(node: Node, accent: Color) {
    fun nested() = node.children().forEach { inline(it, accent) }
    when (node) {
        is Plain -> append(node.literal)
        is StrongEmphasis -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { nested() }
        is Emphasis -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { nested() }
        is Code -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append(node.literal) }
        is SoftLineBreak, is HardLineBreak -> append("\n")
        is Link -> if (node.destination.startsWith("https://") || node.destination.startsWith("http://")) {
            pushStringAnnotation("url", node.destination)
            withStyle(SpanStyle(color = accent, textDecoration = TextDecoration.Underline)) { nested() }
            pop()
        } else nested()
        is org.commonmark.node.Image, is HtmlInline, is HtmlBlock -> Unit
        else -> nested()
    }
}

internal fun loadAnnouncementImage(source: String): Bitmap? {
    var url = URL(source)
    repeat(5) {
        val host = url.host.lowercase()
        require(url.protocol == "https" && url.userInfo == null && url.port in listOf(-1, 443))
        require(host == "github.com" || host.endsWith(".githubusercontent.com") ||
            host == "github-production-user-asset-6210df.s3.amazonaws.com")
        val connection = url.openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 7000
            connection.readTimeout = 12000
            connection.instanceFollowRedirects = false
            when (connection.responseCode) {
                301, 302, 303, 307, 308 -> url = URL(url, connection.getHeaderField("Location"))
                200 -> {
                    val data = connection.inputStream.use { input ->
                        val output = java.io.ByteArrayOutputStream()
                        val buf = ByteArray(16384)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            require(output.size() + n <= 6 * 1024 * 1024)
                            output.write(buf, 0, n)
                        }
                        output.toByteArray()
                    }
                    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(data, 0, data.size, options)
                    require(options.outWidth in 1..8192 && options.outHeight in 1..8192)
                    while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize.coerceAtLeast(1) > 768)
                        options.inSampleSize = options.inSampleSize.coerceAtLeast(1) * 2
                    options.inJustDecodeBounds = false
                    return BitmapFactory.decodeByteArray(data, 0, data.size, options)
                }
                else -> return null
            }
        } finally { connection.disconnect() }
    }
    return null
}

@Composable
internal fun AnnouncementImage(url: String) {
    val bitmap by produceState<Result<Bitmap?>?>(null, url) {
        value = withContext(Dispatchers.IO) { runCatching { loadAnnouncementImage(url) } }
    }
    Box(Modifier.fillMaxWidth().heightIn(min = if (bitmap == null) 132.dp else 0.dp), contentAlignment = Alignment.Center) {
        val image = bitmap?.getOrNull()
        if (image != null) Image(image.asImageBitmap(), null, Modifier.sizeIn(maxWidth = 160.dp, maxHeight = 132.dp))
        else if (bitmap == null) CircularProgressIndicator(Modifier.size(22.dp))
        else Text(stringResource(R.string.image_unavailable), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun ReleaseNotes(raw: String, browse: (String) -> Unit, version: @Composable () -> Unit) {
    val language = LocalConfiguration.current.locales[0].language
    val markdown = remember(raw, language) { localizedNotes(raw, language) }
    val nodes = remember(markdown) { parser.parse(markdown).children().toList() }
    val picture = nodes.firstOrNull()?.firstChild as? org.commonmark.node.Image
    if (picture != null) AnnouncementImage(picture.destination)
    version()
    if (nodes.isEmpty()) Text(stringResource(R.string.no_notes))
    nodes.forEach { block -> NoteBlock(block, browse, picture) }
}

@Composable
private fun NoteBlock(block: Node, browse: (String) -> Unit, cover: Node?, depth: Int = 0) {
    if (depth > 12) return
    when (block) {
        is ThematicBreak -> Divider()
        is ListBlock -> block.children().forEachIndexed { index, item ->
            Row {
                val start = (block as? OrderedList)?.markerStartNumber
                Text(if (start == null) "•  " else "${start + index}.  ", color = colors.primary)
                Column { item.children().forEach { NoteBlock(it, browse, cover, depth + 1) } }
            }
        }
        is Heading, is org.commonmark.node.Paragraph -> {
            val accent = colors.primary
            val text = remember(block, accent) { buildAnnotatedString { inline(block, accent) } }
            val style = when {
                block !is Heading -> MaterialTheme.typography.bodyMedium
                block.level <= 2 -> MaterialTheme.typography.titleLarge
                else -> MaterialTheme.typography.titleMedium
            }
            if (text.isNotEmpty()) ClickableText(text, style = style.copy(color = colors.onSurface)) { offset ->
                text.getStringAnnotations("url", offset, offset).firstOrNull()?.let { browse(it.item) }
            }
            block.children().filterIsInstance<org.commonmark.node.Image>().filter { it !== cover }
                .forEach { AnnouncementImage(it.destination) }
        }
        is BlockQuote -> block.children().forEach { NoteBlock(it, browse, cover, depth + 1) }
        is FencedCodeBlock -> Text(block.literal, fontFamily = FontFamily.Monospace)
    }
}
