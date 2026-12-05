package com.gymprogress.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GymTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(primary = Accent, background = Bg, surface = SurfaceDark, onBackground = Color.White, onSurface = Color.White),
        content = content
    )
}

@Composable
fun Header(title: String, subtitle: String? = null) {
    Text(title, fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Color.White)
    if (subtitle != null) {
        Spacer(Modifier.height(4.dp))
        Text(subtitle, color = Muted, fontSize = 13.sp)
    }
    Spacer(Modifier.height(18.dp))
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(SurfaceDark, RoundedCornerShape(20.dp)).padding(16.dp), content = content)
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(SurfaceDark, RoundedCornerShape(18.dp)).padding(16.dp)) {
        Text(label, color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Text(value, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Accent)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
fun LabeledValue(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = Color.White) {
    Column(modifier) {
        Text(label, color = Muted, fontSize = 11.sp)
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = valueColor)
    }
}

/** Загружает фото упражнения: "asset:machines/x.jpg" — из ресурсов APK, иначе — путь к файлу. */
fun loadExerciseBitmap(context: android.content.Context, path: String?): androidx.compose.ui.graphics.ImageBitmap? {
    if (path.isNullOrBlank()) return null
    return runCatching {
        if (path.startsWith("asset:")) {
            android.graphics.BitmapFactory.decodeStream(context.assets.open(path.removePrefix("asset:")))?.asImageBitmap()
        } else {
            android.graphics.BitmapFactory.decodeFile(path)?.asImageBitmap()
        }
    }.getOrNull()
}

@Composable
fun ExerciseImage(path: String?, size: Dp, corner: Dp = 12.dp) {
    val context = LocalContext.current
    val bitmap = remember(path) { loadExerciseBitmap(context, path) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier.size(size).clip(RoundedCornerShape(corner)),
            contentScale = ContentScale.Crop
        )
    }
}
