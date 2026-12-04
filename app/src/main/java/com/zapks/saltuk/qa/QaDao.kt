package com.zapks.saltuk.qa

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/** نص SQL للبحث، مشترك بين Room والاختبار على JVM. */
object QaSql {
    const val SEARCH_ROWS =
        "SELECT * FROM qa_questions WHERE rowId IN (SELECT rowid FROM qa_questions_fts WHERE qa_questions_fts MATCH ?) LIMIT ?"

    /** كل كلمة كبادئة مع AND ضمنيّ، بصيغة FTS3/4: "كلمة*" */
    fun matchExpr(query: String): String =
        ArabicNormalizer.tokens(query).joinToString(" ") { "\"$it*\"" }
}

@Dao
interface QaDao {
    @Query("SELECT * FROM qa_categories ORDER BY sortOrder, id")
    fun categories(): Flow<List<CategoryEntity>>

    @Query("SELECT categoryPath FROM qa_questions")
    fun allPaths(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM qa_questions WHERE placeholder = 1")
    fun placeholderCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM qa_questions")
    fun questionCount(): Flow<Int>

    @Query("SELECT * FROM qa_questions WHERE rowId IN (SELECT rowid FROM qa_questions_fts WHERE qa_questions_fts MATCH :match) LIMIT :limit")
    suspend fun searchRows(match: String, limit: Int): List<QuestionEntity>

    @Query("SELECT * FROM qa_questions WHERE categoryPath LIKE '%>' || :categoryId || '>%' ORDER BY id")
    fun inCategory(categoryId: String): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM qa_questions WHERE id = :id")
    fun question(id: String): Flow<QuestionEntity?>

    @Query("SELECT * FROM qa_questions WHERE id IN (:ids)")
    fun byIds(ids: List<String>): Flow<List<QuestionEntity>>

    @Query("SELECT q.*, b.savedAt AS savedAt FROM qa_questions q INNER JOIN qa_bookmarks b ON b.questionId = q.id ORDER BY b.savedAt DESC")
    fun saved(): Flow<List<SavedRow>>

    @Query("SELECT EXISTS(SELECT 1 FROM qa_bookmarks WHERE questionId = :id)")
    fun isBookmarked(id: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun addBookmark(b: BookmarkEntity)
    @Query("DELETE FROM qa_bookmarks WHERE questionId = :id") suspend fun removeBookmark(id: String)

    @Query("DELETE FROM qa_questions") suspend fun clearQuestions()
    @Query("DELETE FROM qa_categories") suspend fun clearCategories()
    @Insert suspend fun insertQuestions(list: List<QuestionEntity>)
    @Insert suspend fun insertCategories(list: List<CategoryEntity>)

    /** استبدال كامل لبيانات الأسئلة والتصنيفات (المفضلة تبقى). */
    @Transaction
    suspend fun replaceAll(cats: List<CategoryEntity>, qs: List<QuestionEntity>) {
        clearQuestions(); clearCategories()
        insertCategories(cats); insertQuestions(qs)
    }
}

@Database(
    entities = [QuestionEntity::class, QuestionFts::class, CategoryEntity::class, BookmarkEntity::class],
    version = 2, exportSchema = false
)
abstract class QaDatabase : RoomDatabase() { abstract fun dao(): QaDao }
