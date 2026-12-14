package com.focusos.launcher

import android.content.Context
import android.util.Base64
import org.json.JSONObject

/**
 * User-made mini-apps. The simple path: name, template, run.
 * No account, no signing, no store review, no developer fee.
 * Mini-apps run sandboxed in a WebView: JavaScript on, file access off,
 * network loads blocked. They cannot read your files.
 */
data class MiniApp(val name: String, val template: String, val html: String) {
    fun toJson(): String = JSONObject()
        .put("focusapp", 1)
        .put("name", name)
        .put("template", template)
        .put("html", html)
        .toString()

    companion object {
        fun fromJson(text: String): MiniApp? = try {
            val json = JSONObject(text)
            val name = json.optString("name").trim()
            val html = json.optString("html")
            if (name.isEmpty() || html.isEmpty()) null
            else MiniApp(name, json.optString("template", "Plain page"), html)
        } catch (e: Exception) {
            null
        }
    }
}

object MiniAppStore {
    private const val PREFS = "focus_mini_apps"
    private const val KEY = "apps"

    fun load(context: Context): List<MiniApp> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "") ?: ""
        if (raw.isEmpty()) return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size != 3) null else MiniApp(
                name = decode(parts[0]),
                template = decode(parts[1]),
                html = decode(parts[2])
            )
        }
    }

    fun save(context: Context, apps: List<MiniApp>) {
        val raw = apps.joinToString("\n") {
            listOf(it.name, it.template, it.html).joinToString("|") { part -> encode(part) }
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, raw).apply()
    }

    fun add(context: Context, app: MiniApp): List<MiniApp> {
        val apps = load(context).filterNot { it.name.equals(app.name, ignoreCase = true) } + app
        save(context, apps)
        return apps
    }

    private fun encode(value: String): String =
        Base64.encodeToString(value.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    private fun decode(value: String): String =
        String(Base64.decode(value, Base64.NO_WRAP), Charsets.UTF_8)
}

object MiniAppTemplates {
    val names = listOf("Counter", "Checklist", "Plain page")

    fun htmlFor(template: String, appName: String): String {
        val title = appName.replace("<", "").replace(">", "")
        val body = when (template) {
            "Counter" -> """
                <div class="count" id="count">0</div>
                <button onclick="step(1)">Add one</button>
                <button class="quiet" onclick="step(-1)">Take one</button>
                <script>
                  let n = 0;
                  function step(d) { n += d; document.getElementById('count').textContent = n; }
                </script>
            """.trimIndent()
            "Checklist" -> """
                <div id="items"></div>
                <input id="newItem" placeholder="Add one thing">
                <button onclick="addItem()">Add</button>
                <script>
                  function addItem() {
                    const input = document.getElementById('newItem');
                    if (!input.value.trim()) return;
                    const row = document.createElement('label');
                    row.innerHTML = '<input type="checkbox"> ' + input.value.replace(/</g, '');
                    document.getElementById('items').appendChild(row);
                    input.value = '';
                  }
                </script>
            """.trimIndent()
            else -> """
                <p>Write your page here. Keep it simple. One page, one purpose.</p>
            """.trimIndent()
        }
        return """
            <!DOCTYPE html>
            <html><head><meta name="viewport" content="width=device-width, initial-scale=1">
            <style>
              body { font-family: sans-serif; margin: 0; padding: 28px 22px; color: #1c2433;
                     background: linear-gradient(180deg, #f6f1e9, #dfe9f4); min-height: 100vh; }
              h1 { font-size: 30px; font-weight: 600; }
              .count { font-size: 84px; font-weight: 300; text-align: center; margin: 36px 0; }
              button { display: block; width: 100%; padding: 16px; margin: 10px 0; font-size: 18px;
                       border: 0; border-radius: 18px; background: #1c2433; color: white; }
              button.quiet { background: rgba(255,255,255,.55); color: #1c2433; }
              input[type=text], input:not([type=checkbox]) { width: 100%; box-sizing: border-box;
                       padding: 15px; font-size: 18px; border: 1px solid #c9d4e4; border-radius: 16px; }
              label { display: block; font-size: 19px; padding: 13px 4px; }
              p { font-size: 19px; line-height: 1.5; }
            </style></head>
            <body><h1>$title</h1>$body</body></html>
        """.trimIndent()
    }
}
