package com.example.mp3player

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.Html
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.concurrent.thread

/**
 * Recherche via l'API officielle YouTube Data v3 et lecture dans le lecteur
 * intégré officiel (IFrame). Aucune extraction ni conversion du flux.
 */
class SearchActivity : Activity() {

    private data class Hit(val id: String, val title: String, val channel: String)

    private lateinit var query: EditText
    private lateinit var status: TextView
    private lateinit var list: ListView
    private lateinit var web: WebView
    private var hits: List<Hit> = emptyList()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search)
        query = findViewById(R.id.query)
        status = findViewById(R.id.searchStatus)
        list = findViewById(R.id.results)
        web = findViewById(R.id.web)

        // Arrête la lecture locale pour ne pas superposer deux sons.
        startService(Intent(this, PlayerService::class.java).setAction(PlayerService.ACTION_STOP))

        web.settings.javaScriptEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = false
        web.webChromeClient = WebChromeClient()
        web.webViewClient = WebViewClient()

        findViewById<Button>(R.id.btnSearch).setOnClickListener { search() }
        query.setOnEditorActionListener { _, id, _ ->
            if (id == EditorInfo.IME_ACTION_SEARCH) { search(); true } else false
        }
        list.setOnItemClickListener { _, _, pos, _ -> play(hits[pos]) }
    }

    private fun search() {
        val q = query.text.toString().trim()
        if (q.isEmpty()) return
        val key = getString(R.string.youtube_api_key)
        if (key == "VOTRE_CLE_API") {
            status.text = "Renseignez la clé API dans res/values/secrets.xml"
            return
        }
        status.text = "Recherche…"
        thread {
            try {
                val url = "https://www.googleapis.com/youtube/v3/search?part=snippet" +
                    "&type=video&videoEmbeddable=true&videoCategoryId=10&maxResults=15" +
                    "&q=" + URLEncoder.encode(q, "UTF-8") + "&key=" + key
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    .bufferedReader().use { it.readText() }
                if (code !in 200..299) throw RuntimeException("HTTP $code")
                val items = JSONObject(body).getJSONArray("items")
                val found = (0 until items.length()).map { i ->
                    val o = items.getJSONObject(i)
                    val sn = o.getJSONObject("snippet")
                    Hit(
                        o.getJSONObject("id").getString("videoId"),
                        Html.fromHtml(sn.getString("title"), Html.FROM_HTML_MODE_LEGACY).toString(),
                        sn.getString("channelTitle")
                    )
                }
                runOnUiThread {
                    hits = found
                    // Affiche aussi la chaîne en 2e ligne.
                    list.adapter = object : ArrayAdapter<Hit>(
                        this, android.R.layout.simple_list_item_2, android.R.id.text1, found
                    ) {
                        override fun getView(p: Int, v: View?, parent: android.view.ViewGroup): View {
                            val r = super.getView(p, v, parent)
                            r.findViewById<TextView>(android.R.id.text1).text = found[p].title
                            r.findViewById<TextView>(android.R.id.text2).text = found[p].channel
                            return r
                        }
                    }
                    status.text = if (found.isEmpty()) "Aucun résultat" else "${found.size} résultats — touchez pour écouter"
                }
            } catch (e: Exception) {
                runOnUiThread { status.text = "Erreur : ${e.message}" }
            }
        }
    }

    private fun play(h: Hit) {
        status.text = "Lecture : ${h.title}"
        web.visibility = View.VISIBLE
        val html = """<html><body style="margin:0;background:#000">
            <iframe width="100%" height="100%" frameborder="0"
              src="https://www.youtube.com/embed/${h.id}?autoplay=1&playsinline=1"
              referrerpolicy="strict-origin-when-cross-origin"
              allow="autoplay; encrypted-media" allowfullscreen></iframe>
            </body></html>"""
        web.loadDataWithBaseURL("https://$packageName", html, "text/html", "utf-8", null)
    }

    override fun onDestroy() {
        web.destroy()
        super.onDestroy()
    }
}
