package io.legado.app.ui.bookStore

import android.app.Application
import io.legado.app.base.BaseViewModel
import io.legado.app.data.appDb
import io.legado.app.data.entities.BookStoreSource
import io.legado.app.model.bookStore.BookStoreAdapter
import io.legado.app.model.bookStore.BookStoreManager
import io.legado.app.model.bookStore.StoreBook

class BookStoreViewModel(application: Application) : BaseViewModel(application) {

    private var currentAdapter: BookStoreAdapter? = null

    fun browse(
        source: BookStoreSource,
        url: String? = null,
        onSuccess: (List<StoreBook>) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        execute {
            val adapter = BookStoreManager.createAdapter(source)
            currentAdapter = adapter
            adapter.browse(url)
        }.onSuccess {
            onSuccess(it)
        }.onError {
            onError(it)
        }
    }

    fun search(
        source: BookStoreSource,
        keyword: String,
        onSuccess: (List<StoreBook>) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        execute {
            val adapter = BookStoreManager.createAdapter(source)
            currentAdapter = adapter
            adapter.search(keyword)
        }.onSuccess {
            onSuccess(it)
        }.onError {
            onError(it)
        }
    }

    fun searchAll(
        keyword: String,
        onSuccess: (List<StoreBook>) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        execute {
            BookStoreManager.searchAll(keyword)
        }.onSuccess {
            onSuccess(it)
        }.onError {
            onError(it)
        }
    }

    fun getEnabledSources(): List<BookStoreSource> {
        return appDb.bookStoreSourceDao.all.filter { it.enabled }
    }

    fun getAllSources(): List<BookStoreSource> {
        return appDb.bookStoreSourceDao.all
    }

    fun topSource(source: BookStoreSource) {
        execute {
            val minOrder = appDb.bookStoreSourceDao.minOrder - 1
            appDb.bookStoreSourceDao.update(source.copy(customOrder = minOrder))
        }
    }

    fun deleteSource(source: BookStoreSource) {
        execute {
            appDb.bookStoreSourceDao.delete(source)
        }
    }

    fun toggleSource(source: BookStoreSource) {
        execute {
            appDb.bookStoreSourceDao.enable(source.sourceUrl, !source.enabled)
        }
    }

    /**
     * 从社区仓库导入书源
     */
    fun importCommunitySources(onResult: (Boolean) -> Unit) {
        execute {
            val communityUrls = listOf(
                "https://raw.githubusercontent.com/legado-bookstore/community-sources/main/community-sources.json"
            )
            var imported = false
            for (url in communityUrls) {
                try {
                    val analyzeUrl = io.legado.app.model.analyzeRule.AnalyzeUrl(
                        ruleUrl = url,
                        source = null,
                        coroutineContext = coroutineContext
                    )
                    val response = analyzeUrl.getResponseAwait()
                    val json = response.body?.string() ?: continue
                    BookStoreManager.importDefaultSources(json)
                    imported = true
                    break
                } catch (_: Exception) {
                }
            }
            // 远程失败时从本地 assets 加载
            if (!imported) {
                try {
                    val json = getApplication<Application>().assets
                        .open("defaultData/community-sources.json")
                        .bufferedReader().use { it.readText() }
                    BookStoreManager.importDefaultSources(json)
                    imported = true
                } catch (_: Exception) {
                }
            }
            imported
        }.onSuccess {
            onResult(it)
        }.onError {
            onResult(false)
        }
    }
}
