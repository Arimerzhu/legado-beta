package io.legado.app.model.bookStore

import io.legado.app.data.appDb

object BookRecommender {

    /**
     * 获取相关推荐书籍
     * 策略：同作者作品优先 → 相同关键词次之
     */
    suspend fun getRecommendations(
        bookName: String,
        bookAuthor: String,
        currentSourceUrl: String,
        limit: Int = 10
    ): List<StoreBook> {
        val sources = appDb.bookStoreSourceDao.all.filter { it.enabled }
        if (sources.isEmpty()) return emptyList()

        val results = mutableListOf<StoreBook>()
        val seenNames = mutableSetOf<String>()

        // 优先搜索同作者作品
        if (bookAuthor.isNotBlank()) {
            for (source in sources) {
                if (source.sourceUrl == currentSourceUrl) continue
                try {
                    val adapter = BookStoreManager.createAdapter(source)
                    val books = adapter.search(bookAuthor)
                    books.filter { it.name != bookName && it.name !in seenNames }
                        .take(3)
                        .forEach {
                            results.add(it)
                            seenNames.add(it.name)
                        }
                } catch (_: Exception) {
                }
            }
        }

        // 用书名关键词搜索
        val keywords = extractKeywords(bookName)
        for (keyword in keywords) {
            if (results.size >= limit) break
            for (source in sources) {
                if (source.sourceUrl == currentSourceUrl) continue
                try {
                    val adapter = BookStoreManager.createAdapter(source)
                    val books = adapter.search(keyword)
                    books.filter { it.name != bookName && it.name !in seenNames }
                        .take(2)
                        .forEach {
                            results.add(it)
                            seenNames.add(it.name)
                        }
                } catch (_: Exception) {
                }
            }
        }

        return results.take(limit)
    }

    private fun extractKeywords(bookName: String): List<String> {
        val clean = bookName.replace(Regex("[《》「」『』（）\\[\\]【】]"), "").trim()
        if (clean.length <= 2) return listOf(clean)

        val words = clean.split(Regex("[\\s,，.。、·:：;；]+"))
            .filter { it.length >= 2 }

        return if (words.isNotEmpty()) words.take(2) else listOf(clean.take(4))
    }
}
