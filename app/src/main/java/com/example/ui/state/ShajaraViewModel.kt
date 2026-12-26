package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FamilyMember
import com.example.data.FamilyNews
import com.example.data.FamilyTree
import com.example.data.Gender
import com.example.data.NewsCategory
import com.example.data.RelationType
import com.example.data.ShajaraRepository
import com.example.data.TreeInvite
import com.example.data.UserProfile
import com.example.data.toArabicFriendlyError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class ShajaraViewModel(
    private val repository: ShajaraRepository,
    val currentUserId: String,
    private val initialDisplayName: String,
    private val initialEmail: String,
) : ViewModel() {

    private val _selectedTreeId = MutableStateFlow<String?>(null)
    val selectedTreeId: StateFlow<String?> = _selectedTreeId.asStateFlow()

    private val _collapsedNodeIds = MutableStateFlow<Set<String>>(emptySet())
    val collapsedNodeIds: StateFlow<Set<String>> = _collapsedNodeIds.asStateFlow()

    private val _layoutMode = MutableStateFlow(TreeLayoutMode.HIERARCHICAL)
    val layoutMode: StateFlow<TreeLayoutMode> = _layoutMode.asStateFlow()

    private val _themeMode = MutableStateFlow("light")
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _focusMemberId = MutableStateFlow<String?>(null)
    val focusMemberId: StateFlow<String?> = _focusMemberId.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(initialDisplayName, initialEmail)
        }
    }

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing profile", fsError ?: error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val treesState: StateFlow<UiState<List<FamilyTree>>> = repository.observeTrees(currentUserId)
        .map<List<FamilyTree>, UiState<List<FamilyTree>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Error observing trees", root)
            emit(UiState.Error(root.toArabicFriendlyError()))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeTree: StateFlow<FamilyTree?> = combine(
        treesState,
        _selectedTreeId,
        userProfile,
    ) { state, explicitId, profile ->
        val trees = (state as? UiState.Success)?.data.orEmpty()
        if (trees.isEmpty()) return@combine null
        explicitId?.let { id -> trees.firstOrNull { it.id == id } }
            ?: profile?.defaultTreeId?.let { id -> trees.firstOrNull { it.id == id } }
            ?: trees.first()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val membersState: StateFlow<UiState<List<FamilyMember>>> = activeTree
        .flatMapLatest { tree ->
            if (tree == null) flowOf(UiState.Success(emptyList()))
            else repository.observeMembers(tree.id)
                .map<List<FamilyMember>, UiState<List<FamilyMember>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).toArabicFriendlyError()))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val newsState: StateFlow<UiState<List<FamilyNews>>> = activeTree
        .flatMapLatest { tree ->
            if (tree == null) flowOf(UiState.Success(emptyList()))
            else repository.observeNews(tree.id)
                .map<List<FamilyNews>, UiState<List<FamilyNews>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(UiState.Error((fsError ?: error).toArabicFriendlyError()))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myInvites: StateFlow<List<TreeInvite>> = repository.observeMyInvites(currentUserId)
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val treeLayout: StateFlow<ComputedTreeLayout> = combine(
        membersState,
        _layoutMode,
        _collapsedNodeIds,
    ) { state, mode, collapsed ->
        val members = (state as? UiState.Success)?.data.orEmpty()
        TreeLayoutEngine.computeLayout(members, mode, collapsed)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        ComputedTreeLayout(emptyList(), emptyList(), emptyList(), 600f, 400f, 0),
    )

    val treeStats: StateFlow<TreeStats> = membersState
        .map { state ->
            TreeLayoutEngine.computeStats((state as? UiState.Success)?.data.orEmpty())
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            TreeStats(0, 0, 0, 0, 0, 0, emptyList(), emptyList()),
        )

    val immediateFamily: StateFlow<ImmediateFamily> = combine(
        membersState,
        userProfile,
    ) { state, profile ->
        val members = (state as? UiState.Success)?.data.orEmpty()
        TreeLayoutEngine.findImmediateFamily(members, profile?.selfMemberId, currentUserId)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        ImmediateFamily(null, null, null, emptyList(), emptyList(), emptyList()),
    )

    fun selectTree(treeId: String) {
        _selectedTreeId.value = treeId
        _collapsedNodeIds.value = emptySet()
        _focusMemberId.value = null
        viewModelScope.launch {
            repository.updateUserPreferences(defaultTreeId = treeId)
        }
    }

    fun toggleCollapse(memberId: String) {
        val current = _collapsedNodeIds.value
        _collapsedNodeIds.value = if (memberId in current) current - memberId else current + memberId
    }

    fun expandAllBranches() {
        _collapsedNodeIds.value = emptySet()
    }

    fun toggleLayoutMode() {
        _layoutMode.value = if (_layoutMode.value == TreeLayoutMode.HIERARCHICAL) {
            TreeLayoutMode.COMPACT
        } else {
            TreeLayoutMode.HIERARCHICAL
        }
    }

    fun requestFocusMember(memberId: String?) {
        _focusMemberId.value = memberId
    }

    fun cycleThemeMode() {
        _themeMode.value = when (_themeMode.value) {
            "light" -> "dark"
            "dark" -> "system"
            else -> "light"
        }
    }

    fun createTree(name: String, description: String, rootName: String, rootGender: Gender, onCreated: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createTree(name, description, rootName, rootGender)
            _isBusy.value = false
            result.onSuccess { id ->
                _selectedTreeId.value = id
                _messages.tryEmit("تم إنشاء شجرة «$name» وحفظها سحابياً")
                onCreated()
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun deleteActiveTree(onDeleted: () -> Unit = {}) {
        val tree = activeTree.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteTree(tree.id)
            _isBusy.value = false
            result.onSuccess {
                _selectedTreeId.value = null
                _messages.tryEmit("تم حذف الشجرة")
                onDeleted()
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun updateTreeDetails(name: String, description: String, onDone: () -> Unit = {}) {
        val tree = activeTree.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateTreeDetails(tree.id, name, description)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("تم تحديث بيانات الشجرة بنجاح")
                onDone()
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun addMember(
        name: String,
        fullName: String,
        gender: Gender,
        alive: Boolean,
        birthDate: String,
        deathDate: String,
        birthCity: String,
        branchName: String,
        phone: String,
        notes: String,
        anchorMember: FamilyMember?,
        relation: RelationType,
        onDone: () -> Unit = {},
    ) {
        val tree = activeTree.value ?: return
        val currentMembers = (membersState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addMemberWithRelation(
                treeId = tree.id,
                name = name,
                fullName = fullName,
                gender = gender,
                alive = alive,
                birthDate = birthDate,
                deathDate = deathDate,
                birthCity = birthCity,
                branchName = branchName,
                phone = phone,
                notes = notes,
                anchorMember = anchorMember,
                relation = relation,
                allMembers = currentMembers,
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("تمت إضافة «$name» إلى شجرة العائلة")
                onDone()
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun updateMember(
        memberId: String,
        name: String,
        fullName: String,
        gender: Gender,
        alive: Boolean,
        birthDate: String,
        deathDate: String,
        birthCity: String,
        branchName: String,
        phone: String,
        notes: String,
        onDone: () -> Unit = {},
    ) {
        val tree = activeTree.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateMember(
                treeId = tree.id,
                memberId = memberId,
                name = name,
                fullName = fullName,
                gender = gender,
                alive = alive,
                birthDate = birthDate,
                deathDate = deathDate,
                birthCity = birthCity,
                branchName = branchName,
                phone = phone,
                notes = notes,
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("تم تحديث بيانات «$name»")
                onDone()
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun linkSelfMember(memberId: String) {
        viewModelScope.launch {
            val result = repository.updateUserPreferences(selfMemberId = memberId)
            result.onSuccess {
                _messages.tryEmit("تم ربط هذا الفرد بحسابك الشخصي")
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun deleteMember(memberId: String, onDone: () -> Unit = {}) {
        val tree = activeTree.value ?: return
        val currentMembers = (membersState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteMember(tree.id, memberId, (currentMembers.size - 1).coerceAtLeast(0))
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("تم حذف الفرد من الشجرة")
                onDone()
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun postNews(
        category: NewsCategory,
        title: String,
        body: String,
        memberName: String,
        eventDate: String,
        onDone: () -> Unit = {},
    ) {
        val tree = activeTree.value ?: return
        val authorName = userProfile.value?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.postNews(tree.id, authorName, category, title, body, memberName, eventDate)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("تم نشر الخبر لجميع أفراد العائلة")
                onDone()
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun deleteNews(newsId: String) {
        val tree = activeTree.value ?: return
        viewModelScope.launch {
            val result = repository.deleteNews(tree.id, newsId)
            result.onSuccess {
                _messages.tryEmit("تم حذف الخبر")
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun createInvite(role: String, maxUses: Long, onCreated: (String) -> Unit) {
        val tree = activeTree.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createInvite(tree, role, maxUses)
            _isBusy.value = false
            result.onSuccess { code ->
                _messages.tryEmit("تم إنشاء رمز الدعوة: $code")
                onCreated(code)
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun toggleInvite(code: String, active: Boolean) {
        viewModelScope.launch {
            repository.toggleInviteActive(code, active)
                .onSuccess {
                    _messages.tryEmit(if (active) "تم تفعيل الدعوة" else "تم إيقاف الدعوة")
                }
                .onFailure { e ->
                    _messages.tryEmit(e.toArabicFriendlyError())
                }
        }
    }

    fun joinByCode(code: String, onJoined: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.joinTreeByInviteCode(code)
            _isBusy.value = false
            result.onSuccess { treeId ->
                _selectedTreeId.value = treeId
                _messages.tryEmit("تم الانضمام إلى شجرة العائلة بنجاح!")
                onJoined()
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun updateProfile(
        displayName: String,
        englishName: String,
        phone: String,
        birthDate: String,
        birthCity: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateUserProfile(
                displayName = displayName,
                englishName = englishName,
                phone = phone,
                birthDate = birthDate,
                birthCity = birthCity,
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("تم حفظ بياناتك الشخصية")
                onDone()
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun toggleNotifications(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateUserPreferences(notificationsEnabled = enabled)
        }
    }

    fun toggleCalendarType() {
        val next = if (userProfile.value?.calendarType == "hijri") "gregorian" else "hijri"
        viewModelScope.launch {
            repository.updateUserPreferences(calendarType = next)
                .onSuccess {
                    _messages.tryEmit(if (next == "hijri") "تم التبديل إلى التقويم الهجري" else "تم التبديل إلى التقويم الميلادي")
                }
        }
    }

    fun markCloudBackupSynced() {
        val tree = activeTree.value ?: return
        val stats = treeStats.value
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.syncTreeStats(
                treeId = tree.id,
                memberCount = stats.totalMembers,
                generationCount = stats.generationCount,
                markBackup = true,
            )
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("تم تحديث النسخة الاحتياطية السحابية بنجاح")
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun buildBackupJson(): String? {
        val tree = activeTree.value ?: return null
        val members = (membersState.value as? UiState.Success)?.data.orEmpty()
        val news = (newsState.value as? UiState.Success)?.data.orEmpty()
        return repository.exportTreeToJson(tree, members, news)
    }

    fun restoreBackupJson(jsonText: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.importTreeFromJson(jsonText)
            _isBusy.value = false
            result.onSuccess { treeId ->
                _selectedTreeId.value = treeId
                _messages.tryEmit("تمت استعادة النسخة الاحتياطية وحفظها سحابياً")
                onDone()
            }.onFailure { e ->
                _messages.tryEmit("تعذر قراءة ملف النسخة الاحتياطية: ${e.localizedMessage ?: ""}")
            }
        }
    }

    private companion object {
        const val TAG = "ShajaraVM"
    }
}
