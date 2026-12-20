package app.lume.launcher

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

// ------------------------------------------------------------------- model

data class AiMessage(
    val role: String,
    val text: String,
    val openApp: String? = null,
)

data class AiConfig(val provider: String, val key: String, val model: String)

val aiProviders = listOf(
    "gemini" to "Gemini",
    "groq" to "Groq",
    "openai" to "ChatGPT",
    "claude" to "Claude",
)

object AiConfigStore {

    fun keyFor(prefs: Prefs, provider: String): String = try {
        JSONObject(prefs.aiKeys).optString(provider)
    } catch (_: Exception) {
        ""
    }

    fun read(prefs: Prefs): AiConfig? {
        if (prefs.aiProvider.isEmpty()) return null
        val key = keyFor(prefs, prefs.aiProvider)
        if (key.isEmpty()) return null
        return AiConfig(prefs.aiProvider, key, prefs.aiModel)
    }

    fun save(store: PrefsStore, provider: String, key: String, model: String) {
        val json = try {
            JSONObject(store.value.aiKeys)
        } catch (_: Exception) {
            JSONObject()
        }
        json.put(provider, key.trim())
        store.set { it.copy(aiProvider = provider, aiKeys = json.toString(), aiModel = model.trim()) }
    }

    fun clearKey(store: PrefsStore, provider: String) {
        val json = try {
            JSONObject(store.value.aiKeys)
        } catch (_: Exception) {
            JSONObject()
        }
        json.put(provider, "")
        store.set { it.copy(aiKeys = json.toString()) }
    }
}

// ------------------------------------------------------------------ client

object AiClient {

    private fun request(url: String, headers: Map<String, String>, body: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 20000
        conn.readTimeout = 60000
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json")
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
        conn.disconnect()
        if (code !in 200..299) throw IllegalStateException("HTTP $code · ${text.take(180)}")
        return text
    }

    /** One turn of conversation against the configured provider. */
    suspend fun chat(config: AiConfig, system: String, history: List<AiMessage>): String =
        withContext(Dispatchers.IO) {
            when (config.provider) {
                "openai", "groq" -> {
                    val base = if (config.provider == "groq") "https://api.groq.com/openai/v1" else "https://api.openai.com/v1"
                    val model = config.model.ifBlank { if (config.provider == "groq") "llama-3.3-70b-versatile" else "gpt-4o-mini" }
                    val messages = JSONArray()
                    messages.put(JSONObject().put("role", "system").put("content", system))
                    history.forEach { messages.put(JSONObject().put("role", it.role).put("content", it.text)) }
                    val body = JSONObject()
                        .put("model", model)
                        .put("messages", messages)
                        .put("temperature", 0.6)
                    val res = request(
                        "$base/chat/completions",
                        mapOf("Authorization" to "Bearer ${config.key}"),
                        body.toString(),
                    )
                    JSONObject(res).getJSONArray("choices").getJSONObject(0)
                        .getJSONObject("message").getString("content")
                }
                "gemini" -> {
                    val model = config.model.ifBlank { "gemini-2.0-flash" }
                    val contents = JSONArray()
                    history.forEach {
                        contents.put(
                            JSONObject()
                                .put("role", if (it.role == "assistant") "model" else "user")
                                .put("parts", JSONArray().put(JSONObject().put("text", it.text)))
                        )
                    }
                    val body = JSONObject()
                        .put(
                            "system_instruction",
                            JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system)))
                        )
                        .put("contents", contents)
                    val res = request(
                        "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=${config.key}",
                        emptyMap(),
                        body.toString(),
                    )
                    JSONObject(res).getJSONArray("candidates").getJSONObject(0)
                        .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
                }
                "claude" -> {
                    val model = config.model.ifBlank { "claude-3-5-haiku-latest" }
                    val messages = JSONArray()
                    history.forEach {
                        messages.put(JSONObject().put("role", if (it.role == "assistant") "assistant" else "user").put("content", it.text))
                    }
                    val body = JSONObject()
                        .put("model", model)
                        .put("max_tokens", 1024)
                        .put("system", system)
                        .put("messages", messages)
                    val res = request(
                        "https://api.anthropic.com/v1/messages",
                        mapOf("x-api-key" to config.key, "anthropic-version" to "2023-06-01"),
                        body.toString(),
                    )
                    JSONObject(res).getJSONArray("content").getJSONObject(0).getString("text")
                }
                else -> throw IllegalStateException("Unknown provider")
            }
        }

    /** Asks the AI for a short folder name from the apps inside it. */
    suspend fun suggestFolderName(config: AiConfig, labels: List<String>): String {
        val system = "You name app folders on an Android launcher. Reply with only a short folder name, " +
            "at most two words, no quotes, no period."
        val answer = chat(
            config,
            system,
            listOf(AiMessage("user", "Apps in the folder: ${labels.joinToString(", ")}")),
        )
        return answer.trim().trim('"', '\'', '.', '\n').take(28).ifBlank { labels.firstOrNull() ?: "Apps" }
    }
}

