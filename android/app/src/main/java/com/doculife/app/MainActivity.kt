package com.doculife.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var logView: TextView
    private var root: Uri? = null
    private var cfg = AppConfig("DocuLife/sincronizado", "DocuLife/archivado")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        logView = TextView(this)
        val scroll = ScrollView(this).apply { addView(logView) }
        val buttons = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(buttons, LinearLayout.LayoutParams(-1, -2))
            addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        setContentView(layout)

        addButton(buttons, "Configurar servidor y carpeta (primer uso)") { startSetup() }
        addButton(buttons, "Promocionar (-nube)") { op { c -> val t = tree(); DocuLife.promo(c, t.first, t.second, emptyList(), ::log) } }
        addButton(buttons, "Archivar (-arch)") { op { c -> val t = tree(); DocuLife.arch(c, t.first, t.second, t.third, emptyList(), ::log) } }
        addButton(buttons, "Sube (archivado -> nube)") { op { c -> DocuLife.sube(c, tree().third, dav(), cfg.remoteArch, ::log) } }
        addButton(buttons, "Sincronizar (sincro)") { op { c -> DocuLife.sincro(c, tree().second, dav(), cfg.remoteSync, false, ::log) } }
        addButton(buttons, "Resync desde la nube (sincro --resync)") { op { c -> DocuLife.sincro(c, tree().second, dav(), cfg.remoteSync, true, ::log) } }
        addButton(buttons, "Buscar en archivo (lista-archivo)") { promptPattern() }

        if (!Store.configured(this)) startSetup() else reloadRoot()
    }

    override fun onResume() {
        super.onResume()
        if (Store.configured(this)) reloadRoot()
    }

    private fun addButton(parent: LinearLayout, text: String, action: () -> Unit) {
        parent.addView(Button(this).apply {
            this.text = text
            setOnClickListener { action() }
        })
    }

    private fun log(msg: String) {
        runOnUiThread { logView.append(msg + "\n") }
    }

    private fun tree(): Triple<String, String, String> {
        val r = root ?: throw IllegalStateException("Configura primero la carpeta raiz")
        return SafTree.ensureTree(this, r)
    }

    private fun dav(): WebDavClient {
        val server = Store.server(this)!!
        val user = Store.user(this)!!
        val pass = Store.appPassword(this)!!
        val webdavBase = server.trimEnd('/') + "/remote.php/dav/files/" +
            java.net.URLEncoder.encode(user, "UTF-8").replace("+", "%20") + "/"
        return WebDavClient(webdavBase, user, pass)
    }

    private fun op(action: (Context) -> Unit) {
        if (!Store.configured(this)) {
            Toast.makeText(this, "Configura primero servidor y carpeta", Toast.LENGTH_LONG).show()
            startSetup()
            return
        }
        Thread {
            try {
                action(this)
            } catch (e: Exception) {
                log("ERROR: ${e.message}")
            }
        }.start()
    }

    private fun reloadRoot() {
        val r = Store.root(this) ?: return
        try {
            contentResolver.takePersistableUriPermission(
                r,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Exception) {
        }
        root = r
        try {
            val confId = SafTree.docIdOf(this, r, "doculife.conf")
            if (confId != null) {
                val uri = DocumentsContract.buildDocumentUriUsingTree(r, confId)
                contentResolver.openInputStream(uri).use {
                    cfg = ConfParser.parse(it!!.readBytes().toString(Charsets.UTF_8))
                }
                log("Leido doculife.conf de la raiz")
            }
            SafTree.ensureTree(this, r)
            log("Raiz OK")
        } catch (e: Exception) {
            log("Raiz inaccesible, vuelve a elegirla: ${e.message}")
            startSetup()
        }
    }

    private fun startSetup() {
        val input = EditText(this).apply { hint = "https://tu-nextcloud.example" }
        AlertDialog.Builder(this)
            .setTitle("Servidor Nextcloud")
            .setView(input)
            .setPositiveButton("Continuar") { _, _ ->
                val server = input.text.toString().trim()
                if (server.isEmpty()) return@setPositiveButton
                startActivityForResult(
                    Intent(this, LoginActivity::class.java).putExtra("server", server),
                    REQ_LOGIN
                )
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_LOGIN && resultCode == RESULT_OK) {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), REQ_TREE)
        }
        if (requestCode == REQ_TREE && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            Store.saveRoot(this, uri)
            root = uri
            try {
                SafTree.ensureTree(this, uri)
                log("Carpeta raiz configurada. Copia aqui tu doculife.conf para personalizar las rutas.")
            } catch (e: Exception) {
                log("ERROR creando el arbol: ${e.message}")
            }
        }
    }

    private fun promptPattern() {
        val input = EditText(this)
        AlertDialog.Builder(this)
            .setTitle("Buscar en el archivo remoto")
            .setView(input)
            .setPositiveButton("Buscar") { _, _ ->
                val p = input.text.toString().trim()
                if (p.isEmpty()) return@setPositiveButton
                op { _ ->
                    val res = DocuLife.listaArchivo(dav(), cfg.remoteArch, p)
                    if (res.isEmpty()) log("Sin resultados para: $p")
                    else res.forEach { log("archivo: $it") }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private companion object {
        const val REQ_LOGIN = 1
        const val REQ_TREE = 2
    }
}
