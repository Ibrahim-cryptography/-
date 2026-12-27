package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom

enum class RelationType(val arabicLabel: String) {
    SON("ابن"),
    DAUGHTER("ابنة"),
    FATHER("أب"),
    MOTHER("أم"),
    SPOUSE("زوج / زوجة"),
    BROTHER("أخ"),
    SISTER("أخت"),
    STANDALONE("فرد جديد"),
}

class ShajaraRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        val suffix = (1..6).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
        return "SHJ-$suffix"
    }

    // --- USER PROFILE ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String,
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "عضو العائلة" }.take(80)
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    if (email.isNotBlank()) put("email", email.trim().take(120))
                    put("calendarType", "gregorian")
                    put("notificationsEnabled", true)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        englishName: String = "",
        phone: String = "",
        birthDate: String = "",
        birthCity: String = "",
        calendarType: String? = null,
        notificationsEnabled: Boolean? = null,
        defaultTreeId: String? = null,
        selfMemberId: String? = null,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().take(80)
            require(safeName.isNotEmpty()) { "يرجى إدخال الاسم" }
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val updates = buildMap<String, Any> {
                put("displayName", safeName)
                put("englishName", englishName.trim().take(80))
                put("phone", phone.trim().take(30))
                put("birthDate", birthDate.trim().take(30))
                put("birthCity", birthCity.trim().take(80))
                if (calendarType != null && calendarType in listOf("gregorian", "hijri")) {
                    put("calendarType", calendarType)
                }
                if (notificationsEnabled != null) {
                    put("notificationsEnabled", notificationsEnabled)
                }
                if (defaultTreeId != null && defaultTreeId.length <= 128) {
                    put("defaultTreeId", defaultTreeId)
                }
                if (selfMemberId != null && selfMemberId.length <= 128) {
                    put("selfMemberId", selfMemberId)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        calendarType: String? = null,
        notificationsEnabled: Boolean? = null,
        defaultTreeId: String? = null,
        selfMemberId: String? = null,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val updates = buildMap<String, Any> {
                if (calendarType != null && calendarType in listOf("gregorian", "hijri")) {
                    put("calendarType", calendarType)
                }
                if (notificationsEnabled != null) {
                    put("notificationsEnabled", notificationsEnabled)
                }
                if (defaultTreeId != null) {
                    put("defaultTreeId", defaultTreeId.take(128))
                }
                if (selfMemberId != null) {
                    put("selfMemberId", selfMemberId.take(128))
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- TREES ---

    fun observeTrees(userId: String): Flow<List<FamilyTree>> = flow {
        val path = "trees"
        emitAll(
            db.collection("trees")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FamilyTree::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createTree(
        name: String,
        description: String,
        rootPersonName: String,
        rootGender: Gender,
    ): Result<String> {
        var path = "trees"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            val cleanRoot = rootPersonName.trim().ifBlank { "أنت" }.take(80)
            require(cleanName.isNotEmpty()) { "يرجى إدخال اسم العائلة أو الشجرة" }

            val treeRef = db.collection("trees").document()
            val memberRef = treeRef.collection("members").document()
            path = treeRef.path

            val treePayload = buildMap<String, Any> {
                put("ownerId", uid)
                put("name", cleanName)
                if (description.isNotBlank()) put("description", description.trim().take(300))
                put("memberUids", listOf(uid))
                put("editorUids", listOf(uid))
                put("rootMemberId", memberRef.id)
                put("memberCount", 1L)
                put("generationCount", 1L)
                put("lastBackupAt", FieldValue.serverTimestamp())
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val rootMemberPayload = mapOf(
                "treeId" to treeRef.id,
                "createdBy" to uid,
                "name" to cleanRoot,
                "gender" to rootGender.name,
                "alive" to true,
                "generation" to 0L,
                "spouseIds" to emptyList<String>(),
                "linkedUserId" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            // Create tree first so Parent Gate exists() succeeds for subcollection member write
            treeRef.set(treePayload).await()
            memberRef.set(rootMemberPayload).await()

            // Register owner in collaborators subcollection with exact tree position
            val ownerName = auth.currentUser?.displayName?.trim()?.ifBlank { cleanRoot } ?: cleanRoot
            val ownerEmail = auth.currentUser?.email?.trim().orEmpty()
            val collabPayload = buildMap<String, Any> {
                put("treeId", treeRef.id)
                put("userId", uid)
                put("displayName", ownerName.take(80))
                if (ownerEmail.isNotBlank()) put("email", ownerEmail.take(120))
                put("role", TreeRole.OWNER.key)
                put("linkedMemberId", memberRef.id)
                put("linkedMemberName", cleanRoot)
                put("joinedAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            treeRef.collection("collaborators").document(uid).set(collabPayload).await()

            // Save as user's default tree and self member link
            db.collection("users").document(uid).update(
                mapOf(
                    "defaultTreeId" to treeRef.id,
                    "selfMemberId" to memberRef.id,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(treeRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTree(treeId: String): Result<Unit> {
        val path = "trees/$treeId"
        return try {
            requireUserId()
            db.collection("trees").document(treeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTreeDetails(
        treeId: String,
        name: String,
        description: String,
    ): Result<Unit> {
        val path = "trees/$treeId"
        return try {
            requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "يرجى إدخال اسم الشجرة" }
            val updates = mapOf(
                "name" to cleanName,
                "description" to description.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("trees").document(treeId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncTreeStats(
        treeId: String,
        memberCount: Int,
        generationCount: Int,
        rootMemberId: String? = null,
        markBackup: Boolean = false,
    ): Result<Unit> {
        val path = "trees/$treeId"
        return try {
            requireUserId()
            val updates = buildMap<String, Any> {
                put("memberCount", memberCount.coerceAtLeast(0).toLong())
                put("generationCount", generationCount.coerceAtLeast(0).toLong())
                if (!rootMemberId.isNullOrBlank()) put("rootMemberId", rootMemberId.take(128))
                if (markBackup) put("lastBackupAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("trees").document(treeId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- MEMBERS ---

    fun observeMembers(treeId: String): Flow<List<FamilyMember>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || treeId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "trees/$treeId/members"
        emitAll(
            db.collection("trees").document(treeId).collection("members")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FamilyMember::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addMemberWithRelation(
        treeId: String,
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
        allMembers: List<FamilyMember>,
        selectedMotherId: String? = null,
        selectedFatherId: String? = null,
    ): Result<String> {
        var path = "trees/$treeId/members"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "يرجى إدخال اسم الفرد" }

            val treeRef = db.collection("trees").document(treeId)
            val newMemberRef = treeRef.collection("members").document()
            path = newMemberRef.path

            var fatherId: String? = null
            var motherId: String? = null
            var spouseIds: List<String> = emptyList()
            var generation = 0L

            val batch = db.batch()
            val memberById = allMembers.associateBy { it.id }

            if (anchorMember != null) {
                when (relation) {
                    RelationType.SON, RelationType.DAUGHTER -> {
                        generation = (anchorMember.generation + 1L).coerceIn(0L, 200L)
                        if (anchorMember.genderEnum == Gender.MALE) {
                            fatherId = anchorMember.id
                            motherId = when {
                                selectedMotherId != null -> selectedMotherId.takeIf { it.isNotBlank() && it in memberById }
                                else -> anchorMember.spouseIds.firstOrNull()?.let { memberById[it] }
                                    ?.takeIf { it.genderEnum == Gender.FEMALE }?.id
                            }
                        } else {
                            motherId = anchorMember.id
                            fatherId = when {
                                selectedFatherId != null -> selectedFatherId.takeIf { it.isNotBlank() && it in memberById }
                                else -> anchorMember.spouseIds.firstOrNull()?.let { memberById[it] }
                                    ?.takeIf { it.genderEnum == Gender.MALE }?.id
                            }
                        }
                    }

                    RelationType.FATHER -> {
                        generation = (anchorMember.generation - 1L).coerceAtLeast(0L)
                        val existingMother = anchorMember.motherId.takeIf { it.isNotBlank() }?.let { memberById[it] }
                        if (existingMother != null) {
                            spouseIds = listOf(existingMother.id)
                            val updatedSpouses = (existingMother.spouseIds + newMemberRef.id).distinct().take(10)
                            batch.update(
                                treeRef.collection("members").document(existingMother.id),
                                mapOf("spouseIds" to updatedSpouses, "updatedAt" to FieldValue.serverTimestamp())
                            )
                        }
                        batch.update(
                            treeRef.collection("members").document(anchorMember.id),
                            mapOf("fatherId" to newMemberRef.id, "updatedAt" to FieldValue.serverTimestamp())
                        )
                    }

                    RelationType.MOTHER -> {
                        generation = (anchorMember.generation - 1L).coerceAtLeast(0L)
                        val existingFather = anchorMember.fatherId.takeIf { it.isNotBlank() }?.let { memberById[it] }
                        if (existingFather != null) {
                            spouseIds = listOf(existingFather.id)
                            val updatedSpouses = (existingFather.spouseIds + newMemberRef.id).distinct().take(10)
                            batch.update(
                                treeRef.collection("members").document(existingFather.id),
                                mapOf("spouseIds" to updatedSpouses, "updatedAt" to FieldValue.serverTimestamp())
                            )
                        }
                        batch.update(
                            treeRef.collection("members").document(anchorMember.id),
                            mapOf("motherId" to newMemberRef.id, "updatedAt" to FieldValue.serverTimestamp())
                        )
                    }

                    RelationType.SPOUSE -> {
                        generation = anchorMember.generation.coerceIn(0L, 200L)
                        spouseIds = listOf(anchorMember.id)
                        val updatedSpouses = (anchorMember.spouseIds + newMemberRef.id).distinct().take(10)
                        batch.update(
                            treeRef.collection("members").document(anchorMember.id),
                            mapOf("spouseIds" to updatedSpouses, "updatedAt" to FieldValue.serverTimestamp())
                        )
                    }

                    RelationType.BROTHER, RelationType.SISTER -> {
                        generation = anchorMember.generation.coerceIn(0L, 200L)
                        fatherId = anchorMember.fatherId.takeIf { it.isNotBlank() }
                        motherId = anchorMember.motherId.takeIf { it.isNotBlank() }
                    }

                    RelationType.STANDALONE -> {
                        generation = 0L
                    }
                }
            }

            val payload = buildMap<String, Any> {
                put("treeId", treeId)
                put("createdBy", uid)
                put("name", cleanName)
                if (fullName.isNotBlank()) put("fullName", fullName.trim().take(160))
                put("gender", gender.name)
                put("alive", alive)
                put("generation", generation)
                if (!fatherId.isNullOrBlank()) put("fatherId", fatherId)
                if (!motherId.isNullOrBlank()) put("motherId", motherId)
                put("spouseIds", spouseIds)
                if (birthDate.isNotBlank()) put("birthDate", birthDate.trim().take(40))
                if (deathDate.isNotBlank()) put("deathDate", deathDate.trim().take(40))
                if (birthCity.isNotBlank()) put("birthCity", birthCity.trim().take(80))
                if (branchName.isNotBlank()) put("branchName", branchName.trim().take(80))
                if (phone.isNotBlank()) put("phone", phone.trim().take(30))
                if (notes.isNotBlank()) put("notes", notes.trim().take(500))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            batch.set(newMemberRef, payload)
            batch.update(
                treeRef,
                mapOf(
                    "memberCount" to (allMembers.size + 1).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()

            Result.success(newMemberRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addBulkChildren(
        treeId: String,
        anchorMember: FamilyMember,
        motherId: String?,
        children: List<BulkChildDraft>,
        allMembers: List<FamilyMember>,
    ): Result<Int> {
        val path = "trees/$treeId/members"
        return try {
            val uid = requireUserId()
            val cleanList = children
                .map { it.copy(name = it.name.trim().take(80)) }
                .filter { it.name.isNotEmpty() }
            require(cleanList.isNotEmpty()) { "يرجى إضافة اسم واحد على الأقل" }

            val treeRef = db.collection("trees").document(treeId)
            val membersRef = treeRef.collection("members")
            val byId = allMembers.associateBy { it.id }

            val fatherId: String?
            val resolvedMotherId: String?
            if (anchorMember.genderEnum == Gender.MALE) {
                fatherId = anchorMember.id
                resolvedMotherId = motherId?.takeIf { it.isNotBlank() && it in byId }
            } else {
                resolvedMotherId = anchorMember.id
                fatherId = anchorMember.spouseIds.firstOrNull()?.let { byId[it] }
                    ?.takeIf { it.genderEnum == Gender.MALE }?.id
            }

            val existingMaxOrder = allMembers
                .filter { it.fatherId == anchorMember.id || it.motherId == anchorMember.id }
                .maxOfOrNull { it.sortOrder } ?: 0L
            val generation = (anchorMember.generation + 1L).coerceIn(0L, 200L)

            val batch = db.batch()
            cleanList.take(80).forEachIndexed { idx, draft ->
                val newRef = membersRef.document()
                val payload = buildMap<String, Any> {
                    put("treeId", treeId)
                    put("createdBy", uid)
                    put("name", draft.name)
                    put("gender", draft.gender.name)
                    put("alive", true)
                    put("generation", generation)
                    if (!fatherId.isNullOrBlank()) put("fatherId", fatherId)
                    if (!resolvedMotherId.isNullOrBlank()) put("motherId", resolvedMotherId)
                    put("spouseIds", emptyList<String>())
                    put("sortOrder", (existingMaxOrder + idx + 1L).coerceIn(-100000L, 100000L))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(newRef, payload)
            }
            batch.update(
                treeRef,
                mapOf(
                    "memberCount" to (allMembers.size + cleanList.size).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(cleanList.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMembersSortOrders(
        treeId: String,
        orderedMemberIds: List<String>,
    ): Result<Unit> {
        val path = "trees/$treeId/members"
        return try {
            requireUserId()
            val membersRef = db.collection("trees").document(treeId).collection("members")
            val batch = db.batch()
            orderedMemberIds.take(200).forEachIndexed { index, id ->
                batch.update(
                    membersRef.document(id),
                    mapOf(
                        "sortOrder" to (index + 1).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ACTIVITY CHANGE LOGS ---

    fun observeChanges(treeId: String): Flow<List<TreeChangeLog>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || treeId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "trees/$treeId/changes"
        emitAll(
            db.collection("trees").document(treeId).collection("changes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TreeChangeLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                        .take(100)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun logChange(
        treeId: String,
        actorName: String,
        changeType: ChangeLogType,
        summary: String,
        targetMemberId: String = "",
        targetMemberName: String = "",
        diffLabel: String = "",
        undoField: String = "",
        undoValue: String = "",
    ) {
        val uid = auth.currentUser?.uid ?: return
        val path = "trees/$treeId/changes"
        try {
            val payload = buildMap<String, Any> {
                put("treeId", treeId)
                put("actorId", uid)
                put("actorName", actorName.trim().ifBlank { "عضو العائلة" }.take(80))
                put("changeType", changeType.name)
                put("summary", summary.trim().take(200))
                if (targetMemberId.isNotBlank()) put("targetMemberId", targetMemberId.take(128))
                if (targetMemberName.isNotBlank()) put("targetMemberName", targetMemberName.take(80))
                if (diffLabel.isNotBlank()) put("diffLabel", diffLabel.take(160))
                if (undoField.isNotBlank()) put("undoField", undoField.take(40))
                if (undoValue.isNotBlank()) put("undoValue", undoValue.take(128))
                put("undone", false)
                put("createdAt", FieldValue.serverTimestamp())
            }
            db.collection("trees").document(treeId).collection("changes").document()
                .set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
        }
    }

    suspend fun undoChange(treeId: String, change: TreeChangeLog): Result<Unit> {
        val path = "trees/$treeId/changes/${change.id}"
        return try {
            requireUserId()
            val treeRef = db.collection("trees").document(treeId)
            val batch = db.batch()
            if (change.targetMemberId.isNotBlank() && change.undoField == "motherId") {
                val memberRef = treeRef.collection("members").document(change.targetMemberId)
                batch.update(
                    memberRef,
                    mapOf(
                        "motherId" to if (change.undoValue.isBlank()) FieldValue.delete() else change.undoValue,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else if (change.changeTypeEnum == ChangeLogType.ADD && change.targetMemberId.isNotBlank()) {
                batch.delete(treeRef.collection("members").document(change.targetMemberId))
            }
            batch.update(treeRef.collection("changes").document(change.id), mapOf("undone" to true))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMember(
        treeId: String,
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
        linkedUserId: String? = null,
    ): Result<Unit> {
        val path = "trees/$treeId/members/$memberId"
        return try {
            requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "يرجى إدخال اسم الفرد" }
            val updates = buildMap<String, Any> {
                put("name", cleanName)
                put("fullName", fullName.trim().take(160))
                put("gender", gender.name)
                put("alive", alive)
                put("birthDate", birthDate.trim().take(40))
                put("deathDate", deathDate.trim().take(40))
                put("birthCity", birthCity.trim().take(80))
                put("branchName", branchName.trim().take(80))
                put("phone", phone.trim().take(30))
                put("notes", notes.trim().take(500))
                if (linkedUserId != null) put("linkedUserId", linkedUserId.take(128))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("trees").document(treeId).collection("members").document(memberId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMemberMother(
        treeId: String,
        memberId: String,
        motherId: String?,
    ): Result<Unit> {
        val path = "trees/$treeId/members/$memberId"
        return try {
            requireUserId()
            val updates = mapOf<String, Any>(
                "motherId" to if (motherId.isNullOrBlank()) FieldValue.delete() else motherId.take(128),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("trees").document(treeId).collection("members").document(memberId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun assignChildrenToMother(
        treeId: String,
        motherId: String,
        assignedChildIds: List<String>,
        removedChildIds: List<String> = emptyList(),
    ): Result<Unit> {
        val path = "trees/$treeId/members"
        return try {
            requireUserId()
            val membersRef = db.collection("trees").document(treeId).collection("members")
            val batch = db.batch()
            assignedChildIds.distinct().take(200).forEach { childId ->
                batch.update(
                    membersRef.document(childId),
                    mapOf(
                        "motherId" to motherId.take(128),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            removedChildIds.distinct().filter { it !in assignedChildIds }.take(200).forEach { childId ->
                batch.update(
                    membersRef.document(childId),
                    mapOf(
                        "motherId" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMember(treeId: String, memberId: String, newCount: Int): Result<Unit> {
        val path = "trees/$treeId/members/$memberId"
        return try {
            requireUserId()
            val treeRef = db.collection("trees").document(treeId)
            val batch = db.batch()
            batch.delete(treeRef.collection("members").document(memberId))
            batch.update(
                treeRef,
                mapOf(
                    "memberCount" to newCount.coerceAtLeast(0).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- NEWS ---

    fun observeNews(treeId: String): Flow<List<FamilyNews>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || treeId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "trees/$treeId/news"
        emitAll(
            db.collection("trees").document(treeId).collection("news")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FamilyNews::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun postNews(
        treeId: String,
        authorName: String,
        category: NewsCategory,
        title: String,
        body: String,
        memberName: String,
        eventDate: String,
        audience: String = "all",
        locationUrl: String = "",
        photoBase64: String = "",
    ): Result<Unit> {
        var path = "trees/$treeId/news"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "يرجى إدخال عنوان الخبر" }
            val ref = db.collection("trees").document(treeId).collection("news").document()
            path = ref.path
            val payload = buildMap<String, Any> {
                put("treeId", treeId)
                put("authorId", uid)
                put("authorName", authorName.trim().ifBlank { "عضو العائلة" }.take(80))
                put("category", category.name)
                put("title", cleanTitle)
                put("body", body.trim().take(1000))
                if (memberName.isNotBlank()) put("memberName", memberName.trim().take(80))
                if (eventDate.isNotBlank()) put("eventDate", eventDate.trim().take(40))
                put("audience", audience.take(20).ifBlank { "all" })
                if (locationUrl.isNotBlank()) put("locationUrl", locationUrl.trim().take(500))
                if (photoBase64.isNotBlank() && photoBase64.length <= 180000) put("photoBase64", photoBase64)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNews(treeId: String, newsId: String): Result<Unit> {
        val path = "trees/$treeId/news/$newsId"
        return try {
            requireUserId()
            db.collection("trees").document(treeId).collection("news").document(newsId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- INVITES & COLLABORATION ---

    fun observeMyInvites(userId: String): Flow<List<TreeInvite>> = flow {
        val path = "invites"
        emitAll(
            db.collection("invites")
                .whereEqualTo("ownerId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TreeInvite::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- COLLABORATORS (Owner / Editor / Viewer + Tree Position) ---

    fun observeCollaborators(treeId: String): Flow<List<TreeCollaborator>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || treeId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "trees/$treeId/collaborators"
        emitAll(
            db.collection("trees").document(treeId).collection("collaborators")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TreeCollaborator::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<TreeCollaborator> {
                            when (it.roleEnum) {
                                TreeRole.OWNER -> 0
                                TreeRole.EDITOR -> 1
                                TreeRole.VIEWER -> 2
                            }
                        }.thenBy { it.displayName }
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun ensureMyCollaboratorEntry(
        tree: FamilyTree,
        displayName: String,
        email: String,
        linkedMemberId: String = "",
        linkedMemberName: String = "",
    ) {
        val uid = auth.currentUser?.uid ?: return
        if (uid !in tree.memberUids) return
        val path = "trees/${tree.id}/collaborators/$uid"
        try {
            val ref = db.collection("trees").document(tree.id).collection("collaborators").document(uid)
            val snap = ref.get().await()
            val expectedRole = tree.roleOf(uid).key
            if (!snap.exists()) {
                val payload = buildMap<String, Any> {
                    put("treeId", tree.id)
                    put("userId", uid)
                    put("displayName", displayName.trim().ifBlank { "عضو العائلة" }.take(80))
                    if (email.isNotBlank()) put("email", email.trim().take(120))
                    put("role", expectedRole)
                    if (linkedMemberId.isNotBlank()) put("linkedMemberId", linkedMemberId.take(128))
                    if (linkedMemberName.isNotBlank()) put("linkedMemberName", linkedMemberName.take(80))
                    put("joinedAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            } else if (snap.getString("linkedMemberId").isNullOrBlank() && linkedMemberId.isNotBlank()) {
                ref.update(
                    mapOf(
                        "linkedMemberId" to linkedMemberId.take(128),
                        "linkedMemberName" to linkedMemberName.take(80),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
        }
    }

    suspend fun updateCollaboratorRole(
        tree: FamilyTree,
        targetUserId: String,
        newRole: TreeRole,
    ): Result<Unit> {
        val path = "trees/${tree.id}/collaborators/$targetUserId"
        return try {
            val uid = requireUserId()
            require(tree.ownerId == uid) { "فقط مالك الشجرة يمكنه تعديل الصلاحيات" }
            require(targetUserId != tree.ownerId) { "لا يمكن تغيير صلاحية المالك" }
            require(newRole != TreeRole.OWNER) { "لا يمكن نقل الملكية من هنا" }

            val treeRef = db.collection("trees").document(tree.id)
            val collabRef = treeRef.collection("collaborators").document(targetUserId)
            val batch = db.batch()
            val editorUpdate = if (newRole == TreeRole.EDITOR) {
                FieldValue.arrayUnion(targetUserId)
            } else {
                FieldValue.arrayRemove(targetUserId)
            }
            batch.update(
                treeRef,
                mapOf("editorUids" to editorUpdate, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                collabRef,
                mapOf("role" to newRole.key, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun linkCollaboratorToMember(
        treeId: String,
        targetUserId: String,
        memberId: String,
        memberName: String,
        alsoUpdateMemberNode: Boolean,
    ): Result<Unit> {
        val path = "trees/$treeId/collaborators/$targetUserId"
        return try {
            requireUserId()
            val treeRef = db.collection("trees").document(treeId)
            val batch = db.batch()
            batch.update(
                treeRef.collection("collaborators").document(targetUserId),
                mapOf(
                    "linkedMemberId" to memberId.take(128),
                    "linkedMemberName" to memberName.take(80),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (alsoUpdateMemberNode && memberId.isNotBlank()) {
                batch.update(
                    treeRef.collection("members").document(memberId),
                    mapOf(
                        "linkedUserId" to targetUserId.take(128),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeCollaborator(
        tree: FamilyTree,
        targetUserId: String,
    ): Result<Unit> {
        val path = "trees/${tree.id}/collaborators/$targetUserId"
        return try {
            val uid = requireUserId()
            require(tree.ownerId == uid) { "فقط مالك الشجرة يمكنه إزالة الأعضاء" }
            require(targetUserId != tree.ownerId) { "لا يمكن إزالة المالك من الشجرة" }

            val treeRef = db.collection("trees").document(tree.id)
            val batch = db.batch()
            batch.update(
                treeRef,
                mapOf(
                    "memberUids" to FieldValue.arrayRemove(targetUserId),
                    "editorUids" to FieldValue.arrayRemove(targetUserId),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.delete(treeRef.collection("collaborators").document(targetUserId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createInvite(
        tree: FamilyTree,
        role: String = "editor",
        maxUses: Long = 25L,
        targetMemberId: String = "",
        targetMemberName: String = "",
    ): Result<String> {
        var path = "invites"
        return try {
            val uid = requireUserId()
            require(tree.ownerId == uid) { "فقط مالك الشجرة يمكنه إنشاء دعوات" }
            val code = generateInviteCode()
            val ref = db.collection("invites").document(code)
            path = ref.path
            val validRole = if (role == "viewer") "viewer" else "editor"
            val payload = buildMap<String, Any> {
                put("treeId", tree.id)
                put("treeName", tree.name.take(80))
                put("ownerId", uid)
                put("role", validRole)
                put("active", true)
                put("usesCount", 0L)
                put("maxUses", maxUses.coerceIn(1L, 1000L))
                if (targetMemberId.isNotBlank()) put("targetMemberId", targetMemberId.take(128))
                if (targetMemberName.isNotBlank()) put("targetMemberName", targetMemberName.take(80))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleInviteActive(code: String, active: Boolean): Result<Unit> {
        val path = "invites/$code"
        return try {
            requireUserId()
            db.collection("invites").document(code).update(
                mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinTreeByInviteCode(rawCode: String): Result<String> {
        val code = rawCode.trim().uppercase()
        var path = "invites/$code"
        return try {
            val uid = requireUserId()
            require(code.matches(Regex("^[a-zA-Z0-9_\\-]{4,64}$"))) {
                "رمز الدعوة غير صالح"
            }
            val inviteSnap = db.collection("invites").document(code).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("لم يتم العثور على رمز الدعوة"))
            }
            val invite = inviteSnap.toObject(
                TreeInvite::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("بيانات الدعوة غير صالحة"))

            if (!invite.active) {
                return Result.failure(IllegalStateException("تم إيقاف رمز الدعوة هذا"))
            }
            if (invite.usesCount >= invite.maxUses) {
                return Result.failure(IllegalStateException("تم بلوغ الحد الأقصى لاستخدام رمز الدعوة"))
            }

            // Already a member? Simply switch to the tree cleanly
            val treeRef = db.collection("trees").document(invite.treeId)
            val treeSnap = try {
                treeRef.get().await()
            } catch (_: Exception) {
                null
            }
            if (treeSnap != null && treeSnap.exists()) {
                val existingTree = treeSnap.toObject(FamilyTree::class.java)
                if (existingTree != null && uid in existingTree.memberUids) {
                    return Result.success(invite.treeId)
                }
            }

            // For non-members, security rules block direct `get` on `/trees/{treeId}` before joining.
            // We use FieldValue.arrayUnion inside the verified batch!
            path = treeRef.path
            val batch = db.batch()
            val treeUpdates = buildMap<String, Any> {
                put("memberUids", FieldValue.arrayUnion(uid))
                if (invite.role == "editor") {
                    put("editorUids", FieldValue.arrayUnion(uid))
                }
                put("lastInviteCode", code)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.update(treeRef, treeUpdates)
            batch.update(
                db.collection("invites").document(code),
                mapOf(
                    "usesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()

            // Register joining user inside collaborators subcollection with their role & optional tree position
            val currentUser = auth.currentUser
            val userDisplayName = currentUser?.displayName?.trim()?.ifBlank { "عضو العائلة" } ?: "عضو العائلة"
            val userEmail = currentUser?.email?.trim().orEmpty()
            val collabPayload = buildMap<String, Any> {
                put("treeId", invite.treeId)
                put("userId", uid)
                put("displayName", userDisplayName.take(80))
                if (userEmail.isNotBlank()) put("email", userEmail.take(120))
                put("role", if (invite.role == "editor") "editor" else "viewer")
                if (invite.targetMemberId.isNotBlank()) put("linkedMemberId", invite.targetMemberId.take(128))
                if (invite.targetMemberName.isNotBlank()) put("linkedMemberName", invite.targetMemberName.take(80))
                put("joinedAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            try {
                treeRef.collection("collaborators").document(uid).set(collabPayload).await()
                if (invite.role == "editor" && invite.targetMemberId.isNotBlank()) {
                    treeRef.collection("members").document(invite.targetMemberId).update(
                        mapOf("linkedUserId" to uid, "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
            } catch (_: Exception) {
                // Best-effort collaborator profile backfill happens on tree open
            }

            db.collection("users").document(uid).update(
                buildMap<String, Any> {
                    put("defaultTreeId", invite.treeId)
                    if (invite.targetMemberId.isNotBlank()) put("selfMemberId", invite.targetMemberId.take(128))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
            ).await()

            Result.success(invite.treeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- BACKUP & RESTORE (JSON snapshot matching cloud schema) ---

    fun exportTreeToJson(tree: FamilyTree, members: List<FamilyMember>, news: List<FamilyNews>): String {
        val root = JSONObject()
        root.put("format", "shajara_backup_v1")
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("treeName", tree.name)
        root.put("treeDescription", tree.description)

        val membersArr = JSONArray()
        for (m in members) {
            membersArr.put(
                JSONObject().apply {
                    put("oldId", m.id)
                    put("name", m.name)
                    put("fullName", m.fullName)
                    put("gender", m.gender)
                    put("alive", m.alive)
                    put("generation", m.generation)
                    put("fatherId", m.fatherId)
                    put("motherId", m.motherId)
                    put("spouseIds", JSONArray(m.spouseIds))
                    put("birthDate", m.birthDate)
                    put("deathDate", m.deathDate)
                    put("birthCity", m.birthCity)
                    put("branchName", m.branchName)
                    put("phone", m.phone)
                    put("notes", m.notes)
                    put("sortOrder", m.sortOrder)
                }
            )
        }
        root.put("members", membersArr)

        val newsArr = JSONArray()
        for (n in news) {
            newsArr.put(
                JSONObject().apply {
                    put("category", n.category)
                    put("title", n.title)
                    put("body", n.body)
                    put("memberName", n.memberName)
                    put("eventDate", n.eventDate)
                    put("authorName", n.authorName)
                }
            )
        }
        root.put("news", newsArr)
        return root.toString(2)
    }

    suspend fun importTreeFromJson(jsonText: String): Result<String> {
        var path = "trees"
        return try {
            val uid = requireUserId()
            val root = JSONObject(jsonText)
            val treeName = root.optString("treeName", "شجرة مستوردة").trim().ifBlank { "شجرة مستوردة" }.take(80)
            val treeDesc = root.optString("treeDescription", "").trim().take(300)
            val membersArr = root.optJSONArray("members") ?: JSONArray()

            val treeRef = db.collection("trees").document()
            path = treeRef.path

            val idMap = mutableMapOf<String, String>()
            for (i in 0 until membersArr.length()) {
                val obj = membersArr.getJSONObject(i)
                val oldId = obj.optString("oldId", "tmp_$i")
                val newDocId = treeRef.collection("members").document().id
                idMap[oldId] = newDocId
            }

            val treePayload = buildMap<String, Any> {
                put("ownerId", uid)
                put("name", treeName)
                if (treeDesc.isNotEmpty()) put("description", treeDesc)
                put("memberUids", listOf(uid))
                put("editorUids", listOf(uid))
                put("memberCount", membersArr.length().toLong())
                put("generationCount", 1L)
                put("lastBackupAt", FieldValue.serverTimestamp())
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            treeRef.set(treePayload).await()

            // Write members in chunks of 400 to respect Firestore 500-op batch limit
            var batch = db.batch()
            var opsInBatch = 0
            for (i in 0 until membersArr.length()) {
                val obj = membersArr.getJSONObject(i)
                val oldId = obj.optString("oldId", "tmp_$i")
                val newId = idMap[oldId] ?: continue
                val oldFather = obj.optString("fatherId", "")
                val oldMother = obj.optString("motherId", "")
                val oldSpouses = obj.optJSONArray("spouseIds") ?: JSONArray()
                val mappedSpouses = (0 until oldSpouses.length())
                    .mapNotNull { idMap[oldSpouses.optString(it)] }
                    .distinct()
                    .take(10)

                val payload = buildMap<String, Any> {
                    put("treeId", treeRef.id)
                    put("createdBy", uid)
                    put("name", obj.optString("name", "فرد").take(80).ifBlank { "فرد" })
                    val full = obj.optString("fullName", "").take(160)
                    if (full.isNotBlank()) put("fullName", full)
                    put("gender", Gender.fromRaw(obj.optString("gender")).name)
                    put("alive", obj.optBoolean("alive", true))
                    put("generation", obj.optLong("generation", 0L).coerceIn(0L, 200L))
                    idMap[oldFather]?.let { put("fatherId", it) }
                    idMap[oldMother]?.let { put("motherId", it) }
                    put("spouseIds", mappedSpouses)
                    val birth = obj.optString("birthDate", "").take(40)
                    if (birth.isNotBlank()) put("birthDate", birth)
                    val death = obj.optString("deathDate", "").take(40)
                    if (death.isNotBlank()) put("deathDate", death)
                    val city = obj.optString("birthCity", "").take(80)
                    if (city.isNotBlank()) put("birthCity", city)
                    val branch = obj.optString("branchName", "").take(80)
                    if (branch.isNotBlank()) put("branchName", branch)
                    val phone = obj.optString("phone", "").take(30)
                    if (phone.isNotBlank()) put("phone", phone)
                    val notes = obj.optString("notes", "").take(500)
                    if (notes.isNotBlank()) put("notes", notes)
                    val sortOrder = obj.optLong("sortOrder", 0L).coerceIn(-100000L, 100000L)
                    if (sortOrder != 0L) put("sortOrder", sortOrder)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(treeRef.collection("members").document(newId), payload)
                opsInBatch++
                if (opsInBatch >= 400) {
                    batch.commit().await()
                    batch = db.batch()
                    opsInBatch = 0
                }
            }
            if (opsInBatch > 0) batch.commit().await()

            db.collection("users").document(uid).update(
                mapOf("defaultTreeId" to treeRef.id, "updatedAt" to FieldValue.serverTimestamp())
            ).await()

            Result.success(treeRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
