package io.legado.app.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.legado.app.data.entities.BookAnnotation

@Dao
interface BookAnnotationDao {

    @Query("select * from bookAnnotations where bookUrl = :bookUrl and chapterIndex = :chapterIndex")
    fun getByChapter(bookUrl: String, chapterIndex: Int): List<BookAnnotation>

    @Query(
        """select * from bookAnnotations
        where bookUrl = :bookUrl and chapterIndex = :chapterIndex
        and startPos <= :pos and endPos >= :pos"""
    )
    fun getByPosition(bookUrl: String, chapterIndex: Int, pos: Int): BookAnnotation?

    @Query("select * from bookAnnotations where bookUrl = :bookUrl")
    fun getByBook(bookUrl: String): List<BookAnnotation>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(vararg annotation: BookAnnotation)

    @Delete
    fun delete(vararg annotation: BookAnnotation)

    @Query("delete from bookAnnotations where bookUrl = :bookUrl and isUserAdded = 1")
    fun deleteUserAnnotations(bookUrl: String)

    @Query("select count(*) from bookAnnotations where bookUrl = :bookUrl")
    fun getCount(bookUrl: String): Int
}
