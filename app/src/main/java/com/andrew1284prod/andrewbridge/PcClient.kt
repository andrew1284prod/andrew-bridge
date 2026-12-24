package com.andrew1284prod.andrewbridge

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.util.Locale
import java.util.concurrent.TimeUnit

private fun localized(ru: String, en: String): String =
    if (Locale.getDefault().language.startsWith("ru")) ru else en

class PcClient(val baseUrl: String, private val authHash: String = "") {

    companion object {
        private val HTTP: OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(180, TimeUnit.SECONDS)
            .build()

        const val BEACON_PORT = 47474
    }

    private fun buildUrl(path: String, vararg query: Pair<String, String>): String {
        val builder = baseUrl.trimEnd('/').toHttpUrl().newBuilder()
        builder.addPathSegments(path)
        for ((key, value) in query) {
            builder.addQueryParameter(key, value)
        }
        return builder.build().toString()
    }

    private fun applyAuth(builder: Request.Builder): Request.Builder =
        // Both header names on purpose: the new server reads
        // X-AndrewBridge-Auth, an older server build only understands
        // X-PcBridge-Auth. Sending both keeps either pairing working.
        if (authHash.isNotBlank()) {
            builder.header("X-AndrewBridge-Auth", authHash).header("X-PcBridge-Auth", authHash)
        } else {
            builder
        }

