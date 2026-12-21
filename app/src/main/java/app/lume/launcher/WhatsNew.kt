package app.lume.launcher

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private data class Feature(val icon: LIcon, val title: String, val body: String)

/** The "what's new" page shown once after the launcher updates. */
@Composable
fun WhatsNewScreen(store: PrefsStore, onDone: () -> Unit) {
    val s = LocalStrings.current
    val accent = LocalAccent.current
    val features = listOf(
        Feature(LIcon.GRID, s.t("wn_11_t"), s.t("wn_11_b")),
        Feature(LIcon.WEATHER, s.t("wn_12_t"), s.t("wn_12_b")),
        Feature(LIcon.MOON, s.t("wn_13_t"), s.t("wn_13_b")),
        Feature(LIcon.GESTURE, s.t("wn_14_t"), s.t("wn_14_b")),
        Feature(LIcon.GRID, s.t("wn_1_t"), s.t("wn_1_b")),
        Feature(LIcon.GESTURE, s.t("wn_2_t"), s.t("wn_2_b")),
        Feature(LIcon.SPARKLE, s.t("wn_3_t"), s.t("wn_3_b")),
        Feature(LIcon.SEARCH, s.t("wn_4_t"), s.t("wn_4_b")),
        Feature(LIcon.IMAGE, s.t("wn_5_t"), s.t("wn_5_b")),
        Feature(LIcon.PALETTE, s.t("wn_6_t"), s.t("wn_6_b")),
        Feature(LIcon.SUN, s.t("wn_7_t"), s.t("wn_7_b")),
        Feature(LIcon.FILES, s.t("wn_8_t"), s.t("wn_8_b")),
        Feature(LIcon.SPARKLE, s.t("wn_9_t"), s.t("wn_9_b")),
        Feature(LIcon.HEART, s.t("wn_10_t"), s.t("wn_10_b")),
    )
    val finish = {
        store.set { it.copy(lastVersion = BuildConfig.VERSION_NAME) }
        onDone()
    }
    androidx.activity.compose.BackHandler(onBack = finish)

    Box(Modifier.fillMaxSize()) {
        Wallpaper(LocalWallpaper.current, Modifier.fillMaxSize())
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.7f))
                    )
                )
        )
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(Modifier.height(30.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.linearGradient(listOf(accent, Color(0xFF8B5CF6)))),
                        contentAlignment = Alignment.Center,
                    ) { LumeIcon(LIcon.SPARKLE, Color.White, Modifier.size(26.dp)) }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Lume ${BuildConfig.VERSION_NAME}", fontSize = 13.sp, color = Color.White.copy(alpha = 0.55f))
                        Text(s.t("wn_title"), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White, letterSpacing = (-0.5).sp)
                    }
                }
                Spacer(Modifier.height(22.dp))
                features.forEachIndexed { index, feature ->
                    WhatsNewRow(feature, index, accent)
                    Spacer(Modifier.height(10.dp))
                }
                Spacer(Modifier.height(16.dp))
            }
            PillButton(s.t("continue"), onClick = finish)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun WhatsNewRow(feature: Feature, index: Int, accent: Color) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(120L + index * 70L)
        shown = true
    }
    val p by animateFloatAsState(
        if (shown) 1f else 0f,
        spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
        label = "wnRow",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = p
                translationY = (1f - p) * 26f
            }
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) { LumeIcon(feature.icon, accent, Modifier.size(22.dp)) }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(feature.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Text(feature.body, fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.55f), lineHeight = 17.sp)
        }
    }
}
