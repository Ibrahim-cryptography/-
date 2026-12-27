package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BulkChildDraft
import com.example.data.ChangeLogType
import com.example.data.FamilyMember
import com.example.data.FamilyNews
import com.example.data.FamilyTree
import com.example.data.Gender
import com.example.data.NewsCategory
import com.example.data.RelationType
import com.example.data.ShajaraRepository
import com.example.data.TreeChangeLog
import com.example.data.TreeCollaborator
import com.example.data.TreeInvite
import com.example.data.TreeRole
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

    val currentRole: StateFlow<TreeRole> = activeTree
        .map { tree -> tree?.roleOf(currentUserId) ?: TreeRole.OWNER }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), TreeRole.OWNER)

    val collaboratorsState: StateFlow<List<TreeCollaborator>> = activeTree
        .flatMapLatest { tree ->
            if (tree == null) flowOf(emptyList())
            else repository.observeCollaborators(tree.id)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val changesState: StateFlow<List<TreeChangeLog>> = activeTree
        .flatMapLatest { tree ->
            if (tree == null) flowOf(emptyList())
            else repository.observeChanges(tree.id)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val mySelfMemberId: StateFlow<String?> = combine(
        collaboratorsState,
        userProfile,
        membersState,
    ) { collabs, profile, state ->
        val members = (state as? UiState.Success)?.data.orEmpty()
        val byId = members.associateBy { it.id }
        val fromCollab = collabs.firstOrNull { it.userId == currentUserId }?.linkedMemberId
            ?.takeIf { it.isNotBlank() && it in byId }
        val fromProfile = profile?.selfMemberId?.takeIf { it.isNotBlank() && it in byId }
        val fromNode = members.firstOrNull { it.linkedUserId == currentUserId }?.id
        fromCollab ?: fromProfile ?: fromNode
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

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
        mySelfMemberId,
    ) { state, resolvedSelfId ->
        val members = (state as? UiState.Success)?.data.orEmpty()
        TreeLayoutEngine.findImmediateFamily(members, resolvedSelfId, currentUserId)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        ImmediateFamily(null, null, null, emptyList(), emptyList(), emptyList()),
    )

    private fun actorName(): String =
        userProfile.value?.displayName?.ifBlank { initialDisplayName } ?: initialDisplayName.ifBlank { "عضو العائلة" }

    fun ensureCurrentCollaboratorSynced() {
        val tree = activeTree.value ?: return
        val members = (membersState.value as? UiState.Success)?.data.orEmpty()
        val selfId = mySelfMemberId.value.orEmpty()
        val selfName = members.firstOrNull { it.id == selfId }?.name.orEmpty()
        viewModelScope.launch {
            repository.ensureMyCollaboratorEntry(
                tree = tree,
                displayName = actorName(),
                email = userProfile.value?.email?.ifBlank { initialEmail } ?: initialEmail,
                linkedMemberId = selfId,
                linkedMemberName = selfName,
            )
        }
    }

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

    fun setLayoutMode(mode: TreeLayoutMode) {
        _layoutMode.value = mode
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
        if (tree.ownerId != currentUserId) {
            _messages.tryEmit("حذف الشجرة متاح لمالك الشجرة فقط")
            return
        }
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
        selectedMotherId: String? = null,
        onDone: (newMemberId: String) -> Unit = {},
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
                selectedMotherId = selectedMotherId,
            )
            _isBusy.value = false
            result.onSuccess { newId ->
                _messages.tryEmit("تمت إضافة «$name» إلى شجرة العائلة")
                repository.logChange(
                    treeId = tree.id,
                    actorName = actorName(),
                    changeType = ChangeLogType.ADD,
                    summary = "أضاف «$name» (${relation.arabicLabel})" + (anchorMember?.let { " لـ «${it.name}»" } ?: ""),
                    targetMemberId = newId,
                    targetMemberName = name,
                )
                onDone(newId)
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun addBulkChildren(
        anchorMember: FamilyMember,
        motherId: String?,
        children: List<BulkChildDraft>,
        onDone: () -> Unit = {},
    ) {
        val tree = activeTree.value ?: return
        if (!tree.roleOf(currentUserId).canEdit) {
            _messages.tryEmit("صلاحيتك مشاهد فقط — لا يمكنك الإضافة")
            return
        }
        val currentMembers = (membersState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addBulkChildren(
                treeId = tree.id,
                anchorMember = anchorMember,
                motherId = motherId,
                children = children,
                allMembers = currentMembers,
            )
            _isBusy.value = false
            result.onSuccess { count ->
                _messages.tryEmit("تمت إضافة $count أفراد إلى أبناء «${anchorMember.name}»")
                repository.logChange(
                    treeId = tree.id,
                    actorName = actorName(),
                    changeType = ChangeLogType.ADD,
                    summary = "أضاف $count من الأبناء لـ «${anchorMember.name}»",
                    targetMemberId = anchorMember.id,
                    targetMemberName = anchorMember.name,
                )
                onDone()
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun reorderMembers(orderedMemberIds: List<String>, onDone: () -> Unit = {}) {
        val tree = activeTree.value ?: return
        if (!tree.roleOf(currentUserId).canEdit || orderedMemberIds.isEmpty()) return
        viewModelScope.launch {
            val result = repository.saveMembersSortOrders(tree.id, orderedMemberIds)
            result.onSuccess {
                _messages.tryEmit("تم حفظ الترتيب الجديد بنجاح")
                onDone()
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun undoChange(change: TreeChangeLog) {
        val tree = activeTree.value ?: return
        if (!tree.roleOf(currentUserId).canEdit) {
            _messages.tryEmit("التراجع متاح للمالك والمشرفين فقط")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.undoChange(tree.id, change)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("تم التراجع عن التغيير")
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
        updatedMotherId: String? = null,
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
            if (result.isSuccess && updatedMotherId != null) {
                repository.updateMemberMother(tree.id, memberId, updatedMotherId)
            }
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("تم تحديث بيانات «$name»")
                repository.logChange(
                    treeId = tree.id,
                    actorName = actorName(),
                    changeType = ChangeLogType.EDIT,
                    summary = "عدّل بيانات «$name»",
                    targetMemberId = memberId,
                    targetMemberName = name,
                )
                onDone()
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun updateMemberMother(
        memberId: String,
        motherId: String?,
        onDone: () -> Unit = {},
    ) {
        val tree = activeTree.value ?: return
        val currentMembers = (membersState.value as? UiState.Success)?.data.orEmpty()
        val member = currentMembers.firstOrNull { it.id == memberId }
        val oldMotherId = member?.motherId.orEmpty()
        val oldMotherName = currentMembers.firstOrNull { it.id == oldMotherId }?.name ?: "غير محددة"
        val newMotherName = motherId?.let { mid -> currentMembers.firstOrNull { it.id == mid }?.name } ?: "غير محددة"
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateMemberMother(tree.id, memberId, motherId)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("تم تحديث الأمّ وترتيب الشجرة بنجاح")
                repository.logChange(
                    treeId = tree.id,
                    actorName = actorName(),
                    changeType = ChangeLogType.EDIT,
                    summary = "حدّث أمّ «${member?.name ?: "الفرد"}»",
                    targetMemberId = memberId,
                    targetMemberName = member?.name.orEmpty(),
                    diffLabel = "$oldMotherName ← $newMotherName",
                    undoField = "motherId",
                    undoValue = oldMotherId,
                )
                onDone()
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun assignChildrenToMother(
        motherId: String,
        wifeName: String,
        assignedChildIds: List<String>,
        removedChildIds: List<String> = emptyList(),
        onDone: () -> Unit = {},
    ) {
        val tree = activeTree.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.assignChildrenToMother(tree.id, motherId, assignedChildIds, removedChildIds)
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("تم حفظ أبناء «$wifeName» وترتيب الشجرة بنجاح")
                repository.logChange(
                    treeId = tree.id,
                    actorName = actorName(),
                    changeType = ChangeLogType.EDIT,
                    summary = "ربط ${assignedChildIds.size} من الأبناء بالأمّ «$wifeName»",
                    targetMemberId = motherId,
                    targetMemberName = wifeName,
                )
                onDone()
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun linkSelfMember(memberId: String) {
        val tree = activeTree.value
        val members = (membersState.value as? UiState.Success)?.data.orEmpty()
        val memberName = members.firstOrNull { it.id == memberId }?.name.orEmpty()
        viewModelScope.launch {
            val prefRes = repository.updateUserPreferences(selfMemberId = memberId)
            if (tree != null) {
                repository.ensureMyCollaboratorEntry(
                    tree = tree,
                    displayName = actorName(),
                    email = userProfile.value?.email?.ifBlank { initialEmail } ?: initialEmail,
                    linkedMemberId = memberId,
                    linkedMemberName = memberName,
                )
                repository.linkCollaboratorToMember(
                    treeId = tree.id,
                    targetUserId = currentUserId,
                    memberId = memberId,
                    memberName = memberName,
                    alsoUpdateMemberNode = tree.roleOf(currentUserId).canEdit,
                )
            }
            prefRes.onSuccess {
                _messages.tryEmit("تم تحديد موقعك في الشجرة: «$memberName»")
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun updateCollaboratorRole(targetUserId: String, targetName: String, newRole: TreeRole) {
        val tree = activeTree.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateCollaboratorRole(tree, targetUserId, newRole)
            _isBusy.value = false
            res.onSuccess {
                _messages.tryEmit("تم تغيير صلاحية «$targetName» إلى ${newRole.arabicLabel}")
                repository.logChange(
                    treeId = tree.id,
                    actorName = actorName(),
                    changeType = ChangeLogType.ROLE,
                    summary = "غيّر صلاحية «$targetName» إلى ${newRole.arabicLabel}",
                )
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun linkCollaboratorToMember(targetUserId: String, targetName: String, member: FamilyMember) {
        val tree = activeTree.value ?: return
        val canEditMembers = tree.roleOf(currentUserId).canEdit
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.linkCollaboratorToMember(
                treeId = tree.id,
                targetUserId = targetUserId,
                memberId = member.id,
                memberName = member.name,
                alsoUpdateMemberNode = canEditMembers,
            )
            if (targetUserId == currentUserId) {
                repository.updateUserPreferences(selfMemberId = member.id)
            }
            _isBusy.value = false
            res.onSuccess {
                _messages.tryEmit("تم ربط «$targetName» بموقعه في الشجرة: «${member.name}»")
                if (canEditMembers) {
                    repository.logChange(
                        treeId = tree.id,
                        actorName = actorName(),
                        changeType = ChangeLogType.ROLE,
                        summary = "ربط حساب «$targetName» بالفرد «${member.name}»",
                        targetMemberId = member.id,
                        targetMemberName = member.name,
                    )
                }
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun removeCollaborator(targetUserId: String, targetName: String) {
        val tree = activeTree.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.removeCollaborator(tree, targetUserId)
            _isBusy.value = false
            res.onSuccess {
                _messages.tryEmit("تمت إزالة «$targetName» من الشجرة")
                repository.logChange(
                    treeId = tree.id,
                    actorName = actorName(),
                    changeType = ChangeLogType.ROLE,
                    summary = "أزال العضو «$targetName» من الشجرة",
                )
            }.onFailure { e ->
                _messages.tryEmit(e.toArabicFriendlyError())
            }
        }
    }

    fun deleteMember(memberId: String, onDone: () -> Unit = {}) {
        val tree = activeTree.value ?: return
        val currentMembers = (membersState.value as? UiState.Success)?.data.orEmpty()
        val deletedName = currentMembers.firstOrNull { it.id == memberId }?.name.orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteMember(tree.id, memberId, (currentMembers.size - 1).coerceAtLeast(0))
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("تم حذف الفرد من الشجرة")
                repository.logChange(
                    treeId = tree.id,
                    actorName = actorName(),
                    changeType = ChangeLogType.DELETE,
                    summary = "حذف «$deletedName» من الشجرة",
                    targetMemberName = deletedName,
                )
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
        audience: String = "all",
        locationUrl: String = "",
        photoBase64: String = "",
        onDone: () -> Unit = {},
    ) {
        val tree = activeTree.value ?: return
        val authorName = actorName()
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.postNews(
                treeId = tree.id,
                authorName = authorName,
                category = category,
                title = title,
                body = body,
                memberName = memberName,
                eventDate = eventDate,
                audience = audience,
                locationUrl = locationUrl,
                photoBase64 = photoBase64,
            )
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

    fun createInvite(
        role: String,
        maxUses: Long,
        targetMemberId: String = "",
        targetMemberName: String = "",
        onCreated: (String) -> Unit,
    ) {
        val tree = activeTree.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createInvite(tree, role, maxUses, targetMemberId, targetMemberName)
            _isBusy.value = false
            result.onSuccess { code ->
                _messages.tryEmit("تم إنشاء رمز الدعوة: $code")
                repository.logChange(
                    treeId = tree.id,
                    actorName = actorName(),
                    changeType = ChangeLogType.ROLE,
                    summary = "أنشأ دعوة (${if (role == "editor") "مشرف" else "مشاهد"})" +
                        if (targetMemberName.isNotBlank()) " لـ «$targetMemberName»" else "",
                )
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
