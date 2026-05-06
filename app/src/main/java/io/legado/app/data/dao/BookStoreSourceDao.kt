package io.legado.app.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import io.legado.app.data.entities.BookStoreSource
import kotlinx.coroutines.flow.Flow

@Dao
interface BookStoreSourceDao {

    @Query("select * from bookStoreSources where sourceUrl = :key")
    fun getByKey(key: String): BookStoreSource?

    @get:Query("SELECT * FROM bookStoreSources order by customOrder")
    val all: List<BookStoreSource>

    @get:Query("select count(sourceUrl) from bookStoreSources")
    val size: Int

    @Query("SELECT * FROM bookStoreSources order by customOrder")
    fun flowAll(): Flow<List<BookStoreSource>>

    @Query("SELECT * FROM bookStoreSources where enabled = 1 order by customOrder")
    fun flowEnabled(): Flow<List<BookStoreSource>>

    @Query(
        """SELECT * FROM bookStoreSources
        where sourceName like '%' || :key || '%'
        or sourceUrl like '%' || :key || '%'
        or sourceGroup like '%' || :key || '%'
        or sourceComment like '%' || :key || '%'
        order by customOrder"""
    )
    fun flowSearch(key: String): Flow<List<BookStoreSource>>

    @get:Query("select min(customOrder) from bookStoreSources")
    val minOrder: Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(vararg source: BookStoreSource)

    @Update
    fun update(vararg source: BookStoreSource)

    @Delete
    fun delete(vararg source: BookStoreSource)

    @Query("delete from bookStoreSources where sourceUrl = :sourceUrl")
    fun delete(sourceUrl: String)

    @Query("select exists(select 1 from bookStoreSources where sourceUrl = :key)")
    fun has(key: String): Boolean

    @Query("update bookStoreSources set enabled = :enable where sourceUrl = :sourceUrl")
    fun enable(sourceUrl: String, enable: Boolean)
}
