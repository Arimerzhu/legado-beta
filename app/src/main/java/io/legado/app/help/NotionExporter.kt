package io.legado.app.help

import io.legado.app.data.appDb
import io.legado.app.utils.GSON
import io.legado.app.utils.JsonObject
import io.legado.app.utils.add
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

object NotionExporter {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun exportToNotion(token: String, databaseId: String) = withContext(IO) {
        val bookmarks = appDb.bookmarkDao.all
        if (bookmarks.isEmpty()) return@withContext

        val grouped = bookmarks.groupBy { it.bookName }

        grouped.forEach { (bookName, bookMarks) ->
            val author = bookMarks.firstOrNull()?.bookAuthor ?: ""
            createPage(token, databaseId, bookName, author, bookMarks)
        }
    }

    private fun createPage(
        token: String,
        databaseId: String,
        bookName: String,
        author: String,
        marks: List<io.legado.app.data.entities.Bookmark>
    ) {
        val children = mutableListOf<JsonObject>()

        marks.forEach { mark ->
            if (mark.bookText.isNotBlank()) {
                children.add(createQuoteBlock(mark.bookText))
            }
            if (mark.content.isNotBlank()) {
                children.add(createParagraphBlock(mark.content))
            }
            children.add(createParagraphBlock("---"))
        }

        val body = JsonObject().apply {
            add("parent", JsonObject().apply {
                add("database_id", databaseId)
            })
            add("properties", JsonObject().apply {
                add("Name", JsonObject().apply {
                    add("title", com.google.gson.JsonArray().apply {
                        add(JsonObject().apply {
                            add("text", JsonObject().apply {
                                add("content", "$bookName - $author")
                            })
                        })
                    })
                })
            })
            add("children", com.google.gson.JsonArray().apply {
                children.forEach { add(it) }
            })
        }

        val json = GSON.toJson(body)
        val request = Request.Builder()
            .url("https://api.notion.com/v1/pages")
            .addHeader("Authorization", "Bearer $token")
            .addHeader("Notion-Version", "2022-06-28")
            .addHeader("Content-Type", "application/json")
            .post(json.toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw Exception("Notion API error: ${response.code} ${response.message}")
            }
        }
    }

    private fun createQuoteBlock(text: String): JsonObject {
        return JsonObject().apply {
            add("object", "block")
            add("type", "quote")
            add("quote", JsonObject().apply {
                add("rich_text", com.google.gson.JsonArray().apply {
                    add(JsonObject().apply {
                        add("text", JsonObject().apply {
                            add("content", text.take(2000))
                        })
                    })
                })
            })
        }
    }

    private fun createParagraphBlock(text: String): JsonObject {
        return JsonObject().apply {
            add("object", "block")
            add("type", "paragraph")
            add("paragraph", JsonObject().apply {
                add("rich_text", com.google.gson.JsonArray().apply {
                    add(JsonObject().apply {
                        add("text", JsonObject().apply {
                            add("content", text.take(2000))
                        })
                    })
                })
            })
        }
    }
}