fun systemPrompt(): String {
    val apps = AppRepository.apps.take(120)
    val device = "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}"
    return buildString {
        appendLine("You are LumeAI, the assistant built into the Lume launcher on this Android phone.")
        appendLine("Device: $device.")
        appendLine("You can help with the phone and you can open apps.")
        appendLine("If the user asks to open an app, end your reply with a line exactly like: OPEN_APP: <app label>")
        appendLine("Installed apps: " + apps.joinToString(", ") { it.label })
        append("Answer briefly and in the user's language.")
    }
}

/** Splits a reply into visible text and an optional app to open. */
fun extractOpenApp(text: String): Pair<String, String?> {
    val lines = text.lines()
    val index = lines.indexOfLast { it.trim().startsWith("OPEN_APP:", ignoreCase = true) }
    if (index < 0) return text.trim() to null
    val label = lines[index].substringAfter(":", "").trim()
    val clean = lines.filterIndexed { i, _ -> i != index }.joinToString("\n").trim()
    return clean to label.ifEmpty { null }
}

fun resolveAppByLabel(label: String): InstalledApp? {
    val apps = AppRepository.apps
    val l = label.trim().lowercase()
    return apps.firstOrNull { it.label.lowercase() == l }
        ?: apps.firstOrNull { it.label.lowercase().startsWith(l) && l.isNotEmpty() }
}

// ---------------------------------------------------------------------- UI

@Composable
fun LumeAIApp(prefs: Prefs, store: PrefsStore, onClose: () -> Unit) {
    val s = LocalStrings.current
    val config = AiConfigStore.read(prefs)
    var setupOpen by remember { mutableStateOf(false) }
    val showSetup = setupOpen || config == null

    AppChrome(
        "LumeAI",
        onClose,
        trailing = {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .pressable { setupOpen = !setupOpen },
                contentAlignment = Alignment.Center,
            ) { LumeIcon(LIcon.SPARKLE, Color.White, Modifier.size(18.dp)) }
        },
    ) {
        if (showSetup) {
            AiSetupPanel(prefs, store, onDone = { setupOpen = false })
        } else {
            ChatPanel(config!!, onConfigure = { setupOpen = true })
        }
    }
}

