package com.doculife.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.widget.Toast

class ShareActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Store.configured(this)) {
            Toast.makeText(this, "Abre DocuLife primero y configura servidor y carpeta", Toast.LENGTH_LONG).show()
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }
        val uris = collectSharedUris(intent)
        if (uris.isEmpty()) {
            Toast.makeText(this, "Nada que recibir", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        Thread {
            try {
                val root = Store.root(this)!!
                val (localId, _, _) = SafTree.ensureTree(this, root)
                val compId = SafTree.ensureDir(this, root, localId, "_compartido")
                val names = ArrayList<String>()
                for (u in uris) {
                    val name = displayName(u) ?: "compartido-${System.currentTimeMillis()}"
                    SafTree.copyInto(this, root, u, compId, name)
                    names.add(name)
                }
                runOnUiThread { askAction(names.size) }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Error recibiendo: ${e.message}", Toast.LENGTH_LONG).show()
                    finish()
                }
            }
        }.start()
    }

    private fun collectSharedUris(intent: Intent): List<Uri> {
        val out = ArrayList<Uri>()
        if (intent.action == Intent.ACTION_SEND) {
            intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)?.let { out.add(it) }
        } else if (intent.action == Intent.ACTION_SEND_MULTIPLE) {
            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.let { out.addAll(it) }
        }
        return out
    }

    private fun displayName(uri: Uri): String? {
        contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0)
        }
        return null
    }

    private fun askAction(count: Int) {
        val root = Store.root(this)!!
        AlertDialog.Builder(this)
            .setTitle("Recibidos $count ficheros en local/_compartido")
            .setItems(arrayOf("Sincronizar (promo)", "Archivar (arch)", "Dejar en local")) { _, which ->
                Thread {
                    try {
                        val (localId, syncId, archId) = SafTree.ensureTree(this, root)
                        val compId = SafTree.docIdOf(this, root, "local/_compartido") ?: return@Thread
                        val log = { _: String -> }
                        when (which) {
                            0 -> DocuLife.promo(this, root, localId, syncId, listOf("_compartido"), log)
                            1 -> DocuLife.arch(this, root, localId, syncId, archId, listOf("_compartido"), log)
                            else -> {}
                        }
                        runOnUiThread {
                            Toast.makeText(this, "Hecho", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                            finish()
                        }
                    }
                }.start()
            }
            .setOnCancelListener { finish() }
            .show()
    }
}
