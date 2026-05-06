package io.legado.app.data.entities

import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "bookAnnotations",
    primaryKeys = ["bookUrl", "chapterIndex", "startPos", "endPos"],
    indices = [(Index(value = ["bookUrl", "chapterIndex"]))]
)
data class BookAnnotation(
    val bookUrl: String = "",
    val chapterIndex: Int = 0,
    val startPos: Int = 0,
    val endPos: Int = 0,
    val selectedText: String = "",
    val annotation: String = "",
    // 类型: 0=典故, 1=人物, 2=背景, 3=用户自定义
    val type: Int = TYPE_USER,
    val isUserAdded: Boolean = false
) {
    companion object {
        const val TYPE_ALLUSION = 0    // 典故
        const val TYPE_CHARACTER = 1   // 人物
        const val TYPE_BACKGROUND = 2  // 背景
        const val TYPE_USER = 3        // 用户自定义
    }
}
