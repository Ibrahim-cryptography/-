package com.example.ui.state

import com.example.data.FamilyMember

/**
 * Sorts siblings and children strictly oldest → youngest.
 * Supports Western digits ("1990", "1990-05-12", "12/05/1990")
 * and Arabic-Indic digits ("١٩٩٠", "١٩٩٠/٠٥/١٢").
 * Ties or undated members respect manual [FamilyMember.sortOrder],
 * then creation time, then name.
 */
object BirthOrderSorter {

    private fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '٠'..'٩' -> sb.append((ch - '٠' + '0'.code).toChar())
                in '۰'..'۹' -> sb.append((ch - '۰' + '0'.code).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Extracts a sortable integer date key (YYYYMMDD) from flexible Arabic/English date strings.
     * Returns Int.MAX_VALUE if no year is found so undated entries follow dated ones
     * (and sort by manual sortOrder among themselves).
     */
    fun extractDateKey(rawDate: String): Int {
        val normalized = normalizeDigits(rawDate.trim())
        if (normalized.isEmpty()) return Int.MAX_VALUE

        // Prefer 4-digit year anywhere in the string
        val yearMatch = Regex("""(1[0-9]{3}|2[0-9]{3})""").find(normalized)
        if (yearMatch != null) {
            val year = yearMatch.value.toIntOrNull() ?: return Int.MAX_VALUE
            val nums = Regex("""\d+""").findAll(normalized).mapNotNull { it.value.toIntOrNull() }.toList()
            val month = when {
                nums.size >= 3 && nums[0] == year -> nums[1].coerceIn(1, 12)
                nums.size >= 3 && nums[2] == year -> nums[1].coerceIn(1, 12)
                nums.size == 2 && nums[0] == year -> nums[1].coerceIn(1, 12)
                nums.size == 2 && nums[1] == year -> nums[0].coerceIn(1, 12)
                else -> 6
            }
            val day = when {
                nums.size >= 3 && nums[0] == year -> nums[2].coerceIn(1, 31)
                nums.size >= 3 && nums[2] == year -> nums[0].coerceIn(1, 31)
                else -> 15
            }
            return year * 10000 + month * 100 + day
        }

        // Fallback: 3-digit Hijri/early year like 980 or 1400 already handled above
        val shortYear = Regex("""\b(\d{3,4})\b""").find(normalized)?.value?.toIntOrNull()
        return if (shortYear != null) shortYear * 10000 + 615 else Int.MAX_VALUE
    }

    val comparator: Comparator<FamilyMember> = Comparator { a, b ->
        // Primary: manual sortOrder when both have explicit non-zero orders,
        // otherwise birth date key (oldest first) then sortOrder then creation time then name.
        val keyA = extractDateKey(a.birthDate)
        val keyB = extractDateKey(b.birthDate)
        val dateCmp = keyA.compareTo(keyB)
        if (dateCmp != 0 && keyA != Int.MAX_VALUE && keyB != Int.MAX_VALUE) {
            return@Comparator dateCmp
        }
        val orderCmp = a.sortOrder.compareTo(b.sortOrder)
        if (orderCmp != 0) return@Comparator orderCmp
        if (dateCmp != 0) return@Comparator dateCmp
        val timeA = a.createdAt?.seconds ?: Long.MAX_VALUE
        val timeB = b.createdAt?.seconds ?: Long.MAX_VALUE
        val timeCmp = timeA.compareTo(timeB)
        if (timeCmp != 0) return@Comparator timeCmp
        a.name.compareTo(b.name)
    }

    fun sort(members: List<FamilyMember>): List<FamilyMember> = members.sortedWith(comparator)
}
