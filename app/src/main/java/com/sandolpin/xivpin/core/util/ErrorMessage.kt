package com.sandolpin.xivpin.core.util

import java.io.IOException
import retrofit2.HttpException

/** 画面に出す、人が読むためのエラー文。 */
fun Throwable.toUserMessage(): String = when (this) {
    is HttpException -> "サーバーから失敗が返りました(${code()})"
    is IOException -> "ネットワークに接続できません"
    else -> "読み込みに失敗しました"
}
