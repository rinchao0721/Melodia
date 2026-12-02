package com.lin0721.linmusic.core.dlna

// commonMain 用不了 javax.xml；不解析实体，避免 XXE
internal class DlnaXmlElement(
    val localName: String,
    val attributes: Map<String, String>,
    val children: List<DlnaXmlElement>,
    val textContent: String
) {
    fun firstChild(name: String): DlnaXmlElement? =
        children.firstOrNull { it.localName.equals(name, ignoreCase = true) }

    fun childrenNamed(name: String): List<DlnaXmlElement> =
        children.filter { it.localName.equals(name, ignoreCase = true) }

    fun childText(name: String): String? =
        firstChild(name)?.textContent?.trim()?.takeIf { it.isNotEmpty() }

    fun findDescendants(name: String): List<DlnaXmlElement> = buildList {
        collectDescendants(this@DlnaXmlElement, name, this)
    }

    fun findFirstDescendant(name: String): DlnaXmlElement? {
        if (localName.equals(name, ignoreCase = true)) return this
        for (child in children) {
            child.findFirstDescendant(name)?.let { return it }
        }
        return null
    }

    private fun collectDescendants(
        node: DlnaXmlElement,
        targetName: String,
        out: MutableList<DlnaXmlElement>
    ) {
        if (node.localName.equals(targetName, ignoreCase = true)) {
            out += node
        }
        for (child in node.children) {
            collectDescendants(child, targetName, out)
        }
    }
}

internal object DlnaXml {

    fun escape(value: String): String = buildString(value.length + 16) {
        for (ch in value) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }

