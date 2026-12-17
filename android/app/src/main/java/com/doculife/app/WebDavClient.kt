package com.doculife.app

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.util.Base64

data class DavEntry(
    val path: String,
    val isCollection: Boolean,
    val size: Long,
    val lastModified: Long,
    val etag: String?
)

class WebDavClient(baseUrl: String, user: String, appPassword: String) {
    private val base = baseUrl.trimEnd('/')
    private val auth = "Basic " + Base64.getEncoder()
        .encodeToString("$user:$appPassword".toByteArray(Charsets.UTF_8))

    private fun connect(method: String, path: String): HttpURLConnection {
        val url = URL(base + "/" + path.trimStart('/'))
        val c = url.openConnection() as HttpURLConnection
        c.requestMethod = method
        c.setRequestProperty("Authorization", auth)
        c.connectTimeout = 30000
        c.readTimeout = 60000
        return c
    }

    private fun String.encSeg(): String =
        split("/").joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") }

    fun mkcol(path: String): Boolean {
        val c = connect("MKCOL", path.encSeg())
        val code = c.responseCode
        c.disconnect()
        return code in 200..299 || code == 405 || code == 301
    }

    fun put(path: String, data: ByteArray): Boolean {
        val c = connect("PUT", path.encSeg())
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/octet-stream")
        c.outputStream.use { it.write(data) }
        val code = c.responseCode
        c.disconnect()
        return code in 200..299
    }

    fun delete(path: String): Boolean {
        val c = connect("DELETE", path.encSeg())
        val code = c.responseCode
        c.disconnect()
        return code in 200..299 || code == 404
    }

    fun move(src: String, dst: String): Boolean {
        val c = connect("MOVE", src.encSeg())
        c.setRequestProperty("Destination", base + "/" + dst.encSeg())
        c.setRequestProperty("Overwrite", "F")
        val code = c.responseCode
        c.disconnect()
        return code in 200..299
    }

    fun exists(path: String): Boolean = propfind(path, 0).isNotEmpty()

    fun download(path: String): ByteArray {
        val c = connect("GET", path.encSeg())
        if (c.responseCode !in 200..299) {
            c.disconnect()
            throw IllegalStateException("GET fallo ($path): ${c.responseCode}")
        }
        val data = c.inputStream.use { it.readBytes() }
        c.disconnect()
        return data
    }

    fun propfind(path: String, depth: Int): List<DavEntry> {
        val c = connect("PROPFIND", path.encSeg())
        c.doOutput = true
        c.setRequestProperty("Depth", depth.toString())
        c.setRequestProperty("Content-Type", "application/xml; charset=utf-8")
        val body = """<?xml version="1.0" encoding="utf-8"?>
<d:propfind xmlns:d="DAV:"><d:prop>
<d:getcontentlength/><d:getlastmodified/><d:getetag/><d:resourcetype/>
</d:prop></d:propfind>""".toByteArray(Charsets.UTF_8)
        c.outputStream.use { it.write(body) }
        if (c.responseCode != 207) {
            c.disconnect()
            return emptyList()
        }
        val xml = c.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
        c.disconnect()
        val prefix = URL(base).path.trimEnd('/') + "/"
        return parseMultistatus(xml, prefix, path.trimStart('/'))
    }

    fun listRecursive(path: String): List<DavEntry> {
        val root = path.trimStart('/')
        val out = ArrayList<DavEntry>()
        val queue = ArrayDeque<String>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val dir = queue.removeFirst()
            for (e in propfind(dir, 1)) {
                if (e.path == dir) continue
                out.add(e)
                if (e.isCollection) queue.add(e.path)
            }
        }
        return out
    }

    private fun parseMultistatus(xml: String, urlPrefix: String, basePath: String): List<DavEntry> {
        val out = ArrayList<DavEntry>()
        val f = XmlPullParserFactory.newInstance()
        val p = f.newPullParser()
        p.setInput(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        var href = ""
        var isCollection = false
        var size = 0L
        var lastModified = 0L
        var etag: String? = null
        var inResponse = false
        var inResourceType = false
        var name = ""
        var depth = p.eventType
        while (depth != XmlPullParser.END_DOCUMENT) {
            when (depth) {
                XmlPullParser.START_TAG -> {
                    name = p.name
                    when (name) {
                        "response" -> { inResponse = true; href = ""; isCollection = false; size = 0; lastModified = 0; etag = null }
                        "resourcetype" -> inResourceType = true
                        "collection" -> if (inResourceType) isCollection = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inResponse) when (name) {
                        "href" -> href = p.text ?: ""
                        "getcontentlength" -> size = (p.text ?: "0").toLongOrNull() ?: 0
                        "getlastmodified" -> lastModified = parseHttpDate(p.text ?: "")
                        "getetag" -> etag = (p.text ?: "").trim('"')
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (p.name) {
                        "resourcetype" -> inResourceType = false
                        "response" -> {
                            inResponse = false
                            var rel = URLDecoder.decode(href, "UTF-8")
                            if (rel.startsWith(urlPrefix)) rel = rel.substring(urlPrefix.length)
                            rel = rel.trim('/')
                            if (basePath.isNotEmpty()) rel = rel.removePrefix(basePath.trim('/')).trimStart('/')
                            out.add(DavEntry(rel, isCollection, size, lastModified, etag))
                        }
                    }
                }
            }
            depth = p.next()
        }
        return out
    }

    private fun parseHttpDate(s: String): Long {
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss 'GMT'",
            "EEEE, dd-MMM-yy HH:mm:ss 'GMT'",
            "EEE MMM d HH:mm:ss yyyy"
        )
        for (f in formats) {
            try {
                val sdf = java.text.SimpleDateFormat(f, java.util.Locale.US)
                sdf.timeZone = java.util.TimeZone.getTimeZone("GMT")
                return sdf.parse(s)?.time ?: 0
            } catch (_: Exception) {
            }
        }
        return 0
    }
}
