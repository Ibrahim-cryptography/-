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
                            val spouse = anchorMember.spouseIds.firstOrNull()?.let { memberById[it] }
                            if (spouse != null && spouse.genderEnum == Gender.FEMALE) {
                                motherId = spouse.id
                            }
                        } else {
                            motherId = anchorMember.id
                            val spouse = anchorMember.spouseIds.firstOrNull()?.let { memberById[it] }
                            if (spouse != null && spouse.genderEnum == Gender.MALE) {
                                fatherId = spouse.id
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

    suspend fun createInvite(
        tree: FamilyTree,
        role: String = "editor",
        maxUses: Long = 25L,
    ): Result<String> {
        var path = "invites"
        return try {
            val uid = requireUserId()
            require(tree.ownerId == uid) { "فقط مالك الشجرة يمكنه إنشاء دعوات" }
            val code = generateInviteCode()
            val ref = db.collection("invites").document(code)
            path = ref.path
            val validRole = if (role == "viewer") "viewer" else "editor"
            val payload = mapOf(
                "treeId" to tree.id,
                "treeName" to tree.name.take(80),
                "ownerId" to uid,
                "role" to validRole,
                "active" to true,
                "usesCount" to 0L,
                "maxUses" to maxUses.coerceIn(1L, 1000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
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

            db.collection("users").document(uid).update(
                mapOf(
                    "defaultTreeId" to invite.treeId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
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
