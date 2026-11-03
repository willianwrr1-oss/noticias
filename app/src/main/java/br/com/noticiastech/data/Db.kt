package br.com.noticiastech.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "sources")
data class Source(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val siteUrl: String,
    val feedUrl: String? = null,
    val enabled: Boolean = true,
    val lastSync: Long = 0,
    val lastError: String? = null
)

@Entity(
    tableName = "articles",
    indices = [Index("sourceId"), Index("publishedAt")]
)
data class Article(
    @PrimaryKey val url: String,
    val sourceId: Long,
    val title: String,
    val summary: String,
    val imageUrl: String?,
    val publishedAt: Long,
    val category: String?,
    val read: Boolean = false,
    val favorite: Boolean = false
)

data class ArticleWithSource(
    @Embedded val article: Article,
    val sourceName: String
)

@Dao
interface SourceDao {
    @Query("SELECT * FROM sources ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Source>>

    @Query("SELECT * FROM sources")
    suspend fun all(): List<Source>

    @Query("SELECT * FROM sources WHERE enabled = 1")
    suspend fun enabled(): List<Source>

    @Query("SELECT * FROM sources WHERE id = :id")
    suspend fun byId(id: Long): Source?

    @Insert
    suspend fun insert(source: Source): Long

    @Update
    suspend fun update(source: Source)

    @Query("UPDATE sources SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE sources SET feedUrl = :feed, lastSync = :ts, lastError = :err WHERE id = :id")
    suspend fun setSync(id: Long, feed: String?, ts: Long, err: String?)

    @Query("DELETE FROM sources WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ArticleDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(list: List<Article>)

    @Query(
        """
        SELECT a.*, s.name AS sourceName
        FROM articles a
        INNER JOIN sources s ON s.id = a.sourceId
        WHERE s.enabled = 1
          AND (:sourceId = 0 OR a.sourceId = :sourceId)
          AND (:onlyUnread = 0 OR a.read = 0)
          AND (:onlyFav = 0 OR a.favorite = 1)
          AND (:q = '' OR a.title LIKE '%' || :q || '%' OR a.summary LIKE '%' || :q || '%')
        ORDER BY a.publishedAt DESC
        LIMIT 600
        """
    )
    fun observe(
        sourceId: Long,
        onlyUnread: Boolean,
        onlyFav: Boolean,
        q: String
    ): Flow<List<ArticleWithSource>>

    @Query(
        """
        SELECT COUNT(*) FROM articles a
        INNER JOIN sources s ON s.id = a.sourceId
        WHERE a.read = 0 AND s.enabled = 1
        """
    )
    fun observeUnread(): Flow<Int>

    @Query("UPDATE articles SET read = :read WHERE url = :url")
    suspend fun setRead(url: String, read: Boolean)

    @Query("UPDATE articles SET favorite = :fav WHERE url = :url")
    suspend fun setFavorite(url: String, fav: Boolean)

    @Query("UPDATE articles SET read = 1 WHERE read = 0 AND (:sourceId = 0 OR sourceId = :sourceId)")
    suspend fun markAllRead(sourceId: Long)

    @Query("DELETE FROM articles WHERE sourceId = :sourceId")
    suspend fun deleteBySource(sourceId: Long)

    @Query("DELETE FROM articles WHERE publishedAt < :limit AND favorite = 0")
    suspend fun deleteOlderThan(limit: Long)
}

@Database(entities = [Source::class, Article::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun sources(): SourceDao
    abstract fun articles(): ArticleDao

    companion object {
        fun build(context: Context): AppDb =
            Room.databaseBuilder(context.applicationContext, AppDb::class.java, "news.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
