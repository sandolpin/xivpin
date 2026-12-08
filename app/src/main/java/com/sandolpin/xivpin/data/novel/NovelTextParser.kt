package com.sandolpin.xivpin.data.novel

import com.sandolpin.xivpin.data.model.NovelBlock
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * 小説の本文ページ(webview/v2/novel のHTML)から本文を取り出し、表示用に整える。
 *
 * HTMLの中に、`novel: {"id":..., "text":"本文...", ...}` のようなJSONが入っている、という前提で、
 * 「novel:」の後ろの { } をかっこの対応で切り出して読む。形式が変わると失敗する(その場合はエラーを出す)。
 *
 * 本文の記法(簡易対応):
 * - `[[rb:漢字 > かん]]` → 「漢字(かん)」(ルビは小さく上に出さず、かっこで併記)
 * - `[[jumpuri:題 > URL]]` → 題だけ(リンクにはしない)
 * - `[chapter:見出し]` → 見出し / `[newpage]` → 区切り線
 * - `[uploadedimage:ID]` → 画像 / `[pixivimage:ID]` → 「[挿絵: 作品ID]」の文字(画像は出さない)
 * - `[jump:n]` → 消す
 */
object NovelTextParser {

    class ParseException(message: String) : Exception(message)

    /** 本文1かたまりの目安の長さ。 */
    private const val CHUNK_SIZE = 1200

    private val Ruby = Regex("""\[\[rb:\s*(.*?)\s*>\s*(.*?)\s*]]""")
    private val JumpUri = Regex("""\[\[jumpuri:\s*(.*?)\s*>\s*.*?\s*]]""")
    private val Jump = Regex("""\[jump:\d+]""")
    private val Marker = Regex("""\[(newpage|chapter:[^\]]*|uploadedimage:\d+|pixivimage:[\d-]+)]""")

    fun parse(html: String, json: kotlinx.serialization.json.Json): List<NovelBlock> {
        val novel = extractNovelJson(html, json)
        val text = (novel["text"] as? JsonPrimitive)?.contentOrNull
            ?: throw ParseException("本文が見つかりませんでした")
        val images = readImages(novel["images"])
        return toBlocks(text, images)
    }

    private fun extractNovelJson(html: String, json: kotlinx.serialization.json.Json): JsonObject {
        val key = html.indexOf("novel:")
        val start = if (key >= 0) html.indexOf('{', key) else -1
        if (start < 0) throw ParseException("本文のデータが見つかりませんでした")
        val end = matchingBrace(html, start)
        if (end < 0) throw ParseException("本文のデータの形式が読み取れませんでした")
        return try {
            json.parseToJsonElement(html.substring(start, end + 1)).jsonObject
        } catch (e: Exception) {
            throw ParseException("本文のデータの形式が読み取れませんでした")
        }
    }

    /** start の { に対応する } の位置。文字列の中のかっこは数えない。 */
    private fun matchingBrace(s: String, start: Int): Int {
        var depth = 0
        var inString = false
        var i = start
        while (i < s.length) {
            val c = s[i]
            if (inString) {
                if (c == '\\') i++ else if (c == '"') inString = false
            } else when (c) {
                '"' -> inString = true
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return i
                }
            }
            i++
        }
        return -1
    }

    /** "images": { "ID": { "urls": { "original": "...", ... } } } → ID → URL */
    private fun readImages(element: JsonElement?): Map<String, String> {
        val obj = element as? JsonObject ?: return emptyMap()
        return obj.mapNotNull { (id, value) ->
            val urls = (value as? JsonObject)?.get("urls") as? JsonObject ?: return@mapNotNull null
            val url = listOf("original", "1200x1200", "480mw", "240mw", "128x128")
                .firstNotNullOfOrNull { (urls[it] as? JsonPrimitive)?.contentOrNull }
                ?: urls.values.firstNotNullOfOrNull { (it as? JsonPrimitive)?.contentOrNull }
            url?.let { id to it }
        }.toMap()
    }

    fun toBlocks(raw: String, images: Map<String, String>): List<NovelBlock> {
        val text = raw.replace("\r\n", "\n").replace('\r', '\n')
            .replace(Ruby) { "${it.groupValues[1]}(${it.groupValues[2]})" }
            .replace(JumpUri) { it.groupValues[1] }
            .replace(Jump, "")

        val blocks = ArrayList<NovelBlock>()
        var last = 0
        for (m in Marker.findAll(text)) {
            addText(blocks, text.substring(last, m.range.first))
            val token = m.groupValues[1]
            when {
                token == "newpage" -> blocks += NovelBlock.PageBreak
                token.startsWith("chapter:") -> blocks += NovelBlock.Chapter(token.removePrefix("chapter:").trim())
                token.startsWith("uploadedimage:") -> {
                    val url = images[token.removePrefix("uploadedimage:")]
                    if (url != null) blocks += NovelBlock.Image(url) else addText(blocks, "[挿絵]")
                }
                token.startsWith("pixivimage:") -> addText(blocks, "[挿絵: 作品ID ${token.removePrefix("pixivimage:")}]")
            }
            last = m.range.last + 1
        }
        addText(blocks, text.substring(last))
        return blocks
    }

    /** 長い文章を、行の区切りで CHUNK_SIZE 程度ずつに分けて足す。 */
    private fun addText(out: MutableList<NovelBlock>, text: String) {
        val trimmed = text.trim('\n')
        if (trimmed.isBlank()) return
        val buffer = StringBuilder()
        for (line in trimmed.split('\n')) {
            if (buffer.isNotEmpty() && buffer.length + line.length > CHUNK_SIZE) {
                out += NovelBlock.Text(buffer.toString().trimEnd('\n'))
                buffer.clear()
            }
            buffer.append(line).append('\n')
        }
        if (buffer.isNotBlank()) out += NovelBlock.Text(buffer.toString().trimEnd('\n'))
    }
}
