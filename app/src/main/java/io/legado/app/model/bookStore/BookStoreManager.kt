package io.legado.app.model.bookStore

import io.legado.app.data.appDb
import io.legado.app.data.entities.BookStoreSource

/**
 * 书城管理器 — 统一管理书城来源和适配器
 */
object BookStoreManager {

    /**
     * 根据来源创建适配器
     */
    fun createAdapter(source: BookStoreSource): BookStoreAdapter {
        return when (source.sourceType) {
            BookStoreSource.TYPE_OPDS -> OpdsAdapter(source)
            BookStoreSource.TYPE_WEB_API -> WebApiAdapter(source)
            else -> throw UnsupportedOperationException("不支持的书城来源类型: ${source.sourceType}")
        }
    }

    /**
     * 获取所有启用的书城来源
     */
    fun getEnabledSources(): List<BookStoreSource> {
        return appDb.bookStoreSourceDao.all.filter { it.enabled }
    }

    /**
     * 获取所有书城来源
     */
    fun getAllSources(): List<BookStoreSource> {
        return appDb.bookStoreSourceDao.all
    }

    /**
     * 搜索所有启用来源
     */
    suspend fun searchAll(keyword: String): List<StoreBook> {
        val sources = getEnabledSources()
        val results = mutableListOf<StoreBook>()
        for (source in sources) {
            try {
                val adapter = createAdapter(source)
                results.addAll(adapter.search(keyword))
            } catch (_: Exception) {
            }
        }
        return results
    }

    /**
     * 保存书城来源
     */
    fun saveSource(source: BookStoreSource) {
        if (appDb.bookStoreSourceDao.has(source.sourceUrl)) {
            appDb.bookStoreSourceDao.update(source)
        } else {
            appDb.bookStoreSourceDao.insert(source)
        }
    }

    /**
     * 删除书城来源
     */
    fun deleteSource(sourceUrl: String) {
        appDb.bookStoreSourceDao.delete(sourceUrl)
    }

    /**
     * 导入预置书城来源
     */
    fun importDefaultSources(json: String) {
        val sources = try {
            io.legado.app.utils.GSON.fromJsonArray<BookStoreSource>(json).getOrNull()
        } catch (_: Exception) {
            null
        }
        sources?.forEach { source ->
            if (!appDb.bookStoreSourceDao.has(source.sourceUrl)) {
                appDb.bookStoreSourceDao.insert(source)
            }
        }
    }
}
