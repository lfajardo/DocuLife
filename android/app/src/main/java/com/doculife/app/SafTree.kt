package com.doculife.app

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract

data class Node(
    val docId: String,
    val name: String,
    val mime: String,
    val size: Long,
    val modified: Long
) {
    val isDir: Boolean get() = mime == DocumentsContract.Document.MIME_TYPE_DIR
    fun uri(root: Uri): Uri = DocumentsContract.buildDocumentUriUsingTree(root, docId)
}

object SafTree {
    private val COLS = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE,
        DocumentsContract.Document.COLUMN_LAST_MODIFIED
    )

    fun children(context: Context, root: Uri, dirDocId: String): List<Node> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(root, dirDocId)
        val out = ArrayList<Node>()
        context.contentResolver.query(childrenUri, COLS, null, null, null)?.use { cur ->
            val iId = cur.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val iName = cur.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val iMime = cur.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val iSize = cur.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
            val iMod = cur.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            while (cur.moveToNext()) {
                out.add(
                    Node(
                        cur.getString(iId),
                        cur.getString(iName) ?: "",
                        cur.getString(iMime) ?: "",
                        cur.getLong(iSize),
                        cur.getLong(iMod)
                    )
                )
            }
        }
        return out
    }

    fun docIdOf(context: Context, root: Uri, relPath: String): String? {
        var current = DocumentsContract.getTreeDocumentId(root)
        for (seg in relPath.split("/").filter { it.isNotEmpty() }) {
            val next = children(context, root, current).firstOrNull { it.name == seg } ?: return null
            current = next.docId
        }
        return current
    }

    fun ensureDir(context: Context, root: Uri, parentDocId: String, name: String): String {
        children(context, root, parentDocId).firstOrNull { it.isDir && it.name == name }?.let { return it.docId }
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(root, parentDocId)
        val uri = DocumentsContract.createDocument(
            context.contentResolver, parentUri, DocumentsContract.Document.MIME_TYPE_DIR, name
        ) ?: throw IllegalStateException("No se pudo crear el directorio $name")
        return DocumentsContract.getDocumentId(uri)
    }

    fun createFile(context: Context, root: Uri, parentDocId: String, name: String, mime: String = "application/octet-stream"): Uri {
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(root, parentDocId)
        return DocumentsContract.createDocument(context.contentResolver, parentUri, mime, name)
            ?: throw IllegalStateException("No se pudo crear el fichero $name")
    }

    fun copyInto(context: Context, root: Uri, src: Uri, dstParentDocId: String, name: String): Uri {
        val dst = createFile(context, root, dstParentDocId, name)
        context.contentResolver.openInputStream(src).use { input ->
            context.contentResolver.openOutputStream(dst).use { output ->
                input!!.copyTo(output!!)
            }
        }
        return dst
    }

    fun delete(context: Context, root: Uri, docId: String): Boolean {
        val uri = DocumentsContract.buildDocumentUriUsingTree(root, docId)
        return DocumentsContract.deleteDocument(context.contentResolver, uri)
    }

    fun move(context: Context, root: Uri, docId: String, newParentDocId: String, newName: String): Boolean {
        val docUri = DocumentsContract.buildDocumentUriUsingTree(root, docId)
        val newParentUri = DocumentsContract.buildDocumentUriUsingTree(root, newParentDocId)
        return try {
            val moved = DocumentsContract.moveDocument(context.contentResolver, docUri, newParentUri, newName)
            moved != null
        } catch (_: Exception) {
            val parent = children(context, root, newParentDocId).firstOrNull { it.name == newName }
            if (parent != null) return false
            val dst = createFile(context, root, newParentDocId, newName)
            context.contentResolver.openInputStream(docUri).use { input ->
                context.contentResolver.openOutputStream(dst).use { output ->
                    input!!.copyTo(output!!)
                }
            }
            DocumentsContract.deleteDocument(context.contentResolver, docUri)
            true
        }
    }

    fun listFilesRecursive(context: Context, root: Uri, dirDocId: String, prefix: String = ""): List<Pair<String, Node>> {
        val out = ArrayList<Pair<String, Node>>()
        for (n in children(context, root, dirDocId)) {
            val rel = if (prefix.isEmpty()) n.name else "$prefix/${n.name}"
            if (n.isDir) out.addAll(listFilesRecursive(context, root, n.docId, rel))
            else out.add(rel to n)
        }
        return out
    }

    fun ensureTree(context: Context, root: Uri): Triple<String, String, String> {
        val rootId = DocumentsContract.getTreeDocumentId(root)
        val local = ensureDir(context, root, rootId, "local")
        val sync = ensureDir(context, root, rootId, "sincronizado")
        val arch = ensureDir(context, root, rootId, "archivado")
        return Triple(local, sync, arch)
    }
}
