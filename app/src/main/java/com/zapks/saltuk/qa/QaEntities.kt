package com.zapks.saltuk.qa

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * سؤال واحد. الحقول الأصلية تُعرض في الواجهة، وحقول *Norm هي النص المُطبَّع للبحث فقط.
 * categoryPath مخزّن بالشكل ">a>b>c>" ليُطابَق بـ LIKE على معرّف كامل.
 */
@Entity(tableName = "qa_questions", indices = [Index(value = ["id"], unique = true)])
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Int = 0,
    val id: String,
    val categoryPath: String,
    val questionAr: String, val questionEn: String,
    val answerShortAr: String, val answerShortEn: String,
    val answerDetailAr: String, val answerDetailEn: String,
    val madhab: String,              // قائمة مفصولة بفواصل
    val madhabAnswersJson: String,   // مقارنة المذاهب (اختياري)
    val sourceTitle: String, val sourceReference: String,
    val reviewer: String, val reviewedDate: String,
    val keywordsAr: String,          // مفصولة بسطر جديد
    val relatedIds: String,          // مفصولة بفواصل
    val version: Int, val placeholder: Boolean, val reviewStatus: String,
    val qNorm: String, val shortNorm: String, val detailNorm: String, val kwNorm: String
)

/** جدول FTS4 خارجي المحتوى فوق الأعمدة المُطبَّعة. */
@Fts4(contentEntity = QuestionEntity::class)
@Entity(tableName = "qa_questions_fts")
data class QuestionFts(
    val qNorm: String, val shortNorm: String, val detailNorm: String, val kwNorm: String
)

@Entity(tableName = "qa_categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val titleAr: String, val titleEn: String,
    val parentId: String?, val sortOrder: Int
)

@Entity(tableName = "qa_bookmarks")
data class BookmarkEntity(@PrimaryKey val questionId: String, val savedAt: Long)

data class SavedRow(@Embedded val q: QuestionEntity, @ColumnInfo(name = "savedAt") val savedAt: Long)

fun ParsedQuestion.toEntity(): QuestionEntity {
    val kw = keywordsAr.joinToString("\n")
    return QuestionEntity(
        id = id, categoryPath = categoryPath.joinToString(">", prefix = ">", postfix = ">"),
        questionAr = questionAr, questionEn = questionEn,
        answerShortAr = answerShortAr, answerShortEn = answerShortEn,
        answerDetailAr = answerDetailAr, answerDetailEn = answerDetailEn,
        madhab = madhab.joinToString(","), madhabAnswersJson = QaJson.answersToJson(madhabAnswers),
        sourceTitle = sourceTitle, sourceReference = sourceReference,
        reviewer = reviewer, reviewedDate = reviewedDate,
        keywordsAr = kw, relatedIds = relatedIds.joinToString(","),
        version = version, placeholder = placeholder, reviewStatus = reviewStatus,
        qNorm = ArabicNormalizer.normalize(questionAr + " " + questionEn),
        shortNorm = ArabicNormalizer.normalize(answerShortAr + " " + answerShortEn),
        detailNorm = ArabicNormalizer.normalize(answerDetailAr + " " + answerDetailEn),
        kwNorm = ArabicNormalizer.normalize(kw)
    )
}

/** معرّفات التصنيف من الجذر إلى الورقة. */
fun QuestionEntity.pathIds(): List<String> = categoryPath.split('>').filter { it.isNotEmpty() }
fun QuestionEntity.madhabList(): List<String> = madhab.split(',').map { it.trim() }.filter { it.isNotEmpty() }
fun QuestionEntity.relatedList(): List<String> = relatedIds.split(',').map { it.trim() }.filter { it.isNotEmpty() }