    fun decode(value: String): String {
        if ('&' !in value) return value
        val out = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '&') {
                val semi = value.indexOf(';', i + 1)
                if (semi > i + 1 && semi - i <= 10) {
                    val entity = value.substring(i + 1, semi)
                    val decoded = decodeEntity(entity)
                    if (decoded != null) {
                        out.append(decoded)
                        i = semi + 1
                        continue
                    }
                }
            }
            out.append(ch)
            i++
        }
        return out.toString()
    }

    fun parse(source: String): DlnaXmlElement? {
        if (source.isBlank()) return null
        val stack = ArrayList<MutableElement>()
        var root: DlnaXmlElement? = null
        var index = 0

        while (index < source.length) {
            val mark = source.indexOf('<', index)
            if (mark < 0) break

            if (mark > index && stack.isNotEmpty()) {
                val rawText = source.substring(index, mark)
                stack.last().text.append(decode(rawText))
            }

            when {
                source.startsWith("<!--", mark) -> {
                    val end = source.indexOf("-->", mark + 4)
                    if (end < 0) return null
                    index = end + 3
                }

                source.startsWith("<![CDATA[", mark) -> {
                    val end = source.indexOf("]]>", mark + 9)
                    if (end < 0) return null
                    if (stack.isNotEmpty()) {
                        stack.last().text.append(source.substring(mark + 9, end))
                    }
                    index = end + 3
                }

                source.startsWith("<?", mark) -> {
                    val end = source.indexOf("?>", mark + 2)
                    if (end < 0) return null
                    index = end + 2
                }

                // 跳过 DOCTYPE 等声明，不解析实体以防止 XXE
                source.startsWith("<!", mark) -> {
                    val end = skipDeclaration(source, mark) ?: return null
                    index = end + 1
                }

                source.startsWith("</", mark) -> {
                    val close = source.indexOf('>', mark + 2)
                    if (close < 0) return null
                    val rawName = source.substring(mark + 2, close).trim()
                    val local = localPart(rawName)
                    val current = stack.removeLastOrNull() ?: return null
                    if (!current.localName.equals(local, ignoreCase = true)) return null
                    val built = current.build()
                    if (stack.isEmpty()) {
                        if (root == null) root = built
                    } else {
                        stack.last().children += built
                    }
                    index = close + 1
                }

                else -> {
                    val close = findTagEnd(source, mark) ?: return null
                    val body = source.substring(mark + 1, close)
                    val selfClosing = body.endsWith("/")
                    val inner = if (selfClosing) body.dropLast(1).trim() else body.trim()
                    if (inner.isEmpty()) return null

                    val (rawName, attrs) = parseStartTag(inner) ?: return null
                    val elem = MutableElement(localPart(rawName), attrs)
                    if (selfClosing) {
                        val built = elem.build()
                        if (stack.isEmpty()) {
                            if (root == null) root = built
                        } else {
                            stack.last().children += built
                        }
                    } else {
                        stack += elem
                    }
                    index = close + 1
                }
            }
        }

        // 容错部分设备末尾缺失闭合标签或正常闭合
        return if (stack.isEmpty()) root else null
    }

    private class MutableElement(
        val localName: String,
        val attributes: Map<String, String>,
        val children: MutableList<DlnaXmlElement> = mutableListOf(),
        val text: StringBuilder = StringBuilder()
    ) {
        fun build(): DlnaXmlElement = DlnaXmlElement(
            localName = localName,
            attributes = attributes,
            children = children.toList(),
            textContent = text.toString()
        )
    }

    private fun decodeEntity(entity: String): String? = when {
        entity == "amp" -> "&"
        entity == "lt" -> "<"
        entity == "gt" -> ">"
        entity == "quot" -> "\""
        entity == "apos" -> "'"
        entity.startsWith("#x", ignoreCase = true) -> {
            entity.substring(2).toIntOrNull(16)?.takeIf { Character.isValidCodePoint(it) }?.let {
                String(Character.toChars(it))
            }
        }
        entity.startsWith("#") -> {
            entity.substring(1).toIntOrNull(10)?.takeIf { Character.isValidCodePoint(it) }?.let {
                String(Character.toChars(it))
            }
        }
        else -> null
    }

    private fun localPart(name: String): String {
        val colon = name.indexOf(':')
        return if (colon >= 0 && colon + 1 < name.length) name.substring(colon + 1) else name
    }

    private fun findTagEnd(source: String, from: Int): Int? {
        var i = from + 1
        var quote: Char? = null
        while (i < source.length) {
            val c = source[i]
            when {
                quote != null -> if (c == quote) quote = null
                c == '"' || c == '\'' -> quote = c
                c == '>' -> return i
            }
            i++
        }
        return null
    }

    private fun skipDeclaration(source: String, from: Int): Int? {
        var i = from + 2
        var depth = 1
        var quote: Char? = null
        while (i < source.length) {
            val c = source[i]
            when {
                quote != null -> if (c == quote) quote = null
                c == '"' || c == '\'' -> quote = c
                c == '<' -> depth++
                c == '>' -> {
                    depth--
                    if (depth == 0) return i
                }
            }
            i++
        }
        return null
    }

    private fun parseStartTag(inner: String): Pair<String, Map<String, String>>? {
        var i = 0
        while (i < inner.length && !inner[i].isWhitespace()) i++
        val name = inner.substring(0, i)
        if (name.isEmpty()) return null

        val attrs = LinkedHashMap<String, String>()
        while (i < inner.length) {
            while (i < inner.length && inner[i].isWhitespace()) i++
            if (i >= inner.length) break

            val keyStart = i
            while (i < inner.length && !inner[i].isWhitespace() && inner[i] != '=') i++
            val rawKey = inner.substring(keyStart, i)
            while (i < inner.length && inner[i].isWhitespace()) i++
            if (i >= inner.length || inner[i] != '=') {
                continue
            }
            i++ // skip '='
            while (i < inner.length && inner[i].isWhitespace()) i++
            if (i >= inner.length) break

            val quote = inner[i]
            val value = if (quote == '"' || quote == '\'') {
                i++
                val valStart = i
                val closeQuote = inner.indexOf(quote, valStart)
                if (closeQuote < 0) return null
                i = closeQuote + 1
                decode(inner.substring(valStart, closeQuote))
            } else {
                val valStart = i
                while (i < inner.length && !inner[i].isWhitespace()) i++
                decode(inner.substring(valStart, i))
            }
            attrs[localPart(rawKey)] = value
        }
        return name to attrs
    }
}
