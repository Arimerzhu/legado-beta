package io.legado.app.model.bookStore

import io.legado.app.data.entities.BookStoreSource

/**
 * 书城来源适配器接口
 */
interface BookStoreAdapter {

    val source: BookStoreSource

    /**
     * 搜索书籍
     */
    suspend fun search(keyword: String, page: Int = 1): List<StoreBook>

    /**
     * 浏览分类/目录
     * @param url 浏览入口 URL，null 时使用默认入口
     */
    suspend fun browse(url: String? = null): List<StoreBook>

    /**
     * 获取书籍详情
     */
    suspend fun getDetail(storeBook: StoreBook): StoreBookDetail

    /**
     * 获取下载链接
     * @param format 格式: epub, pdf, txt 等
     * @return 下载 URL，null 表示不支持该格式
     */
    suspend fun getDownloadUrl(detail: StoreBookDetail, format: String): String?
}