    private fun getJson(path: String, vararg query: Pair<String, String>): JSONObject {
        val request = applyAuth(Request.Builder().url(buildUrl(path, *query))).get().build()
        HTTP.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}: ${text.take(200)}")
            }
            return JSONObject(text)
        }
    }

    fun info(): PcInfo {
        val obj = getJson("api/info")
        return PcInfo(
            name = obj.optString("name", "ПК"),
            hostname = obj.optString("hostname", ""),
            user = obj.optString("user", ""),
            port = obj.optInt("port", 8787),
            version = obj.optInt("version", 1),
            apkDir = obj.optString("apkDir", ""),
            shareDir = obj.optString("shareDir", ""),
            inboxDir = obj.optString("inboxDir", ""),
            apkCount = obj.optInt("apkCount", 0),
            shareCount = obj.optInt("shareCount", 0),
            inboxCount = obj.optInt("inboxCount", 0),
            diskFree = obj.optLong("diskFree", 0L),
            primaryIp = obj.optString("primaryIp", ""),
            clipboardTool = obj.optString("clipboardTool", ""),
            notifyTool = obj.optString("notifyTool", ""),
            nick = obj.optString("nick", ""),
            build = obj.optInt("build", 0),
            buildName = obj.optString("buildName", ""),
            platform = obj.optString("platform", obj.optString("os", "")),
            authRequired = obj.optBoolean("authRequired", false)
        )
    }

    private fun postJson(path: String, obj: JSONObject): JSONObject {
        val body = obj.toString().toRequestBody("application/json".toMediaType())
        val request = applyAuth(Request.Builder().url(buildUrl(path))).post(body).build()
        HTTP.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}: ${text.take(200)}")
            }
            return if (text.isBlank()) JSONObject() else JSONObject(text)
        }
    }

    fun sendNotification(app: String, title: String, text: String) {
        val obj = JSONObject()
        obj.put("app", app)
        obj.put("title", title)
        obj.put("text", text)
        postJson("api/notify", obj)
    }

    fun pushNotification(title: String, text: String) {
        val obj = JSONObject()
        obj.put("title", title)
        obj.put("text", text)
        postJson("api/push", obj)
    }

    fun fetchOutbox(afterId: Int, waitSec: Int = 0): List<InboxMessage> {
        val pairs = if (waitSec > 0) {
            arrayOf("after" to afterId.toString(), "wait" to waitSec.toString())
        } else {
            arrayOf("after" to afterId.toString())
        }
        val arr = getJson("api/outbox", *pairs).optJSONArray("messages")
            ?: return emptyList()
        val result = mutableListOf<InboxMessage>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(
                InboxMessage(
                    id = obj.optInt("id", 0),
                    title = obj.optString("title", ""),
                    text = obj.optString("text", ""),
                    time = obj.optLong("time", 0L)
                )
            )
        }
        return result
    }

    fun screenSnapshot(quality: Int = 55, maxWidth: Int = 1280): ByteArray =
        getBytes("api/screen/snapshot", "quality" to quality.toString(), "maxWidth" to maxWidth.toString())

    // Long-poll one pumped frame: the server holds the request until a frame
    // newer than `since` is captured (or waitMs elapses -> 204/null bytes).
    // Older servers ignore the params and just return a fresh frame per call.
    fun screenFrame(
        since: Long,
        waitMs: Int,
        fps: Int,
        quality: Int = 55,
        maxWidth: Int = 1280
    ): Pair<Long, ByteArray?> {
        val request = applyAuth(
            Request.Builder().url(
                buildUrl(
                    "api/screen/snapshot",
                    "since" to since.toString(),
                    "wait" to waitMs.toString(),
                    "fps" to fps.toString(),
                    "quality" to quality.toString(),
                    "maxWidth" to maxWidth.toString()
                )
            )
        ).get().build()
        HTTP.newCall(request).execute().use { response ->
            val seq = response.header("X-Frame-Seq")?.toLongOrNull() ?: since
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val bytes = response.body?.bytes()
            return seq to bytes?.takeIf { it.isNotEmpty() }
        }
    }

    fun mouseMove(dx: Int, dy: Int, smoothMs: Int = 0) {
        val obj = JSONObject()
        obj.put("action", "move")
        obj.put("dx", dx)
        obj.put("dy", dy)
        if (smoothMs > 0) obj.put("smoothMs", smoothMs)
        postJson("api/input/mouse", obj)
    }

    fun mouseClick(button: String = "left") {
        val obj = JSONObject()
        obj.put("action", "click")
        obj.put("button", button)
        postJson("api/input/mouse", obj)
    }

    fun mouseDown(button: String = "left") {
        val obj = JSONObject()
        obj.put("action", "down")
        obj.put("button", button)
        postJson("api/input/mouse", obj)
    }

    fun mouseUp(button: String = "left") {
        val obj = JSONObject()
        obj.put("action", "up")
        obj.put("button", button)
        postJson("api/input/mouse", obj)
    }

    fun mouseScroll(steps: Int) {
        val obj = JSONObject()
        obj.put("action", "scroll")
        obj.put("steps", steps)
        postJson("api/input/mouse", obj)
    }

    fun sendText(text: String) {
        val obj = JSONObject()
        obj.put("text", text)
        postJson("api/input/key", obj)
    }

    fun sendKey(key: String, modifiers: List<String> = emptyList(), action: String = "press") {
        val obj = JSONObject()
        obj.put("key", key)
        obj.put("action", action)
        if (modifiers.isNotEmpty()) {
            val arr = org.json.JSONArray()
            modifiers.forEach { arr.put(it) }
            obj.put("modifiers", arr)
        }
        postJson("api/input/key", obj)
    }

    fun getClipboard(): PcClipboard {
        val obj = getJson("api/clipboard")
        return PcClipboard(
            text = obj.optString("text", ""),
            origin = obj.optString("origin", ""),
            updatedAt = obj.optLong("updatedAt", 0L),
            version = obj.optLong("version", 0L),
            changed = obj.optBoolean("changed", false)
        )
    }

    /** Long-poll: blocks server-side until the clipboard version moves past [since]. */
    fun clipboardWait(since: Long, timeoutSec: Int = 25): PcClipboard {
        val obj = getJson(
            "api/clipboard/wait",
            "since" to since.toString(),
            "timeout" to timeoutSec.toString()
        )
        return PcClipboard(
            text = obj.optString("text", ""),
            origin = obj.optString("origin", ""),
            updatedAt = obj.optLong("updatedAt", 0L),
            version = obj.optLong("version", since),
            changed = obj.optBoolean("changed", false)
        )
    }

    fun setClipboard(text: String): Boolean {
        val obj = JSONObject()
        obj.put("text", text)
        return postJson("api/clipboard", obj).optBoolean("applied", false)
    }

    fun listApps(all: Boolean = false): List<RemoteApp> {
        val arr = if (all) getJson("api/apps", "all" to "1").optJSONArray("apps") else getJson("api/apps").optJSONArray("apps")
        val list = arr ?: return emptyList()
        val result = mutableListOf<RemoteApp>()
        for (i in 0 until list.length()) {
            val obj = list.optJSONObject(i) ?: continue
            result.add(
                RemoteApp(
                    id = obj.optString("id", ""),
                    name = obj.optString("name", ""),
                    available = obj.optBoolean("available", false)
                )
            )
        }
        return result
    }

    fun mediaControl(action: String): JSONObject {
        val obj = JSONObject()
        obj.put("action", action)
        return postJson("api/media", obj)
    }

    fun mediaSeek(positionSec: Double): JSONObject {
        val obj = JSONObject()
        obj.put("action", "seek")
        obj.put("positionSec", positionSec)
        return postJson("api/media", obj)
    }

    fun powerControl(action: String): Boolean {
        val obj = JSONObject()
        obj.put("action", action)
        return postJson("api/power", obj).optBoolean("ok", false)
    }

    fun launchApp(appId: String): Boolean {
        val obj = JSONObject()
        obj.put("app", appId)
        return postJson("api/launch", obj).optBoolean("ok", false)
    }

    fun mediaState(): MediaStateInfo {
        val obj = getJson("api/media/state")
        val arr = obj.optJSONArray("players")
        val players = mutableListOf<MediaPlayerInfo>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val p = arr.optJSONObject(i) ?: continue
                players.add(
                    MediaPlayerInfo(
                        id = p.optString("id", ""),
                        title = p.optString("title", ""),
                        artist = p.optString("artist", ""),
                        album = p.optString("album", ""),
                        status = p.optString("status", "Unknown"),
                        positionUs = p.optLong("positionUs", 0L),
                        lengthUs = p.optLong("lengthUs", 0L),
                        url = p.optString("url", ""),
                        isYouTube = p.optBoolean("isYouTube", false),
                        rate = p.optDouble("rate", 1.0).toFloat()
                    )
                )
            }
        }
        val volume = obj.optDouble("volume", -1.0).toFloat()
        return MediaStateInfo(
            players = players,
            volume = if (volume < 0f) 0f else volume,
            muted = obj.optBoolean("muted", false)
        )
    }

    fun setVolume(volume: Float): Boolean {
        val obj = JSONObject()
        obj.put("volume", volume.toDouble())
        return postJson("api/media/volume", obj).optBoolean("ok", false)
    }

    fun setMuted(muted: Boolean): Boolean {
        val obj = JSONObject()
        obj.put("muted", muted)
        return postJson("api/media/volume", obj).optBoolean("ok", false)
    }

    fun monitor(): PcMonitor {
        val obj = getJson("api/monitor")
        val tempsArr = obj.optJSONArray("temps")
        val temps = mutableListOf<TempReading>()
        if (tempsArr != null) {
            for (i in 0 until tempsArr.length()) {
                val t = tempsArr.optJSONObject(i) ?: continue
                temps.add(TempReading(t.optString("name", "?"), t.optDouble("celsius", 0.0).toFloat()))
            }
        }
        val gpusArr = obj.optJSONArray("gpus")
        val gpus = mutableListOf<GpuReading>()
        if (gpusArr != null) {
            for (i in 0 until gpusArr.length()) {
                val g = gpusArr.optJSONObject(i) ?: continue
                gpus.add(
                    GpuReading(
                        vendor = g.optString("vendor", ""),
                        name = g.optString("name", "GPU"),
                        usagePercent = if (g.has("usagePercent") && !g.isNull("usagePercent")) g.optDouble("usagePercent").toFloat() else null,
                        tempC = if (g.has("tempC") && !g.isNull("tempC")) g.optDouble("tempC").toFloat() else null,
                        memUsedMb = if (g.has("memUsedMb") && !g.isNull("memUsedMb")) g.optInt("memUsedMb") else null,
                        memTotalMb = if (g.has("memTotalMb") && !g.isNull("memTotalMb")) g.optInt("memTotalMb") else null,
                        memPercent = if (g.has("memPercent") && !g.isNull("memPercent")) g.optDouble("memPercent").toFloat() else null
                    )
                )
            }
        }
        return PcMonitor(
            cpuPercent = obj.optDouble("cpuPercent", 0.0).toFloat(),
            load1 = obj.optDouble("load1", 0.0),
            load5 = obj.optDouble("load5", 0.0),
            load15 = obj.optDouble("load15", 0.0),
            memPercent = obj.optDouble("memPercent", 0.0).toFloat(),
            memTotalKb = obj.optLong("memTotalKb", 0L),
            memUsedKb = obj.optLong("memUsedKb", 0L),
            swapPercent = obj.optDouble("swapPercent", 0.0).toFloat(),
            diskPercent = obj.optDouble("diskPercent", 0.0).toFloat(),
            diskFree = obj.optLong("diskFree", 0L),
            uptimeSec = obj.optLong("uptimeSec", 0L),
            processCount = obj.optInt("processCount", 0),
            temps = temps,
            gpus = gpus,
            netIface = obj.optString("netIface", ""),
            netRxBps = obj.optLong("netRxBps", 0L),
            netTxBps = obj.optLong("netTxBps", 0L)
        )
    }

    fun listTerminalSessions(): List<TerminalSessionInfo> {
        val arr = getJson("api/terminal/sessions").optJSONArray("sessions") ?: return emptyList()
        val result = mutableListOf<TerminalSessionInfo>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(parseTerminalSession(obj))
        }
        return result
    }

    fun createTerminalSession(): TerminalSessionInfo {
        val obj = JSONObject()
        obj.put("cols", 100)
        obj.put("rows", 30)
        val sessionObj = postJson("api/terminal/sessions", obj).optJSONObject("session")
            ?: throw IOException(localized("Сервер не создал терминальную сессию", "Server did not create a terminal session"))
        return parseTerminalSession(sessionObj)
    }

    private fun parseTerminalSession(obj: JSONObject) = TerminalSessionInfo(
        id = obj.optString("id", ""),
        alive = obj.optBoolean("alive", false),
        createdAt = obj.optLong("createdAt", 0L),
        shell = obj.optString("shell", ""),
        pid = obj.optInt("pid", 0)
    )

    fun terminalOutput(sessionId: String, after: Long, waitSec: Int = 0): TerminalOutput {
        val obj = if (waitSec > 0) {
            getJson("api/terminal/output", "id" to sessionId, "after" to after.toString(), "wait" to waitSec.toString())
        } else {
            getJson("api/terminal/output", "id" to sessionId, "after" to after.toString())
        }
        return TerminalOutput(
            text = obj.optString("output", ""),
            cursor = obj.optLong("cursor", after),
            reset = obj.optBoolean("reset", false),
            alive = obj.optBoolean("alive", false)
        )
    }

    fun terminalInput(sessionId: String, data: String): Boolean {
        val obj = JSONObject()
        obj.put("id", sessionId)
        obj.put("data", data)
        return postJson("api/terminal/input", obj).optBoolean("ok", false)
    }

    fun terminalResize(sessionId: String, cols: Int, rows: Int) {
        val obj = JSONObject()
        obj.put("id", sessionId)
        obj.put("cols", cols)
        obj.put("rows", rows)
        postJson("api/terminal/resize", obj)
    }

    fun closeTerminalSession(sessionId: String): Boolean {
        val obj = JSONObject()
        obj.put("id", sessionId)
        return postJson("api/terminal/close", obj).optBoolean("closed", false)
    }

    fun inputMouse(action: String, dx: Int = 0, dy: Int = 0, button: String = "left", steps: Int = 0): Boolean {
        val obj = JSONObject()
        obj.put("action", action)
        obj.put("dx", dx)
        obj.put("dy", dy)
        obj.put("button", button)
        obj.put("steps", steps)
        return postJson("api/input/mouse", obj).optBoolean("ok", false)
    }

    fun inputKeyText(text: String): Boolean {
        val obj = JSONObject()
        obj.put("text", text)
        return postJson("api/input/key", obj).optBoolean("ok", false)
    }

    fun inputKey(key: String, modifiers: List<String> = emptyList()): Boolean {
        val obj = JSONObject()
        obj.put("key", key)
        val arr = JSONArray()
        modifiers.forEach { arr.put(it) }
        obj.put("modifiers", arr)
        return postJson("api/input/key", obj).optBoolean("ok", false)
    }

    fun gamepadState(axes: Map<String, Float>, buttons: Map<String, Boolean>): Boolean {
        val obj = JSONObject()
        val axesObj = JSONObject()
        axes.forEach { (name, value) -> axesObj.put(name, value.toDouble()) }
        val buttonsObj = JSONObject()
        buttons.forEach { (name, pressed) -> buttonsObj.put(name, pressed) }
        obj.put("axes", axesObj)
        obj.put("buttons", buttonsObj)
        return postJson("api/input/gamepad", obj).optBoolean("ok", false)
    }



    fun rumbleEvents(after: Long, waitSec: Int = 0): RumblePoll {
        val obj = if (waitSec > 0) {
            getJson("api/gamepad/rumble", "after" to after.toString(), "wait" to waitSec.toString())
        } else {
            getJson("api/gamepad/rumble", "after" to after.toString())
        }
        val arr = obj.optJSONArray("events")
        val events = mutableListOf<RumbleEvent>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val e = arr.optJSONObject(i) ?: continue
                events.add(
                    RumbleEvent(
                        seq = e.optLong("seq", 0L),
                        strong = e.optInt("strong", 0),
                        weak = e.optInt("weak", 0),
                        durationMs = e.optInt("durationMs", 0),
                        action = e.optString("action", "start"),
                        effectId = e.optInt("effect", 0),
                        effectType = e.optInt("effectType", 0x50),
                        waveform = e.optInt("waveform", 0),
                        periodMs = e.optInt("periodMs", 0),
                        magnitude = e.optInt("magnitude", 0),
                        offset = e.optInt("offset", 0),
                        phase = e.optInt("phase", 0),
                        level = e.optInt("level", 0),
                        startLevel = e.optInt("startLevel", 0),
                        endLevel = e.optInt("endLevel", 0),
                        attackMs = e.optInt("attackMs", 0),
                        attackLevel = e.optInt("attackLevel", 0),
                        fadeMs = e.optInt("fadeMs", 0),
                        fadeLevel = e.optInt("fadeLevel", 0),
                        delayMs = e.optInt("delayMs", 0),
                        direction = e.optInt("direction", 0)
                    )
                )
            }
        }
        return RumblePoll(events = events, seq = obj.optLong("seq", after))
    }

    fun execCommand(command: String): ExecResult {
        val obj = JSONObject()
        obj.put("command", command)
        val response = postJson("api/exec", obj)
        return ExecResult(
            code = response.optInt("code", -1),
            output = response.optString("output", "")
        )
    }

    fun listNotes(): List<BridgeNote> {
        val arr = getJson("api/notes").optJSONArray("notes") ?: return emptyList()
        val result = mutableListOf<BridgeNote>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(parseNote(obj))
        }
        return result
    }

    fun saveNote(
        id: String?,
        title: String,
        text: String,
        pinned: Boolean = false,
        archived: Boolean = false,
        tags: List<String> = emptyList()
    ): BridgeNote {
        val obj = JSONObject()
        obj.put("id", id ?: "")
        obj.put("title", title)
        obj.put("text", text)
        obj.put("pinned", pinned)
        obj.put("archived", archived)
        val tagsArr = JSONArray()
        tags.forEach { tagsArr.put(it) }
        obj.put("tags", tagsArr)
        val noteObj = postJson("api/notes", obj).optJSONObject("note")
            ?: throw IOException(localized("Сервер не вернул заметку", "Server did not return the note"))
        return parseNote(noteObj)
    }

    fun deleteNote(id: String): Boolean {
        val obj = JSONObject()
        obj.put("id", id)
        return postJson("api/notes/delete", obj).optBoolean("deleted", false)
    }

    fun duplicateNote(id: String): BridgeNote {
        val obj = JSONObject()
        obj.put("id", id)
        val noteObj = postJson("api/notes/duplicate", obj).optJSONObject("note")
            ?: throw IOException(localized("Сервер не вернул копию заметки", "Server did not return the note copy"))
        return parseNote(noteObj)
    }

    fun deleteNoteAttachment(noteId: String, attachmentId: String): Boolean {
        val obj = JSONObject()
        obj.put("noteId", noteId)
        obj.put("attachmentId", attachmentId)
        return postJson("api/notes/attachments/delete", obj).optBoolean("deleted", false)
    }

    fun noteAttachmentBytes(noteId: String, attachmentId: String): ByteArray =
        getBytes("api/note-attachment", "note" to noteId, "attachment" to attachmentId)

    fun uploadNoteAttachment(noteId: String, file: File, fileName: String, contentType: String): JSONObject {
        val mediaType = contentType.ifBlank { "application/octet-stream" }.toMediaType()
        val body = object : RequestBody() {
            override fun contentType() = mediaType
            override fun contentLength(): Long = file.length()
            override fun writeTo(sink: BufferedSink) {
                file.inputStream().use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        sink.write(buffer, 0, read)
                    }
                }
                sink.flush()
            }
        }
        val request = applyAuth(Request.Builder())
            .url(
                buildUrl(
                    "api/notes/attachments/upload",
                    "note" to noteId,
                    "filename" to fileName,
                    "contentType" to contentType
                )
            )
            .post(body)
            .build()
        HTTP.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}: ${text.take(200)}")
            }
            return JSONObject(text)
        }
    }

    private fun parseNote(obj: JSONObject): BridgeNote {
        val tagsArr = obj.optJSONArray("tags")
        val tags = mutableListOf<String>()
        if (tagsArr != null) {
            for (i in 0 until tagsArr.length()) {
                tagsArr.optString(i).takeIf { it.isNotBlank() }?.let { tags.add(it) }
            }
        }
        val attsArr = obj.optJSONArray("attachments")
        val attachments = mutableListOf<NoteAttachment>()
        if (attsArr != null) {
            for (i in 0 until attsArr.length()) {
                val att = attsArr.optJSONObject(i) ?: continue
                attachments.add(
                    NoteAttachment(
                        id = att.optString("id", ""),
                        name = att.optString("name", "file.bin"),
                        size = att.optLong("size", 0L),
                        contentType = att.optString("contentType", "application/octet-stream")
                    )
                )
            }
        }
        return BridgeNote(
            id = obj.optString("id", ""),
            title = obj.optString("title", ""),
            text = obj.optString("text", ""),
            createdAt = obj.optLong("createdAt", 0L),
            updatedAt = obj.optLong("updatedAt", 0L),
            pinned = obj.optBoolean("pinned", false),
            archived = obj.optBoolean("archived", false),
            tags = tags,
            attachments = attachments
        )
    }

    fun ping(): Boolean = try {
        info()
        true
    } catch (e: Exception) {
        false
    }

    fun listApks(): List<RemoteFile> = parseFiles(getJson("api/apks").optJSONArray("files"))

    fun listFiles(source: String, path: String): List<RemoteFile> =
        parseFiles(getJson("api/files", "source" to source, "path" to path).optJSONArray("files"))

    private fun parseFiles(arr: JSONArray?): List<RemoteFile> {
        if (arr == null) return emptyList()
        val result = mutableListOf<RemoteFile>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            result.add(
                RemoteFile(
                    name = obj.optString("name"),
                    path = obj.optString("path"),
                    size = obj.optLong("size", 0L),
                    modified = obj.optLong("modified", 0L),
                    isDir = obj.optBoolean("isDir", false),
                    duration = obj.optLong("duration", 0L),
                    packageName = obj.optString("packageName", ""),
                    versionCode = obj.optLong("versionCode", 0L),
                    versionName = obj.optString("versionName", "")
                )
            )
        }
        return result
    }

    fun download(source: String, path: String, dest: File, onProgress: (Float) -> Unit) {
        val request = applyAuth(Request.Builder())
            .url(buildUrl("api/download", "source" to source, "path" to path))
            .get()
            .build()
        HTTP.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }
            val body = response.body ?: throw IOException(localized("Пустой ответ сервера", "Empty server response"))
            dest.parentFile?.mkdirs()
            var downloaded = 0L
            val total = body.contentLength()
            body.byteStream().use { input ->
                dest.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0) {
                            onProgress(downloaded.toFloat() / total.toFloat())
                        }
                    }
                }
            }
            onProgress(1f)
        }
    }

    private fun getBytes(endpoint: String, vararg query: Pair<String, String>): ByteArray {
        val request = applyAuth(Request.Builder().url(buildUrl(endpoint, *query))).get().build()
        HTTP.newCall(request).execute().use { response ->
            val body = response.body ?: throw IOException(localized("Пустой ответ сервера", "Empty server response"))
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}")
            }
            return body.bytes()
        }
    }

    fun downloadBytes(source: String, path: String): ByteArray =
        getBytes("api/download", "source" to source, "path" to path)

    fun thumbnailBytes(source: String, path: String): ByteArray =
        getBytes("api/thumbnail", "source" to source, "path" to path)

    fun deleteRemote(source: String, path: String) {
        val obj = JSONObject()
        obj.put("source", source)
        obj.put("path", path)
        postJson("api/delete", obj)
    }

    fun createFolder(source: String, path: String, name: String) {
        val obj = JSONObject()
        obj.put("source", source)
        obj.put("path", path)
        obj.put("name", name)
        postJson("api/files/mkdir", obj)
    }

    fun moveRemote(source: String, path: String, toDir: String): String {
        val obj = JSONObject()
        obj.put("source", source)
        obj.put("path", path)
        obj.put("toDir", toDir)
        return postJson("api/move", obj).optString("path", path)
    }

    fun renameRemote(source: String, path: String, newName: String): String {
        val obj = JSONObject()
        obj.put("source", source)
        obj.put("path", path)
        obj.put("newName", newName)
        return postJson("api/rename", obj).optString("path", path)
    }

    fun writeText(source: String, path: String, text: String) {
        val obj = JSONObject()
        obj.put("source", source)
        obj.put("path", path)
        obj.put("text", text)
        postJson("api/write", obj)
    }

    fun upload(file: File, fileName: String, subdir: String = "", onProgress: (Float) -> Unit): String {
        val mediaType = "application/octet-stream".toMediaType()
        val body = object : RequestBody() {
            override fun contentType() = mediaType
            override fun contentLength(): Long = file.length()
            override fun writeTo(sink: BufferedSink) {
                var sent = 0L
                file.inputStream().use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        sink.write(buffer, 0, read)
                        sent += read
                        if (file.length() > 0) {
                            onProgress(sent.toFloat() / file.length().toFloat())
                        }
                    }
                }
                sink.flush()
            }
        }
        val request = applyAuth(Request.Builder())
            .url(buildUrl("api/upload", "filename" to fileName, "path" to subdir))
            .post(body)
            .build()
        HTTP.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code}: ${text.take(200)}")
            }
            return JSONObject(text).optString("savedAs", fileName)
        }
    }
}

