package com.sandolpin.xivpin.core.util

import androidx.core.text.HtmlCompat
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Pixivの作品説明は、改行(<br />)やリンク(<a>)を含むHTMLで返ってくる。
 * ここでは文字だけに直す(リンクの色付け・タップは未対応)。
 */
fun String.htmlToPlainText(): String =
    HtmlCompat.fromHtml(this, HtmlCompat.FROM_HTML_MODE_LEGACY).toString().trim()

private val DisplayFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm")

/** "2026-12-01T19:26:00+09:00" → 端末の時間帯での "2026/12/01 19:26"。読み取れなければ元の文字列。 */
fun formatPixivDate(iso: String): String = try {
    OffsetDateTime.parse(iso).atZoneSameInstant(ZoneId.systemDefault()).format(DisplayFormat)
} catch (e: Exception) {
    iso
}
