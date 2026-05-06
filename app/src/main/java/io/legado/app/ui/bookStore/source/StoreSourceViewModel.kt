package io.legado.app.ui.bookStore.source

import android.app.Application
import io.legado.app.base.BaseViewModel
import io.legado.app.data.appDb
import io.legado.app.data.entities.BookStoreSource

class StoreSourceViewModel(application: Application) : BaseViewModel(application) {

    fun saveSource(source: BookStoreSource) {
        execute {
            if (appDb.bookStoreSourceDao.has(source.sourceUrl)) {
                appDb.bookStoreSourceDao.update(source)
            } else {
                appDb.bookStoreSourceDao.insert(source)
            }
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

    fun topSource(source: BookStoreSource) {
        execute {
            val minOrder = appDb.bookStoreSourceDao.minOrder - 1
            appDb.bookStoreSourceDao.update(source.copy(customOrder = minOrder))
        }
    }
}
