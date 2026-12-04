package com.zapks.saltuk.qa

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import javax.inject.Singleton

/** عقدة في شجرة التصنيفات مع عدد الأسئلة تحتها (مباشرة وفي الفروع). */
data class CategoryNode(val cat: CategoryEntity, val count: Int, val children: List<CategoryNode>)

@Module
@InstallIn(SingletonComponent::class)
object QaModule {
    @Provides @Singleton
    fun qaDb(@ApplicationContext c: Context): QaDatabase = Room.databaseBuilder(c, QaDatabase::class.java, "qa.db").fallbackToDestructiveMigration().build()

    @Provides fun qaDao(db: QaDatabase): QaDao = db.dao()
}

@Singleton
class QaRepository @Inject constructor(@ApplicationContext private val ctx: Context, private val dao: QaDao) {
    private val loader = QaDataLoader(ctx, dao)
    private val loaded = kotlinx.coroutines.CompletableDeferred<Unit>()
    private var started = false

    /** يُستدعى من كل ViewModel قبل القراءة؛ التحميل يتم مرة واحدة. */
    suspend fun ready() {
        synchronized(this) { if (started) null else { started = true; true } }?.let {
            try { loader.ensureLoaded(); loaded.complete(Unit) } catch (e: Throwable) { loaded.completeExceptionally(e) }
        }
        loaded.await()
    }

    val hasPlaceholder: Flow<Boolean> get() = dao.placeholderCount().map { it > 0 }
    val totalQuestions: Flow<Int> get() = dao.questionCount()
    val categoriesById: Flow<Map<String, CategoryEntity>> get() = dao.categories().map { l -> l.associateBy { it.id } }

    val tree: Flow<List<CategoryNode>> get() = combine(dao.categories(), dao.allPaths()) { cats, paths ->
        val counts = HashMap<String, Int>()
        paths.forEach { p -> p.split('>').filter { it.isNotEmpty() }.toSet().forEach { counts[it] = (counts[it] ?: 0) + 1 } }
        val byParent = cats.groupBy { it.parentId }
        fun build(c: CategoryEntity): CategoryNode =
            CategoryNode(c, counts[c.id] ?: 0, (byParent[c.id] ?: emptyList()).map(::build))
        val ids = cats.map { it.id }.toSet()
        // الجذور: بلا أب، أو أبوها غير موجود في الملف
        cats.filter { it.parentId == null || it.parentId !in ids }.map(::build)
    }

    fun inCategory(id: String) = dao.inCategory(id)
    fun question(id: String) = dao.question(id)
    fun byIds(ids: List<String>) = dao.byIds(ids)
    fun saved() = dao.saved()
    fun isBookmarked(id: String) = dao.isBookmarked(id)
    suspend fun setBookmark(id: String, on: Boolean) =
        if (on) dao.addBookmark(BookmarkEntity(id, System.currentTimeMillis())) else dao.removeBookmark(id)

    /** بحث: مرشّحون عبر FTS4 ثم ترتيب (عنوان، كلمات مفتاحية، نص). */
    suspend fun search(query: String, madhab: String?): List<QuestionEntity> {
        val match = QaSql.matchExpr(query)
        if (match.isEmpty()) return emptyList()
        val rows = dao.searchRows(match, 2000)
        val ranked = SearchRanker.rank(query, rows) { it.toRankInput() }
        return if (madhab == null) ranked else ranked.filter { madhab in it.madhabList() }
    }
}
