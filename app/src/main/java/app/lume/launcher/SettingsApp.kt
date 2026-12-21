package app.lume.launcher

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class SettingsSub { WALLPAPERS, LANGUAGE, ABOUT, SEARCH }

@Composable
fun SettingsApp(
    prefs: Prefs,
    store: PrefsStore,
    onClose: () -> Unit,
    onReplaySetup: () -> Unit,
) {
    val s = LocalStrings.current
    var sub by remember { mutableStateOf<SettingsSub?>(null) }
    var query by remember { mutableStateOf("") }

    Box(Modifier.fillMaxSize()) {
        if (LocalAmoled.current) {
            Box(Modifier.fillMaxSize().background(Color.Black))
        } else {
            Wallpaper(LocalWallpaper.current, Modifier.fillMaxSize())
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.62f))
                        )
                    )
            )
        }
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .pressable { if (sub != null) sub = null else onClose() },
                    contentAlignment = Alignment.Center,
                ) {
                    LumeIcon(if (sub != null) LIcon.CHEVRON_LEFT else LIcon.CLOSE, Color.White, Modifier.size(18.dp))
                }
                Spacer(Modifier.width(14.dp))
                Text(
                    when (sub) {
                        null -> s.t("settings")
                        SettingsSub.WALLPAPERS -> s.t("wallpaper")
                        SettingsSub.LANGUAGE -> s.t("language")
                        SettingsSub.ABOUT -> s.t("about")
                        SettingsSub.SEARCH -> s.t("search_engine")
                    },
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = (-0.5).sp,
                )
            }
            if (sub == null) {
                SearchField(query, onChange = { query = it })
                Spacer(Modifier.height(4.dp))
            }
            AnimatedContent(
                targetState = sub,
                transitionSpec = {
                    (slideInHorizontally(tween(320)) { it / 4 } + fadeIn(tween(260))) togetherWith
                        (slideOutHorizontally(tween(260)) { -it / 4 } + fadeOut(tween(200)))
                },
                label = "settingsSub",
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { target ->
                when (target) {
                    null -> SettingsMain(prefs, store, query, onOpen = { sub = it })
                    SettingsSub.WALLPAPERS -> WallpaperGallery(
                        prefs, store,
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp)
                    )
                    SettingsSub.LANGUAGE -> LanguagePicker(prefs, store)
                    SettingsSub.ABOUT -> AboutPage(prefs, store, onReplaySetup, onClose)
                    SettingsSub.SEARCH -> SearchEnginePicker(prefs, store)
                }
            }
        }
    }
}

