package io.legado.app.help

import android.content.Context
import android.net.Uri
import io.legado.app.data.appDb
import io.legado.app.utils.FileDoc
import io.legado.app.utils.createFileIfNotExist
import io.legado.app.utils.openOutputStream
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ObsidianExporter {

    suspend fun exportToVault(context: Context, vaultUri: Uri) = withContext(IO) {
        val dirDoc = FileDoc.fromUri(vaultUri, true)
        val bookmarks = appDb.bookmarkDao.all
        if (bookmarks.isEmpty()) return@withContext

        // 按书名分组
        val grouped = bookmarks.groupBy { "${it.bookName} - ${it.bookAuthor}" }

        grouped.forEach { (bookKey, bookMarks) ->
            val fileName = "$bookKey.md"
            val fileDoc = dirDoc.createFileIfNotExist(fileName)
            fileDoc.openOutputStream().getOrThrow().use { os ->
                val writer = os.bufferedWriter()
                writer.write("# $bookKey\n\n")
                writer.write("---\n\n")

                val byChapter = bookMarks.groupBy { it.chapterName }
                byChapter.forEach { (chapterName, marks) ->
                    writer.write("## $chapterName\n\n")
                    marks.forEach { mark ->
                        if (mark.bookText.isNotBlank()) {
                            writer.write("> ${mark.bookText}\n\n")
                        }
                        if (mark.content.isNotBlank()) {
                            writer.write("${mark.content}\n\n")
                        }
                    }
                }
                writer.flush()
            }
        }
    }
}
