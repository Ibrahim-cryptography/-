package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class Gender {
    MALE,
    FEMALE;

    companion object {
        fun fromRaw(raw: String?): Gender =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: MALE
    }
}

enum class NewsCategory(val arabicLabel: String) {
    BIRTH("مولود جديد"),
    MARRIAGE("زواج مبارك"),
    PASSING("خبر وفاة"),
    EVENT("مناسبة عائلية"),
    GENERAL("خبر عام");

    companion object {
        fun fromRaw(raw: String?): NewsCategory =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: GENERAL
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val englishName: String = "",
    val email: String = "",
    val phone: String = "",
    val defaultTreeId: String = "",
    val selfMemberId: String = "",
    val birthDate: String = "",
    val birthCity: String = "",
    val calendarType: String = "gregorian",
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun completionCount(): Int {
        var count = 1 // account name is always present
        if (phone.isNotBlank()) count++
        if (birthDate.isNotBlank()) count++
        if (birthCity.isNotBlank()) count++
        return count
    }

    fun missingFieldsLabel(): String {
        val missing = buildList {
            if (phone.isBlank()) add("رقم الجوال")
            if (birthDate.isBlank()) add("تاريخ الميلاد")
            if (birthCity.isBlank()) add("مدينة الميلاد")
        }
        return if (missing.isEmpty()) "ملفك الشخصي مكتمل" else "ينقصها: ${missing.joinToString("، ")}"
    }
}

@Keep
@IgnoreExtraProperties
data class FamilyTree(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val description: String = "",
    val memberUids: List<String> = emptyList(),
    val editorUids: List<String> = emptyList(),
    val rootMemberId: String = "",
    val memberCount: Long = 0L,
    val generationCount: Long = 0L,
    val lastInviteCode: String = "",
    val lastBackupAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FamilyMember(
    @DocumentId val id: String = "",
    val treeId: String = "",
    val createdBy: String = "",
    val name: String = "",
    val fullName: String = "",
    val gender: String = Gender.MALE.name,
    val alive: Boolean = true,
    val generation: Long = 0L,
    val fatherId: String = "",
    val motherId: String = "",
    val spouseIds: List<String> = emptyList(),
    val birthDate: String = "",
    val deathDate: String = "",
    val birthCity: String = "",
    val branchName: String = "",
    val phone: String = "",
    val notes: String = "",
    val linkedUserId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val genderEnum: Gender get() = Gender.fromRaw(gender)
}

@Keep
@IgnoreExtraProperties
data class FamilyNews(
    @DocumentId val id: String = "",
    val treeId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val category: String = NewsCategory.GENERAL.name,
    val title: String = "",
    val body: String = "",
    val memberName: String = "",
    val eventDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: NewsCategory get() = NewsCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class TreeInvite(
    @DocumentId val id: String = "",
    val treeId: String = "",
    val treeName: String = "",
    val ownerId: String = "",
    val role: String = "editor",
    val active: Boolean = true,
    val usesCount: Long = 0L,
    val maxUses: Long = 25L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