@Composable
fun WallpaperGallery(
    prefs: Prefs,
    store: PrefsStore,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
) {
    val dark = LocalDark.current
    val context = LocalContext.current
    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
            PillButton(
                LocalStrings.current.t("system_wallpaper"),
                primary = false,
                onClick = { launchIntent(context, Intent(Intent.ACTION_SET_WALLPAPER)) },
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            itemsIndexed(wallpapers) { i, spec ->
                Column {
                    WallpaperThumb(spec, selected = prefs.wallpaper == i, modifier = Modifier.fillMaxWidth().height(150.dp)) {
                        store.set { it.copy(wallpaper = i) }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        spec.name,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (prefs.wallpaper == i) LocalAccent.current else muted(dark),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit) {
    val s = LocalStrings.current
    val accent = LocalAccent.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .height(46.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LumeIcon(LIcon.SEARCH, Color.White.copy(alpha = 0.6f), Modifier.size(17.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(s.t("search_apps"), color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp)
            }
            BasicTextField(
                value = query,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                cursorBrush = SolidColor(accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            LumeIcon(LIcon.CLOSE, Color.White.copy(alpha = 0.6f), Modifier.size(15.dp).pressable { onChange("") })
        }
    }
}

@Composable
private fun SettingsMain(
    prefs: Prefs,
    store: PrefsStore,
    query: String,
    onOpen: (SettingsSub) -> Unit,
) {
    val s = LocalStrings.current
    val keys = listOf("appearance", "wallpaper", "home_screen", "gestures", "language", "about")
    val visible = keys.filter { query.isBlank() || s.t(it).contains(query, ignoreCase = true) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        items(visible, key = { it }) { key ->
            Column {
                SectionTitle(s.t(key))
                Spacer(Modifier.height(8.dp))
                GlassCard(Modifier.fillMaxWidth(), corner = 24.dp, contentPadding = PaddingValues(vertical = 6.dp)) {
                    when (key) {
                        "appearance" -> AppearanceSection(prefs, store)
                        "wallpaper" -> WallpaperSection(prefs, store, onOpen)
                        "home_screen" -> HomeSection(prefs, store, onOpen)
                        "gestures" -> GestureSection(prefs, store)
                        "language" -> SectionRow(
                            LIcon.GLOBE, s.t("language"),
                            I18n.languages.firstOrNull { it.code == prefs.language }?.native ?: "English",
                            onClick = { onOpen(SettingsSub.LANGUAGE) },
                        )
                        "about" -> SectionRow(
                            LIcon.INFO, s.t("about"),
                            "Lume 1.0.3",
                            onClick = { onOpen(SettingsSub.ABOUT) },
                        )
                    }
                }
            }
        }
        item {
            Text(
                s.t("made_with"),
                Modifier.fillMaxWidth(),
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.35f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.4.sp,
        color = Color.White.copy(alpha = 0.45f),
        modifier = Modifier.padding(start = 6.dp),
    )
}

@Composable
private fun Divider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 68.dp, end = 16.dp, top = 4.dp, bottom = 4.dp)
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.06f))
    )
}

@Composable
private fun AppearanceSection(prefs: Prefs, store: PrefsStore) {
    val s = LocalStrings.current
    val accent = LocalAccent.current
    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) { LumeIcon(LIcon.PALETTE, accent, Modifier.size(20.dp)) }
            Spacer(Modifier.width(14.dp))
            Text(s.t("appearance"), Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
        }
        Spacer(Modifier.height(14.dp))
        Segmented(listOf(s.t("light"), s.t("dark")), if (prefs.dark) 1 else 0) {
            store.set { p -> p.copy(dark = it == 1) }
        }
        Spacer(Modifier.height(10.dp))
        Segmented(listOf(s.t("theme_glass"), s.t("theme_material")), prefs.themeStyle) { index ->
            store.set { p -> p.copy(themeStyle = index) }
        }
        Spacer(Modifier.height(12.dp))
        SectionRow(LIcon.MOON, "AMOLED", trailing = {
            Toggle(prefs.amoled) { v -> store.set { it.copy(amoled = v) } }
        })
        Spacer(Modifier.height(18.dp))
        Text(s.t("accent_color"), fontSize = 13.sp, color = Color.White.copy(alpha = 0.6f))
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            accents.forEachIndexed { i, acc ->
                AccentSwatch(acc.color, prefs.accent == i) { store.set { it.copy(accent = i) } }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(s.t("glass_effect"), Modifier.weight(1f), fontSize = 13.sp, color = Color.White.copy(alpha = 0.6f))
            Text("${(prefs.glass * 100).toInt()}%", fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f))
        }
        Slider(
            value = prefs.glass,
            onValueChange = { v -> store.set { it.copy(glass = v) } },
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.14f),
            ),
        )
    }
}

