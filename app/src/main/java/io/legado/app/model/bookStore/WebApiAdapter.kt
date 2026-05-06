package io.legado.app.model.bookStore

import io.legado.app.data.entities.BookStoreSource
import io.legado.app.model.analyzeRule.AnalyzeUrl
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject
import kotlinx.coroutines.coroutineContext

/**
 * REST API 适配器 — 支持 Open Library 等 JSON API
 */
class WebApiAdapter(override val source: BookStoreSource) : BookStoreAdapter {

    override suspend fun search(keyword: String, page: Int): List<StoreBook> {
        val searchUrl = source.searchUrl
            ?: throw UnsupportedOperationException("未配置搜索 URL")
        val url = searchUrl
            .replace("{keyword}", keyword)
            .replace("{page}", page.toString())
        val body = fetchUrl(url)
        return parseSearchResult(body)
    }

    override suspend fun browse(url: String?): List<StoreBook> {
        val browseUrl = url ?: source.browseUrl
        ?: throw UnsupportedOperationException("未配置浏览入口")
        val body = fetchUrl(browseUrl)
        return parseSearchResult(body)
    }

    override suspend fun getDetail(storeBook: StoreBook): StoreBookDetail {
        val body = fetchUrl(storeBook.detailUrl)
        return parseDetail(body, storeBook)
    }

    override suspend fun getDownloadUrl(detail: StoreBookDetail, format: String): String? {
        return detail.downloadLinks[format.lowercase()]
    }

    private suspend fun fetchUrl(url: String): String {
        val analyzeUrl = AnalyzeUrl(
            ruleUrl = url,
            source = null,
            coroutineContext = coroutineContext
        )
        val response = analyzeUrl.getResponseAwait()
        return response.body?.string() ?: ""
    }

    /**
     * 解析搜索结果 — 适配 Open Library Search API
     * API: https://openlibrary.org/search.json?q={keyword}&page={page}
     */
    private fun parseSearchResult(json: String): List<StoreBook> {
        val result = mutableListOf<StoreBook>()
        try {
            val root = GSON.fromJsonObject<Map<String, Any>>(json).getOrNull() ?: return result
            val docs = root["docs"] as? List<*> ?: return result

            for (doc in docs) {
                if (doc !is Map<*, *>) continue
                val title = doc["title"] as? String ?: continue
                val authorNames = doc["author_name"] as? List<*>
                val author = authorNames?.firstOrNull()?.toString() ?: ""
                val coverId = doc["cover_i"] as? Number
                val coverUrl = coverId?.let {
                    "https://covers.openlibrary.org/b/id/$it-M.jpg"
                }
                val key = doc["key"] as? String ?: ""
                val editions = doc["edition_key"] as? List<*>
                val firstEdition = editions?.firstOrNull()?.toString()

                // 检测可用格式
                val formats = mutableListOf<String>()
                val ebookAccess = doc["ebook_access"] as? String
                if (ebookAccess == "public" || ebookAccess == "borrowable") {
                    formats.add("epub")
                    formats.add("pdf")
                }
                val hasFulltext = doc["has_fulltext"] as? Boolean ?: false
                if (hasFulltext) {
                    formats.add("txt")
                }

                val detailUrl = if (firstEdition != null) {
                    "https://openlibrary.org/books/$firstEdition.json"
                } else {
                    "https://openlibrary.org$key.json"
                }

                result.add(
                    StoreBook(
                        name = title,
                        author = author,
                        coverUrl = coverUrl,
                        intro = (doc["first_sentence"] as? List<*>)?.firstOrNull()?.toString(),
                        detailUrl = detailUrl,
                        sourceUrl = source.sourceUrl,
                        formats = formats
                    )
                )
            }
        } catch (_: Exception) {
        }
        return result
    }

    /**
     * 解析书籍详情 — 适配 Open Library Edition API
     */
    private fun parseDetail(json: String, storeBook: StoreBook): StoreBookDetail {
        try {
            val root = GSON.fromJsonObject<Map<String, Any>>(json).getOrNull()
                ?: return StoreBookDetail(storeBook = storeBook, fullIntro = storeBook.intro)

            val title = root["title"] as? String ?: storeBook.name
            val publishers = root["publishers"] as? List<*>
            val publisher = publishers?.firstOrNull()?.toString()
            val publishDate = root["publish_date"] as? String
            val isbnList = root["isbn_13"] as? List<*> ?: root["isbn_10"] as? List<*>
            val isbn = isbnList?.firstOrNull()?.toString()
            val description = root["description"]
            val fullIntro = when (description) {
                is String -> description
                is Map<*, *> -> description["value"]?.toString()
                else -> storeBook.intro
            }
            val languages = root["languages"] as? List<*>
            val language = languages?.firstOrNull()?.let {
                (it as? Map<*, *>)?.get("key")?.toString()?.substringAfterLast("/")
            }

            // 下载链接
            val downloadLinks = mutableMapOf<String, String>()
            val key = root["key"] as? String
            if (key != null) {
                val ocaId = root["ocaid"] as? String
                if (ocaId != null) {
                    downloadLinks["pdf"] = "https://archive.org/download/$ocaId/${ocaId}.pdf"
                    downloadLinks["epub"] = "https://archive.org/download/$ocaId/${ocaId}.epub"
                    downloadLinks["txt"] = "https://archive.org/download/$ocaId/${ocaId}_djvu.txt"
                }
            }

            val updatedBook = storeBook.copy(
                name = title,
                coverUrl = storeBook.coverUrl
            )

            return StoreBookDetail(
                storeBook = updatedBook,
                fullIntro = fullIntro,
                publisher = publisher,
                publishDate = publishDate,
                isbn = isbn,
                language = language,
                downloadLinks = downloadLinks
            )
        } catch (_: Exception) {
            return StoreBookDetail(storeBook = storeBook, fullIntro = storeBook.intro)
        }
    }

    companion object {
        /**
         * 创建 Open Library 适配器
         */
        fun createOpenLibrary(): WebApiAdapter {
            return WebApiAdapter(
                BookStoreSource(
                    sourceUrl = "https://openlibrary.org",
                    sourceName = "Open Library",
                    sourceType = BookStoreSource.TYPE_WEB_API,
                    searchUrl = "https://openlibrary.org/search.json?q={keyword}&page={page}&limit=20",
                    browseUrl = "https://openlibrary.org/subjects/science_fiction.json?limit=20",
                    detailUrl = "https://openlibrary.org{key}.json"
                )
            )
        }
    }
}