@Composable
private fun AiSetupPanel(prefs: Prefs, store: PrefsStore, onDone: () -> Unit) {
    val s = LocalStrings.current
    val accent = LocalAccent.current
    var provider by remember { mutableStateOf(prefs.aiProvider.ifEmpty { "gemini" }) }
    var key by remember(provider) { mutableStateOf(AiConfigStore.keyFor(prefs, provider)) }
    var model by remember(provider) { mutableStateOf(if (prefs.aiProvider == provider) prefs.aiModel else "") }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Text(
            "LumeAI",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Collega un'AI con la tua API key: potrà rispondere, aiutarti con il telefono e nominare le cartelle.",
            fontSize = 13.5.sp,
            color = Color.White.copy(alpha = 0.6f),
            lineHeight = 19.sp,
        )
        Spacer(Modifier.height(20.dp))

        Text("Provider", fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f))
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            aiProviders.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (id, name) ->
                        val selected = provider == id
                        Row(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.07f))
                                .border(1.dp, if (selected) accent else Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                                .pressable(scaleDown = 0.96f) {
                                    provider = id
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) accent else Color.White.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) LumeIcon(LIcon.CHECK, Color(0xFF0C0C12), Modifier.size(12.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(name, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = Color.White)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("API key", fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f))
        Spacer(Modifier.height(8.dp))
        InputField(key, { key = it }, placeholder = "sk-…", password = true)
        Spacer(Modifier.height(6.dp))
        Text(
            "La chiave resta solo su questo telefono.",
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.4f),
        )

        Spacer(Modifier.height(16.dp))
        Text("Modello (opzionale)", fontSize = 12.sp, color = Color.White.copy(alpha = 0.5f))
        Spacer(Modifier.height(8.dp))
        InputField(model, { model = it }, placeholder = defaultModel(provider), password = false)

        Spacer(Modifier.height(24.dp))
        PillButton(s.t("apply"), onClick = {
            AiConfigStore.save(store, provider, key, model)
            onDone()
        })
        Spacer(Modifier.height(10.dp))
        if (AiConfigStore.keyFor(prefs, provider).isNotEmpty()) {
            PillButton(
                "Rimuovi chiave",
                primary = false,
                onClick = { AiConfigStore.clearKey(store, provider); key = "" },
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

private fun defaultModel(provider: String): String = when (provider) {
    "gemini" -> "gemini-2.0-flash"
    "groq" -> "llama-3.3-70b-versatile"
    "openai" -> "gpt-4o-mini"
    "claude" -> "claude-3-5-haiku-latest"
    else -> ""
}

@Composable
private fun InputField(value: String, onChange: (String) -> Unit, placeholder: String, password: Boolean) {
    val accent = LocalAccent.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(placeholder, fontSize = 14.sp, color = Color.White.copy(alpha = 0.35f))
        }
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
            cursorBrush = SolidColor(accent),
            visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ChatPanel(config: AiConfig, onConfigure: () -> Unit) {
    val context = LocalContext.current
    val accent = LocalAccent.current
    val scope = rememberCoroutineScope()
    var messages by remember { mutableStateOf(listOf<AiMessage>()) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, busy) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(if (busy) messages.size else messages.size - 1)
    }

    fun send(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || busy) return
        input = ""
        error = null
        messages = messages + AiMessage("user", clean)
        busy = true
        scope.launch {
            try {
                val history = messages
                val answer = AiClient.chat(config, systemPrompt(), history)
                val (visible, openApp) = extractOpenApp(answer)
                messages = messages + AiMessage("assistant", visible, openApp)
            } catch (e: Exception) {
                error = e.message ?: "Error"
            } finally {
                busy = false
            }
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(top = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.size(76.dp).clip(RoundedCornerShape(24.dp))
                                .background(Brush.linearGradient(listOf(accent, Color(0xFF8B5CF6)))),
                            contentAlignment = Alignment.Center,
                        ) { LumeIcon(LIcon.SPARKLE, Color.White, Modifier.size(34.dp)) }
                        Spacer(Modifier.height(14.dp))
                        Text("LumeAI", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Chiedimi del telefono, delle app o di quello che vedi. Posso anche aprirti le app.",
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.55f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp),
                        )
                        Spacer(Modifier.height(18.dp))
                        listOf("Apri WhatsApp", "Che telefono è questo?", "Cosa sai fare?").forEach { hint ->
                            Box(
                                Modifier
                                    .padding(vertical = 3.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .pressable { send(hint) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) { Text(hint, fontSize = 12.5.sp, color = Color.White.copy(alpha = 0.85f)) }
                        }
                    }
                }
            }
            items(messages, key = { it.hashCode() + messages.indexOf(it) }) { msg ->
                val app = msg.openApp?.let { resolveAppByLabel(it) }
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.role == "user") Alignment.End else Alignment.Start,
                ) {
                    Box(
                        Modifier
                            .widthInMax()
                            .clip(
                                RoundedCornerShape(
                                    topStart = 20.dp, topEnd = 20.dp,
                                    bottomStart = if (msg.role == "user") 20.dp else 6.dp,
                                    bottomEnd = if (msg.role == "user") 6.dp else 20.dp,
                                )
                            )
                            .background(if (msg.role == "user") accent else Color.White.copy(alpha = 0.10f))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            msg.text,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = if (msg.role == "user") Color(0xFF0C0C12) else Color.White,
                        )
                    }
                    if (app != null) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .pressable { launchIntent(context, app.launchIntent()) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RealAppIcon(app, 18.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Apri ${app.label}", fontSize = 12.5.sp, color = Color.White)
                        }
                    }
                }
            }
            if (busy) {
                item { TypingBubble() }
            }
            error?.let { err ->
                item {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x33FF5A5A))
                            .padding(12.dp)
                    ) {
                        Column {
                            Text(err, fontSize = 12.sp, color = Color(0xFFFFB4B4))
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Tocca ✦ in alto per cambiare provider o chiave.",
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(26.dp))
                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (input.isEmpty()) {
                    Text("Scrivi a LumeAI…", fontSize = 14.sp, color = Color.White.copy(alpha = 0.4f))
                }
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = SolidColor(accent),
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (busy || input.isBlank()) Color.White.copy(alpha = 0.10f) else accent)
                    .pressable(scaleDown = 0.92f) { send(input) },
                contentAlignment = Alignment.Center,
            ) {
                LumeIcon(LIcon.CHEVRON_RIGHT, if (busy || input.isBlank()) Color.White.copy(alpha = 0.4f) else Color(0xFF0C0C12), Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun TypingBubble() {
    val accent = LocalAccent.current
    val transition = rememberInfiniteTransition(label = "typing")
    Row(
        Modifier
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 6.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        repeat(3) { i ->
            val a by transition.animateFloat(
                0.25f, 1f,
                infiniteRepeatable(tween(500, delayMillis = i * 140, easing = LinearEasing), RepeatMode.Reverse),
                label = "dot$i",
            )
            Box(Modifier.size(7.dp).clip(CircleShape).background(accent.copy(alpha = a)))
        }
    }
}

// A tiny helper so bubbles can be wide but never leave the screen.
private fun Modifier.widthInMax(): Modifier = this.widthIn(max = 320.dp)