@Composable
private fun WallpaperSection(prefs: Prefs, store: PrefsStore, onOpen: (SettingsSub) -> Unit) {
    val s = LocalStrings.current
    val accent = LocalAccent.current
    Column {
        SectionRow(LIcon.IMAGE, s.t("wallpaper"), wallpapers[prefs.wallpaper].name, onClick = { onOpen(SettingsSub.WALLPAPERS) })
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp, top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            wallpapers.take(8).forEachIndexed { i, spec ->
                WallpaperDot(spec, prefs.wallpaper == i) { store.set { it.copy(wallpaper = i) } }
            }
            Box(Modifier.weight(1f))
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)).pressable { onOpen(SettingsSub.WALLPAPERS) },
                contentAlignment = Alignment.Center
            ) { LumeIcon(LIcon.CHEVRON_RIGHT, accent, Modifier.size(16.dp)) }
        }
        Divider()
        SectionRow(LIcon.SPARKLE, s.t("smart_wallpaper"), trailing = {
            Toggle(prefs.smartWallpaper) { v -> store.set { it.copy(smartWallpaper = v) } }
        })
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun HomeSection(prefs: Prefs, store: PrefsStore, onOpen: (SettingsSub) -> Unit) {
    val s = LocalStrings.current
    Column {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(LocalAccent.current.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) { LumeIcon(LIcon.GRID, LocalAccent.current, Modifier.size(20.dp)) }
            Spacer(Modifier.width(14.dp))
            Text(s.t("grid_size"), Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
        }
        Segmented(
            listOf("4 × 5", "5 × 5", "5 × 6"),
            prefs.grid,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) { index -> store.set { p -> p.copy(grid = index) } }
        Spacer(Modifier.height(6.dp))
        Divider()
        SectionRow(LIcon.SPARKLE, s.t("show_labels"), trailing = {
            Toggle(prefs.labels) { v -> store.set { it.copy(labels = v) } }
        })
        Divider()
        SectionRow(LIcon.HOME, s.t("dock"), trailing = {
            Toggle(prefs.dock) { v -> store.set { it.copy(dock = v) } }
        })
        Divider()
        SectionRow(LIcon.SEARCH, s.t("search_engine"), engineName(prefs.searchEngine), onClick = {
            onOpen(SettingsSub.SEARCH)
        })
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun SearchEnginePicker(prefs: Prefs, store: PrefsStore) {
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(18.dp)
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(searchEngines, key = { it.id }) { engine ->
            val index = searchEngines.indexOf(engine)
            val selected = prefs.searchEngine == index
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (selected) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f))
                    .border(1.dp, if (selected) accent else Color.White.copy(alpha = 0.10f), shape)
                    .pressable { store.set { it.copy(searchEngine = index) } }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(30.dp).clip(CircleShape)
                        .background(if (selected) accent else Color.White.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        engine.name.take(1),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color(0xFF0C0C12) else Color.White,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(engine.name, Modifier.weight(1f), fontSize = 15.sp, color = Color.White)
                if (selected) LumeIcon(LIcon.CHECK, accent, Modifier.size(18.dp))
            }
        }
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                LocalStrings.current.t("search_note"),
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.4f),
            )
        }
    }
}

@Composable
private fun GestureSection(prefs: Prefs, store: PrefsStore) {
    val s = LocalStrings.current
    Column {
        SectionRow(LIcon.GESTURE, s.t("swipe_drawer"), trailing = {
            Toggle(prefs.swipeUp) { v -> store.set { it.copy(swipeUp = v) } }
        })
        Divider()
        SectionRow(LIcon.LOCK, s.t("double_tap_lock"), trailing = {
            Toggle(prefs.doubleTap) { v -> store.set { it.copy(doubleTap = v) } }
        })
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun LanguagePicker(prefs: Prefs, store: PrefsStore) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(I18n.languages, key = { it.code }) { lang ->
            LanguageCard(lang, prefs.language == lang.code) {
                store.set { it.copy(language = lang.code) }
            }
        }
        item {
            Spacer(Modifier.height(8.dp))
            Text(LocalStrings.current.t("lang_sub"), fontSize = 12.sp, color = Color.White.copy(alpha = 0.4f))
        }
    }
}

