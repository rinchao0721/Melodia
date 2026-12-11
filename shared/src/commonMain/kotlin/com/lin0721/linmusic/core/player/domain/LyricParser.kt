package com.lin0721.linmusic.core.player.domain

// YRC(逐字)/LRC(逐行) 歌词文本解析为 [LyricLine] 列表的纯函数工具
object LyricParser {

    private val yrcLineRegex = Regex("""^\[(\d+),(\d+)](.*)$""")
    private val yrcWordRegex = Regex("""\((\d+),(\d+),\d+\)([^(\n]+)""")

    fun parseYrc(yrcText: String): List<LyricLine> {
        return yrcText.lines().mapNotNull { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@mapNotNull null

            yrcLineRegex.find(trimmed)?.let { match ->
                val lineStartTime = match.groupValues[1].toLongOrNull() ?: return@let null
                val lineDuration = match.groupValues[2].toLongOrNull() ?: return@let null
                val wordsContent = match.groupValues[3]

                val wordsList = mutableListOf<WordInfo>()
                val fullTextBuilder = StringBuilder()

                yrcWordRegex.findAll(wordsContent).forEach { wordMatch ->
                    val absoluteTime = wordMatch.groupValues[1].toLongOrNull() ?: 0L
                    val startOffset = absoluteTime - lineStartTime // 计算相对于行开始时间的偏移量
                    val duration = wordMatch.groupValues[2].toLongOrNull() ?: 0L
                    val wordText = wordMatch.groupValues[3]

                    wordsList.add(WordInfo(wordText, startOffset, duration))
                    fullTextBuilder.append(wordText)
                }

                LyricLine(
                    timeMs = lineStartTime,
                    durationMs = lineDuration,
                    text = fullTextBuilder.toString(),
                    words = mergeReadings(wordsList)
                )
            }
        }.sortedBy { it.timeMs }
    }

    // 假名注音的时长常为 0 或极短，扫色会一晃而过，与所注汉字及后一个字并成一个单元匀速推进
    private fun mergeReadings(words: List<WordInfo>): List<WordInfo> {
        val merged = ArrayList<WordInfo>(words.size)
        var index = 0
        while (index < words.size) {
            val readingEnd = readingEnd(words, index)
            if (readingEnd == null || merged.lastOrNull { it.text.any(Char::isLetter) }?.text?.last()?.let(::isKanji) != true) {
                merged += words[index++]
                continue
            }
            var head = merged.removeAt(merged.lastIndex)
            // 汉字与括号间可能夹着撇号等符号
            while (merged.isNotEmpty() && (head.text.none(::isKanji) || merged.last().text.all(::isKanji))) {
                val previous = merged.removeAt(merged.lastIndex)
                head = previous.copy(
                    text = previous.text + head.text,
                    durationMs = head.startOffsetMs + head.durationMs - previous.startOffsetMs
                )
            }
            // 紧跟着的下一段注音留给下一轮
            val next = if (words.getOrNull(readingEnd)?.text?.startsWith('（') == false) readingEnd + 1 else readingEnd
            val tail = words.subList(index, next)
            val endMs = maxOf(head.startOffsetMs + head.durationMs, tail.last().startOffsetMs + tail.last().durationMs)
            merged += head.copy(
                text = head.text + tail.joinToString("") { it.text },
                durationMs = endMs - head.startOffsetMs
            )
            index = next
        }
        return merged
    }

    // 从 start 起是全角括号包住的假名时返回其结束下标（不含）
    private fun readingEnd(words: List<WordInfo>, start: Int): Int? {
        if (!words[start].text.startsWith('（')) return null
        val reading = StringBuilder()
        for (i in start until words.size) {
            reading.append(words[i].text.trim())
            if (reading.endsWith('）')) {
                val kana = reading.substring(1, reading.length - 1)
                return if (kana.isNotEmpty() && kana.all(::isKana)) i + 1 else null
            }
        }
        return null
    }

    private fun isKanji(char: Char) = char == '々' || Character.isIdeographic(char.code)

    private fun isKana(char: Char) = char in '\u3041'..'\u30FF' || char.isWhitespace()

    private val lrcTimeTag = Regex("""\[(\d{2,}):(\d{2})[.:](\d{2,3})]""")
    private val wordTimeTag = Regex("""<(\d{2,}):(\d{2})[.:](\d{2,3})>""")

    // [mm:ss.xx] 与 <mm:ss.xx> 的分组结构一致，共用换算
    private fun timeTagMs(match: MatchResult): Long? {
        val min = match.groupValues[1].toLongOrNull() ?: return null
        val sec = match.groupValues[2].toLongOrNull() ?: return null
        val msRaw = match.groupValues[3]
        val ms = msRaw.toLongOrNull() ?: return null
        return min * 60_000 + sec * 1000 + if (msRaw.length == 2) ms * 10 else ms
    }

    // 拆出行首连续的 [mm:ss.xx] 标签与其后的正文
    private fun splitLineTimes(rawLine: String): Pair<List<Long>, String> {
        var rest = rawLine.trim()
        val times = mutableListOf<Long>()
        while (true) {
            val match = lrcTimeTag.matchAt(rest, 0) ?: break
            times += timeTagMs(match) ?: break
            rest = rest.substring(match.range.last + 1)
        }
        return times to rest.trim()
    }

