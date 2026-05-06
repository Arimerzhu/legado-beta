package io.legado.app.model.bookStore

import io.legado.app.data.entities.BookStoreSource
import io.legado.app.model.analyzeRule.AnalyzeUrl
import kotlinx.coroutines.coroutineContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader

/**
 * OPDS 协议适配器
 * OPDS 基于 Atom XML 格式，是电子书目录的标准协议
 * 参考: https://specs.opds.io/
 */
class OpdsAdapter(override val source: BookStoreSource) : BookStoreAdapter {

    override suspend fun search(keyword: String, page: Int): List<StoreBook> {
        val searchUrl = source.searchUrl
            ?: throw UnsupportedOperationException("未配置搜索 URL")
        val url = searchUrl
            .replace("{keyword}", keyword)
            .replace("{page}", page.toString())
        return fetchCatalog(url)
    }

    override suspend fun browse(url: String?): List<StoreBook> {
        val browseUrl = url ?: source.browseUrl ?: source.opdsUrl
        ?: throw UnsupportedOperationException("未配置浏览入口")
        return fetchCatalog(browseUrl)
    }

    override suspend fun getDetail(storeBook: StoreBook): StoreBookDetail {
        val entries = fetchCatalog(storeBook.detailUrl)
        val entry = entries.firstOrNull()
            ?: return StoreBookDetail(storeBook = storeBook, fullIntro = storeBook.intro)
        return StoreBookDetail(
            storeBook = entry,
            fullIntro = entry.intro,
            downloadLinks = parseDownloadLinks(storeBook.detailUrl)
        )
    }

    override suspend fun getDownloadUrl(detail: StoreBookDetail, format: String): String? {
        return detail.downloadLinks[format.lowercase()]
    }

    private suspend fun fetchCatalog(url: String): List<StoreBook> {
        val analyzeUrl = AnalyzeUrl(
            ruleUrl = url,
            source = null,
            coroutineContext = coroutineContext
        )
        val response = analyzeUrl.getResponseAwait()
        val body = response.body?.string() ?: return emptyList()
        return parseOpdsFeed(body, url)
    }

    /**
     * 解析 OPDS Catalog Feed (Atom XML)
     */
    private fun parseOpdsFeed(xml: String, baseUrl: String): List<StoreBook> {
        val books = mutableListOf<StoreBook>()
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = true
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        var inEntry = false
        var title = ""
        var author = ""
        var summary = ""
        var detailLink = ""
        var coverUrl: String? = null
        val formats = mutableListOf<String>()
        var currentHref = ""
        var currentRel = ""
        var currentType = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "entry" -> {
                            inEntry = true
                            title = ""
                            author = ""
                            summary = ""
                            detailLink = ""
                            coverUrl = null
                            formats.clear()
                        }
                        "title" -> if (inEntry) {
                            title = parser.nextText().trim()
                        }
                        "author" -> if (inEntry) {
                            // author 内可能有 name 子元素
                        }
                        "name" -> if (inEntry) {
                            val text = parser.nextText().trim()
                            if (text.isNotEmpty()) author = text
                        }
                        "summary", "content" -> if (inEntry) {
                            val text = parser.nextText().trim()
                            if (text.isNotEmpty()) summary = text
                        }
                        "link" -> if (inEntry) {
                            currentHref = parser.getAttributeValue(null, "href") ?: ""
                            currentRel = parser.getAttributeValue(null, "rel") ?: ""
                            currentType = parser.getAttributeValue(null, "type") ?: ""

                            when {
                                // 详情页链接 (entry 或 alternate)
                                currentRel.isEmpty() || currentRel == "alternate" -> {
                                    if (detailLink.isEmpty() && currentHref.isNotEmpty()) {
                                        detailLink = resolveUrl(baseUrl, currentHref)
                                    }
                                }
                                // 封面图片
                                currentRel == "http://opds-spec.org/image" ||
                                        currentRel == "http://opds-spec.org/image/thumbnail" -> {
                                    coverUrl = resolveUrl(baseUrl, currentHref)
                                }
                                // 下载链接 (acquisition)
                                currentRel.startsWith("http://opds-spec.org/acquisition") -> {
                                    val format = mimeTypeToFormat(currentType)
                                    if (format != null) {
                                        formats.add(format)
                                    }
                                }
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "entry" && inEntry) {
                        inEntry = false
                        if (title.isNotEmpty()) {
                            books.add(
                                StoreBook(
                                    name = title,
                                    author = author,
                                    coverUrl = coverUrl,
                                    intro = summary.take(200),
                                    detailUrl = detailLink,
                                    sourceUrl = source.sourceUrl,
                                    formats = formats.toList()
                                )
                            )
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return books
    }

    /**
     * 解析详情页的下载链接
     */
    private suspend fun parseDownloadLinks(url: String): Map<String, String> {
        val analyzeUrl = AnalyzeUrl(
            ruleUrl = url,
            source = null,
            coroutineContext = coroutineContext
        )
        val response = analyzeUrl.getResponseAwait()
        val body = response.body?.string() ?: return emptyMap()

        val links = mutableMapOf<String, String>()
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = true
        val parser = factory.newPullParser()
        parser.setInput(StringReader(body))

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.name == "link") {
                val rel = parser.getAttributeValue(null, "rel") ?: ""
                val href = parser.getAttributeValue(null, "href") ?: ""
                val type = parser.getAttributeValue(null, "type") ?: ""
                if (rel.startsWith("http://opds-spec.org/acquisition") && href.isNotEmpty()) {
                    val format = mimeTypeToFormat(type)
                    if (format != null) {
                        links[format] = resolveUrl(url, href)
                    }
                }
            }
            eventType = parser.next()
        }
        return links
    }

    companion object {

        private fun mimeTypeToFormat(mime: String): String? {
            return when {
                mime.contains("epub") -> "epub"
                mime.contains("pdf") -> "pdf"
                mime.contains("mobi") -> "mobi"
                mime.contains("txt") || mime.contains("plain") -> "txt"
                mime.contains("html") -> "html"
                else -> null
            }
        }

        private fun resolveUrl(base: String, relative: String): String {
            if (relative.startsWith("http://") || relative.startsWith("https://")) {
                return relative
            }
            return try {
                java.net.URL(java.net.URL(base), relative).toString()
            } catch (_: Exception) {
                relative
            }
        }
    }
}
