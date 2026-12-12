package moe.susil.sonora.data.sources.module

import android.content.res.AssetManager
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import moe.susil.sonora.data.sources.readBounded
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import org.mozilla.javascript.Context
import org.mozilla.javascript.ContextFactory
import org.mozilla.javascript.LambdaFunction
import org.mozilla.javascript.Script
import org.mozilla.javascript.ScriptableObject

/** Hosts only the bundled search and audio hooks. The script gets no filesystem or Android APIs. */
internal class BundledAudioExtension(
    assets: AssetManager,
    private val filename: String,
    private val mornye: Boolean,
) {
    private val pkg by lazy {
        val files = mutableMapOf<String, String>()
        val entrypoint = if (mornye) "index.js" else "main.js"
        ZipInputStream(assets.open("audio-extensions/$filename")).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == entrypoint || entry.name == "manifest.json") {
                    files[entry.name] = readBounded(zip, ModuleSandboxPolicy.MAX_MODULE_BYTES).decodeToString()
                }
            }
        }
        val manifest = JSONObject(files.getValue("manifest.json"))
        val actions = manifest.optJSONArray("actions")
        val hosts = if (mornye) {
            manifest.optJSONObject("permissions")?.optJSONArray("network").strings()
        } else {
            (0 until (actions?.length() ?: 0)).flatMap { index ->
                val action = actions?.optJSONObject(index)
                if (action?.optString("name") == "network") action.optJSONArray("hosts").strings() else emptyList()
            }
        }.filter { it != "*" }
        Package(files.getValue(entrypoint), manifest.optJSONArray("settings"), hosts)
    }

    private val store = mutableMapOf<String, String>()
    private val factory = ScriptFactory()
    private var compiled: Script? = null

    suspend fun call(
        method: String,
        args: JSONArray,
        settingOverrides: Map<String, String> = emptyMap(),
    ): String = runInterruptible(Dispatchers.IO) {
        factory.call { cx ->
            val scope = cx.initSafeStandardObjects()
            fun bind(name: String, action: (String) -> String) {
                ScriptableObject.putProperty(scope, name, LambdaFunction(scope, name, 1) { _, _, _, inputs ->
                    action(inputs.firstOrNull()?.let(Context::toString).orEmpty())
                })
            }
            val settings = JSONObject()
            pkg.settings?.let { fields ->
                for (i in 0 until fields.length()) {
                    val field = fields.optJSONObject(i) ?: continue
                    if (field.has("default")) settings.put(field.optString("key"), field.get("default"))
                }
            }
            if (mornye) settings.put("lang", "english")
            if (filename == "lossless-flac.zip") {
                settings.put("strict_match", true)
                settings.put("pool_enabled", false)
            }
            for ((key, value) in settingOverrides) {
                settings.put(key, value)
            }

            bind("__hostSettings") { settings.toString() }
            bind("__hostHttp") { query -> fetch(JSONObject(query)) }
            bind("__hostCrypto") { raw ->
                val input = JSONArray(raw)
                val bytes = input.getString(1).toByteArray(StandardCharsets.UTF_8)
                when (input.getString(0)) {
                    "base64Encode" -> java.util.Base64.getEncoder().encodeToString(bytes)
                    "base64Decode" -> java.util.Base64.getDecoder().decode(bytes).decodeToString()
                    "md5", "sha256" -> {
                        val algorithm = if (input.getString(0) == "md5") "MD5" else "SHA-256"
                        MessageDigest.getInstance(algorithm).digest(bytes).joinToString("") { "%02x".format(it) }
                    }
                    else -> error("Unsupported calculation")
                }
            }
            bind("__hostStorage") { raw ->
                val input = JSONArray(raw)
                val key = input.getString(1).take(256)
                synchronized(store) {
                    when (input.getString(0)) {
                        "get" -> store[key] ?: "null"
                        "remove" -> { store.remove(key); "null" }
                        "set" -> {
                            val value = input.getString(2)
                            if (value.length <= 32_000 && (key in store || store.size < 64)) store[key] = value
                            "null"
                        }
                        else -> "null"
                    }
                }
            }
            cx.evaluateString(scope, PRELUDE, "audio-host.js", 1, null)
            val script = synchronized(this) {
                compiled ?: cx.compileString(pkg.script, filename, 1, null).also { compiled = it }
            }
            script.exec(cx, scope)
            ScriptableObject.putProperty(scope, "__method", method)
            ScriptableObject.putProperty(scope, "__args", args.toString())
            ScriptableObject.putProperty(scope, "__mornye", mornye)
            Context.toString(cx.evaluateString(scope, INVOKE, "audio-hook.js", 1, null))
        }
    }

    private fun fetch(options: JSONObject): String {
        val url = options.optString("url").toHttpUrlOrNull() ?: return failure()
        if (url.scheme != "https" || url.username.isNotEmpty() || url.password.isNotEmpty() ||
            !ModuleSandboxPolicy.allowsDestination(url.toString(), PUBLIC_BASE) ||
            pkg.hosts.none { pattern ->
                url.host == pattern || (pattern.startsWith("*.") && url.host.endsWith(pattern.drop(1)))
            }
        ) return failure()

        val verb = options.optString("method", "GET").uppercase()
        if (verb !in setOf("GET", "POST", "HEAD")) return failure()
        val request = Request.Builder().url(url)
        options.optJSONObject("headers")?.let { headers ->
            for (name in headers.keys()) {
                if (name.lowercase() !in FORBIDDEN_HEADERS) {
                    request.header(name, headers.optString(name))
                }
            }
        }
        val body = if (verb == "POST") {
            options.optString("body").toRequestBody(request.build().header("Content-Type")?.toMediaTypeOrNull())
        } else null
        request.method(verb, body)
        return try {
            val timeout = options.optLong("timeout", 5_000).coerceIn(500, 15_000)
            val call = HTTP.newCall(request.build())
            call.timeout().timeout(timeout, TimeUnit.MILLISECONDS)
            call.execute().use { response ->
                val text = readBounded(response.body.byteStream(), ModuleSandboxPolicy.MAX_RESPONSE_BYTES)
                    .decodeToString()
                JSONObject().put("status", response.code).put("statusCode", response.code)
                    .put("ok", response.isSuccessful).put("body", text)
                    .put("headers", JSONObject(response.headers.toMultimap().mapValues { it.value.joinToString(", ") }))
                    .toString()
            }
        } catch (_: java.io.IOException) {
            failure()
        }
    }

    private fun failure(): String = """{"status":0,"statusCode":0,"ok":false,"body":"","headers":{}}"""

    private fun JSONArray?.strings(): List<String> =
        (0 until (this?.length() ?: 0)).mapNotNull { index -> this?.optString(index)?.takeIf(String::isNotEmpty) }

    private data class Package(val script: String, val settings: JSONArray?, val hosts: List<String>)

    private class LimitedContext(factory: ContextFactory) : Context(factory) {
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(25)
    }

    private class ScriptFactory : ContextFactory() {
        override fun makeContext(): Context = LimitedContext(this).apply {
            isInterpretedMode = true
            languageVersion = Context.VERSION_ES6
            instructionObserverThreshold = 5_000
            setMaximumInterpreterStackDepth(800)
            setClassShutter { false }
        }

        override fun observeInstructionCount(cx: Context, instructionCount: Int) {
            if (Thread.currentThread().isInterrupted || System.nanoTime() >= (cx as LimitedContext).deadline) {
                throw ScriptTimeout()
            }
        }
    }

    private class ScriptTimeout : RuntimeException("Audio extension timed out")

    private companion object {
        const val PUBLIC_BASE = "https://example.com"
        val FORBIDDEN_HEADERS = setOf("host", "cookie", "connection", "content-length", "transfer-encoding", "proxy-authorization")
        val HTTP = OkHttpClient.Builder().dns(SandboxDns(allowPrivate = false))
            .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).build()
        val PRELUDE = """
            var __hooks = Object.create(null);
            var __extension = null;
            var __settings = JSON.parse(__hostSettings());
            var registerExtension = function(value) { __extension = value; };
            var __noop = function() {};
            var log = {debug:__noop, info:__noop, warn:__noop, error:__noop};
            var storage = {
                get:function(key) { return JSON.parse(__hostStorage(JSON.stringify(['get', String(key)]))); },
                set:function(key, value) { __hostStorage(JSON.stringify(['set', String(key), JSON.stringify(value)])); },
                remove:function(key) { __hostStorage(JSON.stringify(['remove', String(key)])); }
            };
            var http = {get:function(url, headers) {
                return JSON.parse(__hostHttp(JSON.stringify({url:url, headers:headers || {}})));
            }};
            var myspoti = {
                features:['audio.expires','audio.quality'],
                provide:function(hook, fn) { __hooks[hook] = fn; },
                on:__noop, log:__noop, notify:__noop,
                storage:storage,
                settings:{get:function(key) { return __settings[key]; }},
                query:function(obj) { return Object.keys(obj).map(function(key) {
                    return encodeURIComponent(key) + '=' + encodeURIComponent(obj[key]);
                }).join('&'); },
                http:{
                    get:function(url, options) {
                        var req = options || {};
                        req.url = url; req.method = 'GET';
                        return this.request(req);
                    },
                    request:function(options) {
                        var response = JSON.parse(__hostHttp(JSON.stringify(options)));
                        response.json = function() { return JSON.parse(response.body); };
                        return response;
                    }
                },
                util:{
                    md5:function(v) { return __hostCrypto(JSON.stringify(['md5', String(v)])); },
                    sha256:function(v) { return __hostCrypto(JSON.stringify(['sha256', String(v)])); },
                    base64Encode:function(v) { return __hostCrypto(JSON.stringify(['base64Encode', String(v)])); },
                    base64Decode:function(v) { return __hostCrypto(JSON.stringify(['base64Decode', String(v)])); }
                }
            };
        """.trimIndent()
        val INVOKE = """
            JSON.stringify((function() {
                var handler = __mornye ? __extension : __hooks;
                if (!handler) throw new Error('Audio extension did not register');
                if (__method === 'probe') {
                    return typeof handler[__mornye ? 'getDownloadUrl' : 'audio-source'] === 'function';
                }
                if (__mornye && typeof handler.initialize === 'function') handler.initialize(__settings);
                if (typeof handler[__method] !== 'function') return null;
                return handler[__method].apply(handler, JSON.parse(__args));
            })());
        """.trimIndent()
    }
}
