package io.legado.app.model.bookStore

/**
 * 书城书籍 — 轻量级 DTO，用于书城浏览和搜索结果
 */
data class StoreBook(
    val name: String,
    val author: String,
    val coverUrl: String?,
    val intro: String?,
    val detailUrl: String,
    val sourceUrl: String,
    val formats: List<String> = emptyList(),
    val category: String? = null
)

/**
 * 书城书籍详情
 */
data class StoreBookDetail(
    val storeBook: StoreBook,
    val fullIntro: String?,
    val publisher: String? = null,
    val publishDate: String? = null,
    val isbn: String? = null,
    val language: String? = null,
    val downloadLinks: Map<String, String> = emptyMap()  // format -> url
)
