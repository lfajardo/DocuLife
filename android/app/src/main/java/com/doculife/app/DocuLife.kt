package com.doculife.app

import android.content.Context
import android.net.Uri

object DocuLife {

    private fun moveMarked(
        context: Context, root: Uri, srcRootId: String, dstRootId: String,
        suffix: String, log: (String) -> Unit
    ) {
        for ((rel, node) in SafTree.listFilesRecursive(context, root, srcRootId)) {
            if (!node.name.endsWith(suffix)) continue
            val dirRel = rel.substringBeforeLast('/', "")
            val newName = node.name.removeSuffix(suffix)
            var parentId = dstRootId
            for (seg in dirRel.split("/").filter { it.isNotEmpty() }) {
                parentId = SafTree.ensureDir(context, root, parentId, seg)
            }
            val ok = SafTree.move(context, root, node.docId, parentId, newName)
            log(if (ok) "$rel -> ${if (dirRel.isEmpty()) newName else "$dirRel/$newName"}" else "FALLO moviendo $rel")
        }
    }

    private fun moveOne(
        context: Context, root: Uri, base: String, dstRootId: String, rel: String, log: (String) -> Unit
    ) {
        val srcRootId = SafTree.docIdOf(context, root, base) ?: return log("No existe la rama $base")
        val srcId = SafTree.docIdOf(context, root, "$base/$rel") ?: return log("No existe: $base/$rel")
        val dirRel = rel.substringBeforeLast('/', "")
        val name = rel.substringAfterLast('/')
        var parentId = dstRootId
        for (seg in dirRel.split("/").filter { it.isNotEmpty() }) {
            parentId = SafTree.ensureDir(context, root, parentId, seg)
        }
        val ok = SafTree.move(context, root, srcId, parentId, name)
        log(if (ok) "$base/$rel -> $rel" else "FALLO moviendo $base/$rel")
    }

    fun promo(context: Context, root: Uri, localId: String, syncId: String, paths: List<String>, log: (String) -> Unit) {
        if (paths.isEmpty()) moveMarked(context, root, localId, syncId, "-nube", log)
        else for (p in paths) {
            if (!p.startsWith("local/")) { log("promo: fuera de local/, se rechaza: $p"); continue }
            moveOne(context, root, "local", syncId, p.removePrefix("local/"), log)
        }
    }

    fun arch(context: Context, root: Uri, localId: String, syncId: String, archId: String, paths: List<String>, log: (String) -> Unit) {
        if (paths.isEmpty()) {
            moveMarked(context, root, localId, archId, "-arch", log)
            moveMarked(context, root, syncId, archId, "-arch", log)
        } else for (p in paths) {
            val base = when {
                p.startsWith("local/") -> "local"
                p.startsWith("sincronizado/") -> "sincronizado"
                else -> null
            }
            if (base == null) { log("arch: fuera de local/ o sincronizado/, se rechaza: $p"); continue }
            moveOne(context, root, base, archId, p.removePrefix("$base/"), log)
        }
    }

    fun sube(context: Context, root: Uri, archId: String, dav: WebDavClient, remoteArch: String, log: (String) -> Unit) {
        for ((rel, node) in SafTree.listFilesRecursive(context, root, archId)) {
            val remotePath = remoteArch.trimEnd('/') + "/" + rel
            mkcolParents(dav, remotePath)
            val data = context.contentResolver.openInputStream(node.uri(root)).use { it!!.readBytes() }
            if (!dav.put(remotePath, data)) {
                log("FALLO subiendo $rel; se conserva en local")
                continue
            }
            if (dav.exists(remotePath)) {
                SafTree.delete(context, root, node.docId)
                log("Confirmado en la nube y borrado local: $rel")
            } else {
                log("NO confirmado en la nube, se conserva: $rel")
            }
        }
    }

    fun sincro(context: Context, root: Uri, syncId: String, dav: WebDavClient, remoteSync: String, resync: Boolean, log: (String) -> Unit) {
        val localFiles = SafTree.listFilesRecursive(context, root, syncId).associate { (rel, node) -> rel to node }
        val remoteFiles = dav.listRecursive(remoteSync).filter { !it.isCollection }.associateBy { it.path }
        if (resync) {
            for ((rel, node) in localFiles) {
                if (!remoteFiles.containsKey(rel)) {
                    SafTree.delete(context, root, node.docId)
                    log("Resync: borrado local (no esta en la nube): $rel")
                }
            }
        }
        for ((rel, entry) in remoteFiles) {
            val local = localFiles[rel]
            if (resync || local == null || entry.lastModified > local.modified) {
                var parentId = syncId
                for (seg in rel.substringBeforeLast('/', "").split("/").filter { it.isNotEmpty() }) {
                    parentId = SafTree.ensureDir(context, root, parentId, seg)
                }
                val tmp = SafTree.createFile(context, root, parentId, rel.substringAfterLast('/'))
                val data = dav.download(remoteSync.trimEnd('/') + "/" + rel)
                context.contentResolver.openOutputStream(tmp).use { it!!.write(data) }
                log("Descargado: $rel")
            }
        }
        for ((rel, node) in localFiles) {
            val entry = remoteFiles[rel]
            if (entry == null) {
                if (!resync) upload(context, root, node, rel, dav, remoteSync, log)
            } else if (!resync && node.modified > entry.lastModified) {
                upload(context, root, node, rel, dav, remoteSync, log)
            }
        }
    }

    private fun upload(context: Context, root: Uri, node: Node, rel: String, dav: WebDavClient, remoteSync: String, log: (String) -> Unit) {
        val remotePath = remoteSync.trimEnd('/') + "/" + rel
        mkcolParents(dav, remotePath)
        val data = context.contentResolver.openInputStream(node.uri(root)).use { it!!.readBytes() }
        if (dav.put(remotePath, data)) log("Subido: $rel") else log("FALLO subiendo $rel")
    }

    private fun mkcolParents(dav: WebDavClient, remotePath: String) {
        val segs = remotePath.split("/").filter { it.isNotEmpty() }
        var acc = ""
        for (seg in segs.dropLast(1)) {
            acc += "/$seg"
            dav.mkcol(acc)
        }
    }

    fun listaArchivo(dav: WebDavClient, remoteArch: String, patron: String): List<String> =
        dav.listRecursive(remoteArch).filter { !it.isCollection && it.path.contains(patron, ignoreCase = true) }
            .map { it.path }
}
