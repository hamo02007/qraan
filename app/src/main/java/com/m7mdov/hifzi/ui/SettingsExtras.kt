package com.m7mdov.hifzi.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.m7mdov.hifzi.ui.theme.IslamicPalettes
import com.m7mdov.hifzi.ui.theme.LocalIslamicPalette
import com.m7mdov.hifzi.ui.theme.PaletteStore
import com.m7mdov.hifzi.update.UpdateChecker
import kotlinx.coroutines.launch

private val CardShape = RoundedCornerShape(22.dp)

/** بطاقة Frost معتمة (محتوى، بدون تمويه حي) حسب دليل التصميم. */
@Composable
private fun FrostCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val p = LocalIslamicPalette.current
    Box(
        modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(p.surface)
            .border(0.6.dp, Color.White.copy(alpha = 0.14f), CardShape)
            .padding(16.dp)
    ) { content() }
}

/** ضغطة بارتداد ناعم؛ القيمة تُقرأ في مرحلة الرسم فقط. */
@Composable
private fun Modifier.pressBounce(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(dampingRatio = 0.6f, stiffness = 600f), label = "press")
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
private fun ActionRow(title: String, subtitle: String?, onClick: () -> Unit, trailing: @Composable () -> Unit = {}) {
    val p = LocalIslamicPalette.current
    val src = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .pressBounce(src)
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = src, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = p.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            if (subtitle != null) Text(subtitle, color = p.muted, fontSize = 13.sp)
        }
        trailing()
    }
}

/* ───────── ١) لوحات الألوان ───────── */
@Composable
fun PalettePickerSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { PaletteStore.get(context) }
    val current = LocalIslamicPalette.current
    FrostCard(modifier) {
        Column {
            Text("ألوان التطبيق", color = current.onSurface, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                IslamicPalettes.all.forEach { pal ->
                    val selected = pal.id == current.id
                    val src = remember { MutableInteractionSource() }
                    Column(
                        Modifier
                            .width(72.dp)
                            .pressBounce(src)
                            .clickable(src, null, role = Role.RadioButton) { store.select(pal) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .size(48.dp)
                                .border(if (selected) 2.5.dp else 0.6.dp, if (selected) pal.accent else Color.White.copy(alpha = 0.25f), CircleShape)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(pal.primary, pal.backgroundBottom, pal.accent)))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            pal.nameAr, fontSize = 12.sp, textAlign = TextAlign.Center,
                            color = if (selected) current.onSurface else current.muted,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}

/* ───────── ٢) البحث عن تحديث ───────── */
@Composable
fun UpdateCheckSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val p = LocalIslamicPalette.current
    var checking by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<UpdateChecker.Result?>(null) }

    FrostCard(modifier) {
        Column {
            ActionRow(
                title = "البحث عن تحديث",
                subtitle = when (val r = result) {
                    null -> "الإصدار الحالي ${UpdateChecker.currentVersion(context)}"
                    is UpdateChecker.Result.UpToDate -> "أنت على أحدث إصدار (${r.current})"
                    is UpdateChecker.Result.Available -> "يوجد إصدار جديد: ${r.latest}"
                    is UpdateChecker.Result.Failed -> r.reason
                },
                onClick = {
                    if (!checking) {
                        checking = true
                        scope.launch {
                            result = UpdateChecker.check(context)
                            checking = false
                        }
                    }
                },
                trailing = {
                    if (checking) CircularProgressIndicator(Modifier.size(22.dp), color = p.accent, strokeWidth = 2.dp)
                },
            )
            val r = result
            if (r is UpdateChecker.Result.Available) {
                Spacer(Modifier.height(10.dp))
                val src = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .pressBounce(src)
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.primary)
                        .clickable(src, null, role = Role.Button) { UpdateChecker.open(context, r.url) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("تنزيل الإصدار ${r.latest}", color = p.onPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/* ───────── ٣) عنّا ───────── */
@Composable
fun AboutSection(modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    FrostCard(modifier) {
        ActionRow(title = "عنّا", subtitle = null, onClick = { open = true })
    }
    if (open) AboutDialog(onDismiss = { open = false })
}

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    val p = LocalIslamicPalette.current
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        // طبقة عائمة: زجاج بتعتيم 35% + حافة ضوء، بدون blur حي حفاظًا على الأداء
        val shape = RoundedCornerShape(28.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(p.backgroundTop.copy(alpha = 0.96f), p.backgroundBottom.copy(alpha = 0.98f))))
                .background(Color.Black.copy(alpha = 0.35f))
                .border(
                    1.dp,
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.06f))),
                    shape,
                )
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(p.primary),
                contentAlignment = Alignment.Center,
            ) { Text("حفظي", color = p.onPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
            Spacer(Modifier.height(18.dp))
            Text("صنع بكل حب لوجه الله تعالى", color = p.onSurface, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text("أرجو منكم دعوة طيبة", color = p.accent, fontSize = 17.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            Text("الإصدار ${UpdateChecker.currentVersion(context)}", color = p.muted, fontSize = 13.sp)
            Spacer(Modifier.height(20.dp))
            val src = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .pressBounce(src)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .clickable(src, null, role = Role.Button, onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) { Text("تمام", color = p.onSurface, fontWeight = FontWeight.Medium) }
        }
    }
}

/** سطر واحد تضيفه في شاشة الإعدادات. */
@Composable
fun HifziSettingsExtras(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PalettePickerSection()
        UpdateCheckSection()
        AboutSection()
    }
}
