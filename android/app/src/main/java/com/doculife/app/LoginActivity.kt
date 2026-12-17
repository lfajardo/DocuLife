package com.doculife.app

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class LoginActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private var pollToken = ""
    private var pollEndpoint = ""
    private var server = ""
    private var done = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        server = intent.getStringExtra("server") ?: ""
        if (server.isEmpty()) {
            setResult(RESULT_CANCELED)
            finish()
            return
        }
        Thread { startLoginFlow() }.start()
    }

    private fun startLoginFlow() {
        try {
            val url = URL(server.trimEnd('/') + "/index.php/login/v2")
            val c = url.openConnection() as HttpURLConnection
            c.requestMethod = "POST"
            c.setRequestProperty("OCS-APIRequest", "true")
            if (c.responseCode !in 200..299) throw IllegalStateException("login/v2 fallo: ${c.responseCode}")
            val body = c.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
            val json = JSONObject(body)
            pollToken = json.getJSONObject("poll").getString("token")
            pollEndpoint = json.getJSONObject("poll").getString("endpoint")
            val loginUrl = json.getString("login")
            handler.post { showWebView(loginUrl) }
            handler.postDelayed({ pollLoop() }, 1000)
        } catch (e: Exception) {
            handler.post {
                Toast.makeText(this, "Error iniciando login: ${e.message}", Toast.LENGTH_LONG).show()
                setResult(RESULT_CANCELED)
                finish()
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun showWebView(loginUrl: String) {
        val web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.webViewClient = WebViewClient()
        setContentView(web)
        web.loadUrl(loginUrl)
    }

    private fun pollLoop() {
        if (done) return
        Thread {
            try {
                val c = URL(pollEndpoint).openConnection() as HttpURLConnection
                c.requestMethod = "POST"
                c.setRequestProperty("OCS-APIRequest", "true")
                c.doOutput = true
                c.outputStream.use { it.write("token=$pollToken".toByteArray(Charsets.UTF_8)) }
                if (c.responseCode == 200) {
                    val body = c.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
                    val json = JSONObject(body)
                    val appPassword = json.getString("appPassword")
                    val loginName = json.getString("loginName")
                    val srv = json.getString("server")
                    done = true
                    Store.saveSecret(this, srv.trimEnd('/'), loginName, appPassword)
                    handler.post {
                        Toast.makeText(this, "Login OK como $loginName", Toast.LENGTH_SHORT).show()
                        setResult(RESULT_OK)
                        finish()
                    }
                    return@Thread
                }
            } catch (_: Exception) {
            }
            handler.postDelayed({ pollLoop() }, 1000)
        }.start()
    }
}
