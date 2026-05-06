package io.legado.app.ui.bookStore.detail

import android.app.Application
import io.legado.app.base.BaseViewModel
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookStoreSource
import io.legado.app.model.analyzeRule.AnalyzeUrl
import io.legado.app.model.bookStore.BookStoreManager
import io.legado.app.model.bookStore.StoreBook
import io.legado.app.model.bookStore.StoreBookDetail
import io.legado.app.model.localBook.LocalBook
import kotlinx.coroutines.coroutineContext

class StoreBookDetailViewModel(application: Application) : BaseViewModel(application) {

    var availableFormats: List<String> = emptyList()
    var downloadLinks: Map<String, String> = emptyMap()

    fun loadDetail(
        sourceUrl: String,
        detailUrl: String,
        formats: List<String>,
        onSuccess: (StoreBookDetail) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        execute {
            val source = appDb.bookStoreSourceDao.getByKey(sourceUrl)
                ?: throw Exception("书城来源不存在")
            val adapter = BookStoreManager.createAdapter(source)
            val storeBook = StoreBook(
                name = "",
                author = "",
                coverUrl = null,
                intro = null,
                detailUrl = detailUrl,
                sourceUrl = sourceUrl,
                formats = formats
            )
            adapter.getDetail(storeBook)
        }.onSuccess {
            onSuccess(it)
        }.onError {
            onError(it)
        }
    }

    /**
     * 搜索其他版本（同名书籍在不同来源中的结果）
     */
    suspend fun searchOtherVersions(
        bookName: String,
        currentSourceUrl: String
    ): List<StoreBook> {
        val sources = appDb.bookStoreSourceDao.all.filter { it.enabled }
        val results = mutableListOf<StoreBook>()

        for (source in sources) {
            if (source.sourceUrl == currentSourceUrl) continue
            try {
                val adapter = BookStoreManager.createAdapter(source)
                val books = adapter.search(bookName)
                // 只保留名称高度匹配的结果
                books.filter { isNameSimilar(it.name, bookName) }
                    .take(2)
                    .forEach { results.add(it) }
            } catch (_: Exception) {
            }
        }
        return results
    }

    private fun isNameSimilar(name1: String, name2: String): Boolean {
        val clean1 = name1.replace(Regex("[《》「」『』（）\\[\\]【】\\s]"), "")
        val clean2 = name2.replace(Regex("[《》「」『』（）\\[\\]【】\\s]"), "")
        return clean1 == clean2 || clean1.contains(clean2) || clean2.contains(clean1)
    }

    fun downloadAndImport(
        url: String,
        fileName: String,
        onProgress: () -> Unit,
        onSuccess: (Book) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        execute {
            onProgress()
            val analyzeUrl = AnalyzeUrl(
                ruleUrl = url,
                source = null,
                coroutineContext = coroutineContext
            )
            val response = analyzeUrl.getResponseAwait()
            val inputStream = response.body?.byteStream()
                ?: throw Exception("下载失败：响应为空")

            val uri = inputStream.use { stream ->
                LocalBook.saveBookFile(stream, fileName)
            }

            LocalBook.importFile(uri)
        }.onSuccess {
            onSuccess(it)
        }.onError {
            onError(it)
        }
    }
}
