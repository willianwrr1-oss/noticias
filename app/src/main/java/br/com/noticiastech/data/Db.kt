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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "sources")
data class Source(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val siteUrl: String,
    val feedUrl: String? = null,
    val enabled: Boolean = true,
    val lastSync: Long = 0,
    val lastError: String? = null,
    val categoryId: Long? = null
)

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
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

    @Query("UPDATE sources SET categoryId = NULL WHERE categoryId = :categoryId")
    suspend fun clearCategory(categoryId: Long)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Category>>

    @Query("SELECT * FROM categories")
    suspend fun all(): List<Category>

    @Insert
    suspend fun insert(category: Category): Long

    @Query("UPDATE categories SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM categories WHERE id = :id")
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
          AND ((:categoryId = 0 AND NOT EXISTS (
                    SELECT 1 FROM categories c WHERE c.id = s.categoryId AND c.name = 'Futebol'))
               OR (:categoryId = -1 AND s.categoryId IS NULL)
               OR s.categoryId = :categoryId)
          AND (:onlyUnread = 0 OR a.read = 0)
          AND (:onlyFav = 0 OR a.favorite = 1)
          AND (:q = '' OR a.title LIKE '%' || :q || '%' OR a.summary LIKE '%' || :q || '%')
        ORDER BY a.publishedAt DESC
        LIMIT 600
        """
    )
    fun observe(
        sourceId: Long,
        categoryId: Long,
        onlyUnread: Boolean,
        onlyFav: Boolean,
        q: String
    ): Flow<List<ArticleWithSource>>

    @Query(
        """
        SELECT COUNT(*) FROM articles a
        INNER JOIN sources s ON s.id = a.sourceId
        WHERE a.read = 0 AND s.enabled = 1
          AND NOT EXISTS (
              SELECT 1 FROM categories c WHERE c.id = s.categoryId AND c.name = 'Futebol')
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

@Database(entities = [Source::class, Article::class, Category::class], version = 2, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun sources(): SourceDao
    abstract fun articles(): ArticleDao
    abstract fun categories(): CategoryDao

    companion object {
        /** Versão 2: categorias de fontes. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `categories` " +
                        "(`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)"
                )
                db.execSQL("ALTER TABLE `sources` ADD COLUMN `categoryId` INTEGER")
            }
        }

        fun build(context: Context): AppDb =
            Room.databaseBuilder(context.applicationContext, AppDb::class.java, "news.db")
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigration()
                .build()
    }
}