class PcDiscovery(private val onFound: (DiscoveredPc) -> Unit) {
    @Volatile
    private var running = false
    private var socket: DatagramSocket? = null
    private var thread: Thread? = null

    fun start() {
        if (running) return
        running = true
        thread = Thread {
            try {
                val sock = DatagramSocket(null).apply {
                    reuseAddress = true
                    bind(InetSocketAddress(PcClient.BEACON_PORT))
                }
                socket = sock
                val buffer = ByteArray(2048)
                while (running) {
                    val packet = DatagramPacket(buffer, buffer.size)
                    try {
                        sock.receive(packet)
                    } catch (e: Exception) {
                        if (running) continue else break
                    }
                    try {
                        val text = String(packet.data, packet.offset, packet.length, Charsets.UTF_8)
                        val obj = JSONObject(text)
                        if (obj.optString("app") == "andrewbridge" || obj.optString("app") == "pcbridge") {
                            val name = obj.optString("name").ifBlank { "ПК" }
                            val nick = obj.optString("nick", "").ifBlank { name }
                            val platform = obj.optString("platform", "")
                            val port = obj.optInt("port", 8787)
                            val address = packet.address?.hostAddress
                            if (!address.isNullOrBlank()) {
                                onFound(DiscoveredPc(name = name, address = address, port = port, nick = nick, platform = platform))
                            }
                        }
                    } catch (e: Exception) {
                        // ignore malformed packets
                    }
                }
            } catch (e: Exception) {
                // socket closed on stop or bind failed; discovery just stays silent
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running = false
        try {
            socket?.close()
        } catch (e: Exception) {
            // ignore
        }
        thread?.interrupt()
        socket = null
        thread = null
    }
}
