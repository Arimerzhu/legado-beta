package io.legado.app.data.entities

import android.os.Parcelable
import android.text.TextUtils
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.legado.app.constant.AppPattern
import io.legado.app.utils.splitNotBlank
import kotlinx.parcelize.Parcelize

/**
 * 书城来源 — 支持 OPDS、REST API 等协议的书籍目录源
 */
@Parcelize
@Entity(
    tableName = "bookStoreSources",
    indices = [(Index(value = ["sourceUrl"], unique = false))]
)
data class BookStoreSource(
    @PrimaryKey
    var sourceUrl: String = "",
    // 名称
    var sourceName: String = "",
    // 图标
    var sourceIcon: String = "",
    // 分组
    var sourceGroup: String? = null,
    // 注释
    var sourceComment: String? = null,
    // 类型: 0=OPDS, 1=Web API
    @ColumnInfo(defaultValue = "0")
    var sourceType: Int = 0,
    // 是否启用
    @ColumnInfo(defaultValue = "1")
    var enabled: Boolean = true,
    // 自定义请求头 (JSON)
    var header: String? = null,
    // 手动排序
    @ColumnInfo(defaultValue = "0")
    var customOrder: Int = 0,
    // 最后更新时间
    @ColumnInfo(defaultValue = "0")
    var lastUpdateTime: Long = 0,
    // OPDS 入口 URL
    var opdsUrl: String? = null,
    // 搜索 URL 模板 (用 {keyword} 和 {page} 作占位符)
    var searchUrl: String? = null,
    // 详情 URL 模板 (用 {id} 作占位符)
    var detailUrl: String? = null,
    // 下载 URL 模板
    var downloadUrl: String? = null,
    // 分类/浏览入口 URL
    var browseUrl: String? = null,
    // 网页抓取规则 (JSON)
    var ruleSearch: String? = null,
    var ruleBookList: String? = null,
    var ruleDetail: String? = null
) : Parcelable {

    override fun equals(other: Any?): Boolean {
        if (other is BookStoreSource) {
            return other.sourceUrl == sourceUrl
        }
        return false
    }

    override fun hashCode(): Int {
        return sourceUrl.hashCode()
    }

    fun getDisplayNameGroup(): String {
        return if (sourceGroup.isNullOrBlank()) {
            sourceName
        } else {
            String.format("%s (%s)", sourceName, sourceGroup)
        }
    }

    fun addGroup(groups: String): BookStoreSource {
        sourceGroup?.splitNotBlank(AppPattern.splitGroupRegex)?.toHashSet()?.let {
            it.addAll(groups.splitNotBlank(AppPattern.splitGroupRegex))
            sourceGroup = TextUtils.join(",", it)
        }
        if (sourceGroup.isNullOrBlank()) sourceGroup = groups
        return this
    }

    fun removeGroup(groups: String): BookStoreSource {
        sourceGroup?.splitNotBlank(AppPattern.splitGroupRegex)?.toHashSet()?.let {
            it.removeAll(groups.splitNotBlank(AppPattern.splitGroupRegex).toSet())
            sourceGroup = TextUtils.join(",", it)
        }
        return this
    }

    companion object {
        const val TYPE_OPDS = 0
        const val TYPE_WEB_API = 1
    }
}
