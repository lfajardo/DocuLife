package com.doculife.app

data class AppConfig(
    val remoteSync: String,
    val remoteArch: String
)

object ConfParser {
    fun parse(text: String): AppConfig {
        val map = HashMap<String, String>()
        for (line in text.lineSequence()) {
            val t = line.trim()
            if (t.isEmpty() || t.startsWith("#")) continue
            val i = t.indexOf('=')
            if (i <= 0) continue
            var v = t.substring(i + 1).trim()
            if (v.length >= 2 && v.startsWith("\"") && v.endsWith("\"")) {
                v = v.substring(1, v.length - 1)
            }
            map[t.substring(0, i).trim()] = v
        }
        return AppConfig(
            map["DOCULIFE_REMOTE_SYNC"] ?: "DocuLife/sincronizado",
            map["DOCULIFE_REMOTE_ARCHIVO"] ?: "DocuLife/archivado"
        )
    }
}