@Composable
private fun AboutPage(prefs: Prefs, store: PrefsStore, onReplaySetup: () -> Unit, onClose: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val accent = LocalAccent.current
    val updateState = UpdateCenter.state
    val updateLabel = updateStatusLabel(updateState, s)
    var backupMsg by remember { mutableStateOf<String?>(null) }
    val createBackup = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            backupMsg = if (LumeBackup.export(context, store.value, uri)) s.t("backup_done") else s.t("restore_failed")
        }
    }
    val openBackup = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val restored = LumeBackup.import(context, uri)
            if (restored != null) {
                store.set { restored }
                backupMsg = s.t("restore_done")
            } else {
                backupMsg = s.t("restore_failed")
            }
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier.size(84.dp).clip(RoundedCornerShape(26.dp)).background(
                        Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.4f)))
                    ),
                    contentAlignment = Alignment.Center
                ) { LumeIcon(LIcon.SPARKLE, Color.White, Modifier.size(38.dp)) }
                Spacer(Modifier.height(12.dp))
                Text("Lume", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("1.0.3", fontSize = 13.sp, color = Color.White.copy(alpha = 0.5f))
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth(), corner = 24.dp, contentPadding = PaddingValues(vertical = 6.dp)) {
                InfoRow(s.t("version"), "1.0.3 (5)")
                Divider()
                SectionRow(
                    if (updateState is UpdateCenter.State.Ready) LIcon.SPARKLE else LIcon.SHIELD,
                    s.t("updates"),
                    updateLabel,
                    onClick = {
                        if (updateState is UpdateCenter.State.Ready) UpdateCenter.install(context)
                        else UpdateCenter.checkNow(context)
                    },
                )
                Divider()
                InfoRow(s.t("license"), "GPL-3.0")
                Divider()
                SectionRow(LIcon.GLOBE, s.t("source_code"), "NexonTechnux/lume-launcher", onClick = {
                    try {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/NexonTechnux/lume-launcher"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (_: Exception) {
                    }
                })
                Divider()
                SectionRow(LIcon.MESSAGE, s.t("telegram"), "@LumeLauncher", onClick = {
                    try {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/LumeLauncher"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (_: Exception) {
                    }
                })
                Divider()
                SectionRow(LIcon.HEART, s.t("share_lume"), onClick = {
                    try {
                        val share = Intent(Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(
                                Intent.EXTRA_TEXT,
                                "Lume - a calm open-source launcher for Android\n" +
                                    "https://github.com/NexonTechnux/lume-launcher"
                            )
                        context.startActivity(
                            Intent.createChooser(share, s.t("share_lume"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (_: Exception) {
                    }
                })
                Divider()
                SectionRow(LIcon.FILES, s.t("backup"), onClick = { createBackup.launch("lume-backup.lume") })
                Divider()
                SectionRow(LIcon.FILES, s.t("restore"), onClick = { openBackup.launch(arrayOf("*/*")) })
                Divider()
                SectionRow(LIcon.HOME, s.t("home_setup_button"), onClick = {
                    try {
                        context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                    } catch (_: Exception) {
                    }
                })
                Divider()
                SectionRow(LIcon.SPARKLE, s.t("replay_setup"), onClick = {
                    store.set { it.copy(setupDone = false) }
                    onReplaySetup()
                    onClose()
                })
            }
            Spacer(Modifier.height(8.dp))
            Text(
                backupMsg ?: s.t("backup_hint"),
                fontSize = 11.5.sp,
                color = Color.White.copy(alpha = if (backupMsg != null) 0.7f else 0.4f),
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
        item {
            Text(
                s.t("made_with"),
                Modifier.fillMaxWidth(),
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.35f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

private fun updateStatusLabel(state: UpdateCenter.State, s: Strings): String = when (state) {
    is UpdateCenter.State.Checking -> s.t("checking_updates")
    is UpdateCenter.State.UpToDate -> s.t("up_to_date")
    is UpdateCenter.State.Downloading -> s.t("update_downloading")
    is UpdateCenter.State.Ready -> s.t("update_ready") + " · " + state.version
    is UpdateCenter.State.Failed -> s.t("check_updates")
    else -> s.t("check_updates")
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), fontSize = 14.sp, color = Color.White)
        Text(value, fontSize = 13.sp, color = Color.White.copy(alpha = 0.5f))
    }
}