    // 本地 .lrc 常把重复段落写成一行多个时间标签，如 [00:12.00][01:30.00]副歌，每个标签各展开成一行
    fun parseLrc(lrcText: String): List<LyricLine> {
        return lrcText.lines().flatMap { rawLine ->
            val (times, text) = splitLineTimes(rawLine)
            if (times.isEmpty() || text.isEmpty()) emptyList() else times.map { LyricLine(timeMs = it, text = text) }
        }.sortedBy { it.timeMs }
    }

    private val qrcCheckRegex = Regex("""\[\d+,\d+][^(]*\(\d+,\d+\)""")
    private val yrcCheckRegex = Regex("""\[\d+,\d+]\(\d+,\d+,\d+\)""")

    // 本地歌词：自动嗅探 TTML / QRC / YRC / 增强型 LRC，并向下兼容普通 LRC 与同时间戳译文
    fun parseLocal(text: String): List<LyricLine> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()

        if (trimmed.startsWith("<tt") || trimmed.contains("<tt ") || trimmed.contains("<tt\n") || trimmed.contains("<tt\r")) {
            val ttmlLines = TtmlLyricParser.parse(text)
            if (ttmlLines.isNotEmpty()) return ttmlLines
        }

        if (trimmed.contains("<QrcInfos") || trimmed.contains("LyricContent=") || trimmed.contains("<Lyric_") || qrcCheckRegex.containsMatchIn(trimmed)) {
            val qrcLines = QrcLyricParser.parse(text)
            if (qrcLines.isNotEmpty()) return qrcLines
        }

        if (yrcCheckRegex.containsMatchIn(trimmed)) {
            val yrcLines = parseYrc(text)
            if (yrcLines.isNotEmpty()) return yrcLines
        }

        val parsed = text.lines().flatMap(::parseLocalRow).sortedBy { it.timeMs }
        val merged = ArrayList<LyricLine>(parsed.size)
        for (line in parsed) {
            val prev = merged.lastOrNull()
            if (prev != null && prev.timeMs == line.timeMs && prev.translation == null) {
                merged[merged.lastIndex] = prev.copy(translation = line.text)
            } else {
                merged += line
            }
        }
        return merged
    }

    private fun parseLocalRow(rawLine: String): List<LyricLine> {
        val (times, body) = splitLineTimes(rawLine)
        if (times.isEmpty() || body.isEmpty()) return emptyList()

        val angleTags = wordTimeTag.findAll(body).toList()
        val words = if (angleTags.isNotEmpty()) {
            parseWords(body, angleTags, times.first())
        } else {
            val bracketTags = lrcTimeTag.findAll(body).toList()
            if (bracketTags.isNotEmpty()) parseBracketWords(body, bracketTags, times.first()) else emptyList()
        }

        if (words.isEmpty()) {
            val plain = body.replace(wordTimeTag, "").replace(lrcTimeTag, "").trim()
            return if (plain.isEmpty()) emptyList() else times.map { LyricLine(timeMs = it, text = plain) }
        }

        val text = words.joinToString("") { it.text }.trim()
        if (text.isEmpty()) return emptyList()
        val duration = words.last().let { it.startOffsetMs + it.durationMs }
        return times.map { LyricLine(timeMs = it, durationMs = duration, text = text, words = words) }
    }

    // ESLyric 方括号逐字：[行起始]词1[词2起始]词2...[结束]
    private fun parseBracketWords(body: String, tags: List<MatchResult>, lineStartMs: Long): List<WordInfo> {
        val words = mutableListOf<WordInfo>()
        var prevTime = lineStartMs
        var prevTextStart = 0

        for (match in tags) {
            val tagMs = timeTagMs(match) ?: continue
            val wordText = body.substring(prevTextStart, match.range.first)
            if (wordText.isNotEmpty()) {
                val startOffset = (prevTime - lineStartMs).coerceAtLeast(0)
                val duration = (tagMs - prevTime).coerceAtLeast(0)
                words += WordInfo(wordText, startOffset, duration)
            }
            prevTime = tagMs
            prevTextStart = match.range.last + 1
        }

        if (prevTextStart < body.length) {
            val trailing = body.substring(prevTextStart)
            if (trailing.isNotBlank()) {
                val startOffset = (prevTime - lineStartMs).coerceAtLeast(0)
                words += WordInfo(trailing, startOffset, 0L)
            }
        }
        return words
    }

    // <起始>词<结束/下一词起始>：词的时长取到下一个标签的间隔，仅含空白的片段并入前一个词
    private fun parseWords(body: String, tags: List<MatchResult>, lineStartMs: Long): List<WordInfo> {
        val words = mutableListOf<WordInfo>()
        val leading = body.substring(0, tags[0].range.first)
        if (leading.isNotBlank()) words += WordInfo(leading, 0, 0)

        for (i in tags.indices) {
            val startMs = timeTagMs(tags[i]) ?: continue
            val segEnd = if (i + 1 < tags.size) tags[i + 1].range.first else body.length
            val segment = body.substring(tags[i].range.last + 1, segEnd)
            if (segment.isBlank()) {
                if (segment.isNotEmpty() && words.isNotEmpty()) {
                    words[words.lastIndex] = words.last().let { it.copy(text = it.text + segment) }
                }
                continue
            }
            val nextMs = tags.getOrNull(i + 1)?.let(::timeTagMs)
            val duration = if (nextMs != null) (nextMs - startMs).coerceAtLeast(0) else 0L
            words += WordInfo(segment, (startMs - lineStartMs).coerceAtLeast(0), duration)
        }
        return words
    }
}
