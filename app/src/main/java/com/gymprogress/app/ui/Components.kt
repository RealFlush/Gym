package com.gymprogress.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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

private val EXERCISE_IMAGE_ASSETS = mapOf(
    "Shoulder Press" to "asset:exercises/shoulder_press_start.webp",
    "Incline Press" to "asset:exercises/incline_press_start.webp",
    "Seated Row" to "asset:exercises/seated_row_start.webp",
    "Lat Pulldown" to "asset:machines/lat_pulldown.jpg",
    "Leg Curl" to "asset:exercises/leg_curl_start.webp",
    "Leg Press" to "asset:exercises/leg_press_start.webp",
    "Chest Press" to "asset:machines/chest_press.jpg",
    "Biceps Curl" to "asset:exercises/biceps_curl_start.webp",
    "Triceps Extension" to "asset:exercises/triceps_extension_start.webp",
    "Romanian Deadlift" to "asset:exercises/romanian_deadlift_start.webp",
    "Разведение гантелей в стороны" to "asset:exercises/lateral_raise_start.webp",
    "Face Pull" to "asset:machines/functional_trainer.jpg",
    "Hip Thrust" to "asset:exercises/hip_thrust_start.webp",
    "Подъём на носки" to "asset:exercises/calf_raise_start.webp",
    "Cable Crunch" to "asset:exercises/cable_crunch_start.webp",
    "Reverse Pec Deck" to "asset:exercises/reverse_pec_deck_start.webp",
    "Планка" to "asset:exercises/plank_hold.webp",
    "Разгибание ног в тренажёре" to "asset:machines/leg_extension.jpg",
    "Гиперэкстензия" to "asset:machines/back_extension.jpg",
    "Разгибание поясницы в тренажёре" to "asset:machines/low_back.jpg",
    "Кроссовер на блоке" to "asset:machines/crossover.jpg",
    "Сгибание рук на блоке" to "asset:machines/cable_column.jpg",
    "Жим штанги лёжа" to "asset:machines/bench_press.jpg"
)

/**
 * Пользовательское фото имеет приоритет. Если его нет, используется встроенная
 * фотография тренажёра или иллюстрация упражнения. Все ресурсы доступны офлайн.
 * Декодирование выполняется в IO-пуле, а не во время Compose-композиции.
 */
@Composable
fun ExerciseImage(path: String?, size: Dp, corner: Dp = 12.dp, fallbackName: String? = null) {
    val context = LocalContext.current
    val resolvedPath = path ?: fallbackName?.let { EXERCISE_IMAGE_ASSETS[it] }
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, resolvedPath) {
        value = withContext(Dispatchers.IO) { loadExerciseBitmap(context, resolvedPath) }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap!!,
            contentDescription = fallbackName ?: "Упражнение",
            modifier = Modifier.size(size).clip(RoundedCornerShape(corner)),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = Modifier.size(size).clip(RoundedCornerShape(corner)).background(Surface2),
            contentAlignment = Alignment.Center
        ) {
            Text("🏋️", fontSize = (size.value * 0.42f).sp)
        }
    }
}
