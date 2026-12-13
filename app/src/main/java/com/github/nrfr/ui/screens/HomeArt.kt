package com.github.nrfr.ui.screens

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Path
import android.util.Xml
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import androidx.compose.ui.graphics.vector.PathParser
import com.github.nrfr.R
import com.github.nrfr.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import kotlin.math.roundToInt

private val artworkCache = android.util.LruCache<Int, ImageBitmap>(2)

// Only the two bundled path-only SVGs are parsed. Preserve even-odd holes and
// composite group opacity before tinting the cached mask with the live accent.
private fun mask(res: Resources, id: Int): ImageBitmap {
    val bitmap = Bitmap.createBitmap(1774, 887, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
    val transforms = Regex("""(translate|rotate)\(([^)]+)\)""")
    res.openRawResource(id).bufferedReader().use { reader ->
        val xml = Xml.newPullParser().apply { setInput(reader) }
        while (xml.next() != XmlPullParser.END_DOCUMENT) {
            if (xml.eventType == XmlPullParser.END_TAG) canvas.restore()
            if (xml.eventType != XmlPullParser.START_TAG) continue
            val opacity = xml.getAttributeValue(null, "opacity")?.toFloat() ?: 1f
            if (xml.name == "g" && opacity < 1f) {
                canvas.saveLayerAlpha(0f, 0f, 1774f, 887f, (255 * opacity).roundToInt())
            } else canvas.save()
            transforms.findAll(xml.getAttributeValue(null, "transform").orEmpty()).forEach { match ->
                val args = match.groupValues[2].split(' ').map(String::toFloat)
                if (match.groupValues[1] == "rotate") canvas.rotate(args.first())
                else canvas.translate(args[0], args[1])
            }
            if (xml.name == "path") {
                val path = PathParser().parsePathString(xml.getAttributeValue(null, "d")).toPath().asAndroidPath()
                path.fillType = Path.FillType.EVEN_ODD
                paint.alpha = (255 * opacity).roundToInt()
                canvas.drawPath(path, paint)
            }
        }
    }
    return bitmap.asImageBitmap()
}

@Composable
internal fun HomeArt() {
    val prefs = LocalAppearance.current
    val illustrated = miui
    val id = if (illustrated) {
        if (prefs.pastel) R.drawable.nrfr_miuix_e else R.drawable.nrfr_miuix_b
    } else if (prefs.geometry) R.raw.nrfr_md3_d_v2 else R.raw.nrfr_md3_a_v2
    val res = LocalContext.current.resources
    val dark = LocalDark.current
    val black = prefs.display == Display.Black
    val tint = if (illustrated) null else ColorFilter.tint(colors.primary)
    val bg = colors.background
    val opacity = when {
        illustrated && prefs.pastel -> if (black) .24f else if (dark) .30f else .68f
        illustrated -> if (black) .21f else if (dark) .26f else .52f
        black -> .52f
        dark -> .62f
        else -> .66f
    }
    key(id) {
        val artwork by produceState<ImageBitmap?>(null) {
            value = withContext(Dispatchers.Default) {
                artworkCache.get(id) ?: run {
                    val decoded = if (illustrated) BitmapFactory.decodeResource(res, id).asImageBitmap()
                        else mask(res, id)
                    artworkCache.put(id, decoded)
                    decoded
                }
            }
        }
        Canvas(Modifier.fillMaxSize().safeDrawingPadding()) {
            val image = artwork ?: return@Canvas
            val w = minOf(size.width * 1.40f, size.height * 1.24f, 980.dp.toPx()).roundToInt()
            val h = w / 2
            val bottom = size.height - 34.dp.toPx()
            val top = bottom - h
            drawImage(image, dstOffset = IntOffset(size.width.toInt() - w, top.roundToInt()),
                dstSize = IntSize(w, h), colorFilter = tint, alpha = opacity)
            drawRect(Brush.horizontalGradient(0f to bg.copy(alpha = .92f),
                .38f to bg.copy(alpha = .54f), .62f to bg.copy(alpha = 0f)))
            drawRect(Brush.verticalGradient(0f to bg, .11f to bg.copy(alpha = 0f),
                .57f to bg.copy(alpha = 0f), .77f to bg.copy(alpha = .44f), 1f to bg, startY = top, endY = bottom))
        }
    }
}

@Composable
internal fun Color.homeSurface(): Color = copy(alpha = when {
    LocalAppearance.current.display == Display.Black -> .68f
    LocalDark.current -> .57f
    else -> .48f
})
