package ro.biologie.ochiul.data

data class AppReleaseInfo(
    val tagName: String,
    val notes: String,
    val apkUrl: String,
    val sizeBytes: Long
)

/**
 * Pure Kotlin GitHub Release JSON parser and semantic version comparator (runs identically on JVM tests & Android).
 */
object UpdateLogic {

    const val LATEST_RELEASE_API =
        "https://api.github.com/repos/polychroms/eye-anatomy-app-for-biology-teacher-for-10/releases/latest"

    fun parseVersionParts(version: String): List<Int> {
        val cleaned = version.trim().removePrefix("v").removePrefix("V")
        if (cleaned.isEmpty()) return emptyList()
        return cleaned.split('.', '-', '_')
            .mapNotNull { part -> part.takeWhile { it.isDigit() }.toIntOrNull() }
    }

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remote = parseVersionParts(remoteTag)
        val local = parseVersionParts(currentVersion)
        if (remote.isEmpty() || local.isEmpty()) return false
        val len = maxOf(remote.size, local.size)
        for (i in 0 until len) {
            val r = remote.getOrElse(i) { 0 }
            val l = local.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    fun parseReleaseJson(jsonText: String): AppReleaseInfo? {
        val root = JsonReader(jsonText).parseValue() as? Map<*, *> ?: return null
        if (root["draft"] == true) return null
        val tag = (root["tag_name"] as? String)?.trim().orEmpty()
        if (tag.isEmpty()) return null
        val notes = (root["body"] as? String)?.trim().orEmpty()
        val assets = root["assets"] as? List<*> ?: return null

        for (entry in assets) {
            val asset = entry as? Map<*, *> ?: continue
            val name = asset["name"] as? String ?: continue
            val url = asset["browser_download_url"] as? String ?: continue
            if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                val size = (asset["size"] as? Number)?.toLong() ?: 0L
                return AppReleaseInfo(
                    tagName = tag,
                    notes = notes,
                    apkUrl = url,
                    sizeBytes = size
                )
            }
        }
        return null
    }

    private class JsonReader(private val src: String) {
        private var pos = 0

        fun parseValue(): Any? {
            skipWs()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't', 'f' -> parseBoolean()
                'n' -> parseNull()
                else -> parseNumber()
            }
        }

        private fun parseObject(): Map<String, Any?>? {
            pos++ // '{'
            val map = linkedMapOf<String, Any?>()
            skipWs()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWs()
                if (pos >= src.length || src[pos] != '"') return null
                val key = parseString() ?: return null
                skipWs()
                if (pos >= src.length || src[pos] != ':') return null
                pos++
                map[key] = parseValue()
                skipWs()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                    continue
                }
                if (pos < src.length && src[pos] == '}') {
                    pos++
                    return map
                }
                return null
            }
            return null
        }

        private fun parseArray(): List<Any?>? {
            pos++ // '['
            val list = mutableListOf<Any?>()
            skipWs()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(parseValue())
                skipWs()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                    continue
                }
                if (pos < src.length && src[pos] == ']') {
                    pos++
                    return list
                }
                return null
            }
            return null
        }

        private fun parseString(): String? {
            pos++ // '"'
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) return null
                        when (val esc = src[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) return null
                                val code = src.substring(pos, pos + 4).toIntOrNull(16) ?: return null
                                sb.append(code.toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            return null
        }

        private fun parseBoolean(): Boolean? {
            return if (src.startsWith("true", pos)) {
                pos += 4
                true
            } else if (src.startsWith("false", pos)) {
                pos += 5
                false
            } else {
                null
            }
        }

        private fun parseNull(): Any? {
            if (src.startsWith("null", pos)) pos += 4
            return null
        }

        private fun parseNumber(): Number? {
            val start = pos
            while (pos < src.length && src[pos] in "-0123456789.eE+") pos++
            val raw = src.substring(start, pos)
            return raw.toLongOrNull() ?: raw.toDoubleOrNull()
        }

        private fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }
}
