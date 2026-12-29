package com.m7mdov.hifzi.ui.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class IslamicPalette(
    val id: String,
    val nameAr: String,
    val primary: Color,       // الإجراء الأساسي فقط
    val onPrimary: Color,
    val accent: Color,        // ذهبي الزخارف وأرقام الآيات
    val paper: Color,         // ورق المصحف (معتم)
    val ink: Color,           // حبر النص القرآني
    val backgroundTop: Color, // تدرج الخلفية
    val backgroundBottom: Color,
    val surface: Color,       // بطاقات Frost معتمة
    val onSurface: Color,
    val muted: Color,
)

object IslamicPalettes {
    val Emerald = IslamicPalette(
        "emerald", "زمرد المدينة",
        primary = Color(0xFF0F6B4F), onPrimary = Color.White, accent = Color(0xFFC9A24A),
        paper = Color(0xFFFBF6EA), ink = Color(0xFF1B1A17),
        backgroundTop = Color(0xFF0E4A38), backgroundBottom = Color(0xFF06241B),
        surface = Color(0xFF123B2F), onSurface = Color(0xFFF3EEDD), muted = Color(0xFFB9C8BF),
    )
    val Turquoise = IslamicPalette(
        "turquoise", "فيروز أصفهان",
        primary = Color(0xFF0E7C86), onPrimary = Color.White, accent = Color(0xFFE0B354),
        paper = Color(0xFFF7F4EC), ink = Color(0xFF14211F),
        backgroundTop = Color(0xFF0D4F5C), backgroundBottom = Color(0xFF06262E),
        surface = Color(0xFF113E47), onSurface = Color(0xFFEAF5F4), muted = Color(0xFFA9C7CA),
    )
    val Andalusi = IslamicPalette(
        "andalusi", "طين قرطبة",
        primary = Color(0xFF9A3B2E), onPrimary = Color.White, accent = Color(0xFFD9A441),
        paper = Color(0xFFFAF1E2), ink = Color(0xFF2A1C16),
        backgroundTop = Color(0xFF5A2A20), backgroundBottom = Color(0xFF2A130E),
        surface = Color(0xFF4A2219), onSurface = Color(0xFFF8EADB), muted = Color(0xFFD4B9A8),
    )
    val NightGold = IslamicPalette(
        "night", "ليل الحرم",
        primary = Color(0xFF1F3A6B), onPrimary = Color.White, accent = Color(0xFFD4AF37),
        paper = Color(0xFFF5F0E3), ink = Color(0xFF151515),
        backgroundTop = Color(0xFF14213D), backgroundBottom = Color(0xFF0A0F1F),
        surface = Color(0xFF1A2742), onSurface = Color(0xFFF1ECDC), muted = Color(0xFFAEB6C8),
    )

    val all: List<IslamicPalette> = listOf(Emerald, Turquoise, Andalusi, NightGold)
    fun byId(id: String?): IslamicPalette = all.firstOrNull { it.id == id } ?: Emerald
}

fun IslamicPalette.toColorScheme(): ColorScheme = darkColorScheme(
    primary = primary, onPrimary = onPrimary,
    secondary = accent, onSecondary = ink,
    tertiary = accent, onTertiary = ink,
    background = backgroundBottom, onBackground = onSurface,
    surface = surface, onSurface = onSurface,
    surfaceVariant = surface, onSurfaceVariant = muted,
    outline = muted.copy(alpha = 0.35f),
)

/** يحفظ اختيار اللوحة محليًا (بدون إنترنت) ويبثه كـ StateFlow. */
class PaletteStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("hifzi_palette", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(IslamicPalettes.byId(prefs.getString(KEY, null)))
    val palette: StateFlow<IslamicPalette> = state.asStateFlow()

    fun select(p: IslamicPalette) {
        if (state.value.id == p.id) return
        prefs.edit().putString(KEY, p.id).apply()
        state.value = p
    }

    companion object {
        private const val KEY = "palette_id"
        @Volatile private var instance: PaletteStore? = null
        fun get(context: Context): PaletteStore =
            instance ?: synchronized(this) {
                instance ?: PaletteStore(context.applicationContext).also { instance = it }
            }
    }
}

val LocalIslamicPalette = staticCompositionLocalOf { IslamicPalettes.Emerald }

/** يلف التطبيق كله: كل الشاشات تقرأ الألوان من LocalIslamicPalette أو MaterialTheme.colorScheme. */
@Composable
fun ProvideIslamicPalette(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val store = remember { PaletteStore.get(context) }
    val palette by store.palette.collectAsState()
    val scheme = remember(palette) { palette.toColorScheme() }
    CompositionLocalProvider(LocalIslamicPalette provides palette) {
        MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, content = content)
    }
}
