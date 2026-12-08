package com.sandolpin.xivpin.ui.feature.search

/** 読み込み中・成功・失敗の3状態。検索トップの、独立して読み込む各欄(人気タグ、ブックマークの分類)で使う。 */
sealed interface Loadable<out T> {
    data object Loading : Loadable<Nothing>
    data class Loaded<T>(val value: T) : Loadable<T>
    data object Failed : Loadable<Nothing>
}
