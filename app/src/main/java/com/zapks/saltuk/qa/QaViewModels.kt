package com.zapks.saltuk.qa

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/** الشاشة الرئيسية: شجرة التصنيفات والإحصاءات. */
data class QaHomeState(val tree: List<CategoryNode> = emptyList(), val total: Int = 0, val sample: Boolean = false, val loading: Boolean = true)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class QaHomeViewModel @Inject constructor(private val repo: QaRepository) : ViewModel() {
    private val ready = flow { repo.ready(); emit(Unit) }
    val state: StateFlow<QaHomeState> = ready.flatMapLatest {
        combine(repo.tree, repo.totalQuestions, repo.hasPlaceholder) { t, n, s -> QaHomeState(t, n, s, false) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QaHomeState())
}

data class QaSearchState(val query: String = "", val madhab: String? = null, val results: List<QuestionEntity> = emptyList(),
                         val sample: Boolean = false, val titles: Map<String, CategoryEntity> = emptyMap(), val searched: Boolean = false,
                         val tree: List<CategoryNode> = emptyList())

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class QaSearchViewModel @Inject constructor(private val repo: QaRepository) : ViewModel() {
    private val query = MutableStateFlow("")
    private val madhab = MutableStateFlow<String?>(null)
    fun setQuery(q: String) { query.value = q }
    fun setMadhab(m: String?) { madhab.value = m }

    val state: StateFlow<QaSearchState> = combine(query, madhab) { q, m -> q to m }
        .debounce(120)
        .mapLatest { (q, m) -> repo.ready(); Triple(q, m, repo.search(q, m)) }
        .combine(repo.hasPlaceholder) { t, s -> t to s }
        .combine(repo.categoriesById) { (t, s), c -> QaSearchState(t.first, t.second, t.third, s, c, t.first.isNotBlank()) }
        .combine(repo.tree) { st, tr -> st.copy(tree = tr) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QaSearchState())
    val queryText: StateFlow<String> = query
}

data class QaCategoryState(val category: CategoryEntity? = null, val children: List<CategoryNode> = emptyList(),
                           val questions: List<QuestionEntity> = emptyList(), val saved: Set<String> = emptySet(),
                           val titles: Map<String, CategoryEntity> = emptyMap(), val sample: Boolean = false)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class QaCategoryViewModel @Inject constructor(private val repo: QaRepository, handle: SavedStateHandle) : ViewModel() {
    private val categoryId: String = handle["id"] ?: ""
    private val chosen = MutableStateFlow<String?>(null) // تصنيف فرعي مختار
    fun choose(id: String?) { chosen.value = id }
    val selected: StateFlow<String?> = chosen

    val state: StateFlow<QaCategoryState> = flow { repo.ready(); emit(Unit) }.flatMapLatest {
        chosen.flatMapLatest { sub ->
            combine(repo.tree, repo.inCategory(sub ?: categoryId), repo.saved(), repo.categoriesById, repo.hasPlaceholder) { tree, qs, saved, titles, sample ->
                fun find(nodes: List<CategoryNode>): CategoryNode? =
                    nodes.firstNotNullOfOrNull { if (it.cat.id == categoryId) it else find(it.children) }
                val node = find(tree)
                QaCategoryState(node?.cat ?: titles[categoryId], node?.children ?: emptyList(), qs, saved.map { it.q.id }.toSet(), titles, sample)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QaCategoryState())

    fun toggle(id: String, on: Boolean) { viewModelScope.launch { repo.setBookmark(id, on) } }
}

data class QaQuestionState(val q: QuestionEntity? = null, val bookmarked: Boolean = false, val related: List<QuestionEntity> = emptyList(),
                           val titles: Map<String, CategoryEntity> = emptyMap(), val sample: Boolean = false, val loaded: Boolean = false)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class QaQuestionViewModel @Inject constructor(private val repo: QaRepository, handle: SavedStateHandle) : ViewModel() {
    private val id: String = handle["id"] ?: ""
    val state: StateFlow<QaQuestionState> = flow { repo.ready(); emit(Unit) }.flatMapLatest {
        repo.question(id).flatMapLatest { q ->
            val rel = q?.relatedList().orEmpty()
            combine(repo.isBookmarked(id), if (rel.isEmpty()) flowOf(emptyList()) else repo.byIds(rel), repo.categoriesById, repo.hasPlaceholder) { b, r, t, s ->
                QaQuestionState(q, b, rel.mapNotNull { rid -> r.firstOrNull { it.id == rid } }, t, s, true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QaQuestionState())

    fun toggle(on: Boolean) { viewModelScope.launch { repo.setBookmark(id, on) } }
}

data class QaBookmarksState(val rows: List<SavedRow> = emptyList(), val madhab: String? = null,
                            val titles: Map<String, CategoryEntity> = emptyMap(), val sample: Boolean = false)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class QaBookmarksViewModel @Inject constructor(private val repo: QaRepository) : ViewModel() {
    private val madhab = MutableStateFlow<String?>(null)
    fun setMadhab(m: String?) { madhab.value = m }
    val state: StateFlow<QaBookmarksState> = flow { repo.ready(); emit(Unit) }.flatMapLatest {
        combine(repo.saved(), madhab, repo.categoriesById, repo.hasPlaceholder) { rows, m, t, s ->
            QaBookmarksState(rows, m, t, s)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QaBookmarksState())

    fun remove(id: String) { viewModelScope.launch { repo.setBookmark(id, false) } }
}
