package com.example.ui.state

import com.example.data.FamilyMember
import com.example.data.Gender
import java.text.SimpleDateFormat
import java.util.Locale

data class RelationshipResult(
    val memberA: FamilyMember,
    val memberB: FamilyMember,
    val label: String,
    val explanation: String,
    val commonAncestor: FamilyMember?,
    val pathA: List<FamilyMember>,
    val pathB: List<FamilyMember>,
)

data class LineageStep(
    val member: FamilyMember,
    val generationNumber: Int,
    val spouse: FamilyMember?,
    val siblingNote: String,
    val isSelf: Boolean,
    val isEarliestAncestor: Boolean,
)

data class LineageInfo(
    val steps: List<LineageStep>,
    val fullChainText: String,
    val generationCount: Int,
)

data class OutlineNode(
    val member: FamilyMember,
    val level: Int,
    val children: List<OutlineNode>,
    val descendantsCount: Int,
)

data class SunburstSector(
    val member: FamilyMember,
    val ring: Int,
    val startAngle: Float,
    val sweepAngle: Float,
    val isSelfLineage: Boolean,
    val descendantsCount: Int,
)

data class SunburstLayout(
    val root: FamilyMember?,
    val sectors: List<SunburstSector>,
    val maxRing: Int,
    val totalInChart: Int,
    val topAncestorWithDescendants: Pair<FamilyMember, Int>?,
)

data class RichTreeStats(
    val title: String,
    val subtitle: String,
    val totalMembers: Int,
    val generationCount: Int,
    val branchCount: Int,
    val inLawsCount: Int,
    val livingCount: Int,
    val deceasedCount: Int,
    val livingPercent: Int,
    val maleCount: Int,
    val femaleCount: Int,
    val avgChildrenPerFamily: Float,
    val generationDistribution: List<Pair<Int, Int>>,
    val largestGeneration: Int,
    val completenessPercent: Int,
    val fullyCompleteCount: Int,
    val missingBirthDateCount: Int,
    val missingBirthCityCount: Int,
    val missingPhoneCount: Int,
    val missingNotesCount: Int,
    val topMaleNames: List<Pair<String, Int>>,
    val topFemaleNames: List<Pair<String, Int>>,
    val birthCities: List<Pair<String, Int>>,
    val monthlyGrowth: List<Pair<String, Int>>,
    val branchCounts: List<Pair<String, Int>>,
    val hasAnyBirthDate: Boolean,
)

object TreeAnalytics {

    fun findEarliestRoot(members: List<FamilyMember>, selfMemberId: String? = null): FamilyMember? {
        if (members.isEmpty()) return null
        val byId = members.associateBy { it.id }
        val self = selfMemberId?.let { byId[it] } ?: members.firstOrNull { it.linkedUserId.isNotBlank() }
        if (self != null) {
            var cur: FamilyMember = self
            val visited = mutableSetOf(cur.id)
            while (cur.fatherId.isNotBlank() && cur.fatherId in byId && visited.add(cur.fatherId)) {
                cur = byId.getValue(cur.fatherId)
            }
            return cur
        }
        return members.firstOrNull { (it.fatherId.isBlank() || it.fatherId !in byId) && (it.motherId.isBlank() || it.motherId !in byId) }
            ?: members.minByOrNull { it.generation }
    }

    fun getAncestorChain(member: FamilyMember, byId: Map<String, FamilyMember>): List<FamilyMember> {
        val chain = mutableListOf<FamilyMember>()
        var cur: FamilyMember? = member
        val visited = mutableSetOf<String>()
        while (cur != null && visited.add(cur.id)) {
            val current = cur
            chain.add(current)
            val nextId = current.fatherId.takeIf { it.isNotBlank() && it in byId }
                ?: current.motherId.takeIf { it.isNotBlank() && it in byId }
            cur = nextId?.let { byId[it] }
        }
        return chain
    }

    fun findRelationship(a: FamilyMember, b: FamilyMember, members: List<FamilyMember>): RelationshipResult {
        if (a.id == b.id) {
            return RelationshipResult(a, b, "نفس الفرد", "لقد اخترت نفس الشخص في الخانتين.", a, listOf(a), listOf(b))
        }
        val byId = members.associateBy { it.id }

        // Direct spouse check
        if (b.id in a.spouseIds || a.id in b.spouseIds) {
            val label = if (a.genderEnum == Gender.MALE) "زوج وزوجة" else "زوجة وزوج"
            return RelationshipResult(a, b, label, "رابطة زواج مباشرة بين ${a.name} و${b.name}.", null, listOf(a), listOf(b))
        }

        // BFS from both parents upward to support maternal & paternal lines accurately
        fun ancestorDistances(start: FamilyMember): Map<String, List<FamilyMember>> {
            val paths = mutableMapOf<String, List<FamilyMember>>()
            val queue = ArrayDeque<List<FamilyMember>>()
            queue.add(listOf(start))
            paths[start.id] = listOf(start)
            while (queue.isNotEmpty()) {
                val path = queue.removeFirst()
                val node = path.last()
                listOfNotNull(
                    node.fatherId.takeIf { it.isNotBlank() && it in byId },
                    node.motherId.takeIf { it.isNotBlank() && it in byId },
                ).forEach { pId ->
                    if (pId !in paths) {
                        val nextPath = path + byId.getValue(pId)
                        paths[pId] = nextPath
                        queue.add(nextPath)
                    }
                }
            }
            return paths
        }

        val pathsA = ancestorDistances(a)
        val pathsB = ancestorDistances(b)
        val commonIds = pathsA.keys.intersect(pathsB.keys)

        if (commonIds.isEmpty()) {
            // Check in-law via spouses
            val viaSpouseA = a.spouseIds.firstOrNull { spId -> byId[spId]?.let { ancestorDistances(it).keys.intersect(pathsB.keys).isNotEmpty() } == true }
            val viaSpouseB = b.spouseIds.firstOrNull { spId -> byId[spId]?.let { ancestorDistances(it).keys.intersect(pathsA.keys).isNotEmpty() } == true }
            if (viaSpouseA != null || viaSpouseB != null) {
                return RelationshipResult(
                    a, b,
                    "نسب ومصاهرة",
                    "يرتبط ${a.name} و${b.name} عن طريق المصاهرة والعائلة الممتدة.",
                    null,
                    listOf(a),
                    listOf(b),
                )
            }
            return RelationshipResult(
                a, b,
                "لم يُعثر على جد مشترك مباشر",
                "قد ينتمي الفردان إلى فرعين لم يُربط بينهما في الشجرة بعد.",
                null,
                listOf(a),
                listOf(b),
            )
        }

        val bestId = commonIds.minByOrNull { (pathsA[it]!!.size - 1) + (pathsB[it]!!.size - 1) }!!
        val lca = byId.getValue(bestId)
        val pA = pathsA.getValue(bestId)
        val pB = pathsB.getValue(bestId)
        val distA = pA.size - 1
        val distB = pB.size - 1

        val isMaleA = a.genderEnum == Gender.MALE
        val label = when {
            distA == 1 && distB == 0 -> if (isMaleA) "${a.name} ابن ${b.name}" else "${a.name} ابنة ${b.name}"
            distA == 0 && distB == 1 -> if (isMaleA) "${a.name} والد ${b.name}" else "${a.name} والدة ${b.name}"
            distA == 2 && distB == 0 -> if (isMaleA) "${a.name} حفيد ${b.name}" else "${a.name} حفيدة ${b.name}"
            distA == 0 && distB == 2 -> if (isMaleA) "${a.name} جد ${b.name}" else "${a.name} جدة ${b.name}"
            distA == 1 && distB == 1 -> if (isMaleA) "أخوان / أخ وأخت" else "أختان / أخت وأخ"
            distA == 1 && distB == 2 -> {
                val parentOfB = pB.getOrNull(1)
                val paternal = parentOfB?.id == b.fatherId
                when {
                    paternal && isMaleA -> "${a.name} عم ${b.name}"
                    paternal && !isMaleA -> "${a.name} عمة ${b.name}"
                    !paternal && isMaleA -> "${a.name} خال ${b.name}"
                    else -> "${a.name} خالة ${b.name}"
                }
            }
            distA == 2 && distB == 1 -> {
                val parentOfA = pA.getOrNull(1)
                val paternal = parentOfA?.id == a.fatherId
                if (paternal) "${a.name} ابن/ابنة أخ لـ ${b.name}" else "${a.name} ابن/ابنة أخت لـ ${b.name}"
            }
            distA == 2 && distB == 2 -> "أبناء عمومة / خؤولة"
            distA == 0 && distB > 2 -> if (isMaleA) "${a.name} جد أعلى لـ ${b.name} (${distB} أجيال)" else "${a.name} جدة عليا لـ ${b.name}"
            distB == 0 && distA > 2 -> if (isMaleA) "${a.name} من ذرية ${b.name} (${distA} أجيال)" else "${a.name} من ذرية ${b.name}"
            else -> "أقارب من الدرجة ${distA + distB}"
        }

        val explanation = "يلتقي نسب ${a.name} و${b.name} عند «${lca.name}» (${if (distA == 0 || distB == 0) "خط نسب مباشر" else "$distA و$distB خطوات صعوداً"})."

        return RelationshipResult(
            memberA = a,
            memberB = b,
            label = label,
            explanation = explanation,
            commonAncestor = lca,
            pathA = pA,
            pathB = pB,
        )
    }

    fun buildLineageChain(
        selfMember: FamilyMember?,
        members: List<FamilyMember>,
        treeName: String,
    ): LineageInfo {
        if (selfMember == null || members.isEmpty()) {
            return LineageInfo(emptyList(), "", 0)
        }
        val byId = members.associateBy { it.id }
        val rawChain = getAncestorChain(selfMember, byId)
        val totalGens = rawChain.size

        val steps = rawChain.mapIndexed { index, m ->
            val genNum = totalGens - index
            val spouse = m.spouseIds.firstOrNull()?.let { byId[it] }
            val siblingsCount = members.count { other ->
                other.id != m.id && (
                    (m.fatherId.isNotBlank() && other.fatherId == m.fatherId) ||
                        (m.motherId.isNotBlank() && other.motherId == m.motherId)
                    )
            }
            val siblingNote = when {
                siblingsCount == 0 -> ""
                index == 0 && siblingsCount == 1 -> "لك أخ أو أخت واحدة"
                index == 0 && siblingsCount == 2 -> "لك أخوان"
                index == 0 -> "لك $siblingsCount إخوة"
                siblingsCount == 1 -> if (m.genderEnum == Gender.MALE) "له أخ أو أخت" else "لها أخ أو أخت"
                siblingsCount == 2 -> if (m.genderEnum == Gender.MALE) "له أخوان" else "لها أخوان"
                else -> if (m.genderEnum == Gender.MALE) "له $siblingsCount إخوة" else "لها $siblingsCount إخوة"
            }
            LineageStep(
                member = m,
                generationNumber = genNum,
                spouse = spouse,
                siblingNote = siblingNote,
                isSelf = index == 0,
                isEarliestAncestor = index == rawChain.lastIndex,
            )
        }

        val joined = rawChain.joinToString(" بن ") { it.name }
        val fullText = if (treeName.isNotBlank() && !joined.contains(treeName)) "$joined $treeName" else joined
        return LineageInfo(steps = steps, fullChainText = fullText, generationCount = totalGens)
    }

    fun buildOutlineRoots(members: List<FamilyMember>): List<OutlineNode> {
        if (members.isEmpty()) return emptyList()
        val byId = members.associateBy { it.id }
        val childrenMap = mutableMapOf<String, MutableList<FamilyMember>>()
        for (m in members) {
            val pId = m.fatherId.takeIf { it.isNotBlank() && it in byId }
                ?: m.motherId.takeIf { it.isNotBlank() && it in byId }
            if (pId != null) {
                childrenMap.getOrPut(pId) { mutableListOf() }.add(m)
            }
        }

        val visited = mutableSetOf<String>()
        fun buildNode(m: FamilyMember, level: Int): OutlineNode {
            visited.add(m.id)
            val kids = childrenMap[m.id].orEmpty()
                .filter { it.id !in visited }
                .sortedBy { it.name }
                .map { buildNode(it, level + 1) }
            val desc = kids.sumOf { 1 + it.descendantsCount }
            return OutlineNode(member = m, level = level, children = kids, descendantsCount = desc)
        }

        val rootCandidates = members.filter { m ->
            (m.fatherId.isBlank() || m.fatherId !in byId) &&
                (m.motherId.isBlank() || m.motherId !in byId)
        }.sortedWith(compareBy({ it.generation }, { it.name }))

        val roots = mutableListOf<OutlineNode>()
        for (r in rootCandidates) {
            if (r.id !in visited) {
                // Skip pure spouses attached to another root that has children
                val isAttachedSpouse = r.spouseIds.any { spId ->
                    spId in visited || (byId[spId] != null && childrenMap[spId].orEmpty().isNotEmpty() && childrenMap[r.id].orEmpty().isEmpty())
                }
                if (!isAttachedSpouse) {
                    roots.add(buildNode(r, 0))
                }
            }
        }
        if (roots.isEmpty() && members.isNotEmpty()) {
            roots.add(buildNode(members.first(), 0))
        }
        return roots
    }

    fun buildSunburstLayout(
        rootMember: FamilyMember?,
        selfMemberId: String?,
        members: List<FamilyMember>,
    ): SunburstLayout {
        if (rootMember == null || members.isEmpty()) {
            return SunburstLayout(null, emptyList(), 0, 0, null)
        }
        val byId = members.associateBy { it.id }
        val selfLineageIds = selfMemberId?.let { byId[it] }
            ?.let { getAncestorChain(it, byId).map { m -> m.id }.toSet() }
            ?: emptySet()

        val childrenMap = mutableMapOf<String, MutableList<FamilyMember>>()
        for (m in members) {
            val pId = m.fatherId.takeIf { it.isNotBlank() && it in byId }
                ?: m.motherId.takeIf { it.isNotBlank() && it in byId }
            if (pId != null) childrenMap.getOrPut(pId) { mutableListOf() }.add(m)
        }

        val weightCache = mutableMapOf<String, Int>()
        val descCache = mutableMapOf<String, Int>()
        fun computeWeight(id: String, visiting: MutableSet<String>): Int {
            weightCache[id]?.let { return it }
            if (!visiting.add(id)) return 1
            val kids = childrenMap[id].orEmpty().filter { it.id != id }
            val w = if (kids.isEmpty()) 1 else kids.sumOf { computeWeight(it.id, visiting) }.coerceAtLeast(1)
            val d = kids.sumOf {
                computeWeight(it.id, visiting)
                1 + (descCache[it.id] ?: 0)
            }
            visiting.remove(id)
            weightCache[id] = w
            descCache[id] = d
            return w
        }
        computeWeight(rootMember.id, mutableSetOf())

        val sectors = mutableListOf<SunburstSector>()
        var maxRing = 0
        val visited = mutableSetOf(rootMember.id)

        fun traverse(parentId: String, startAngle: Float, sweepAngle: Float, ring: Int) {
            if (ring > 5) return
            val kids = childrenMap[parentId].orEmpty()
                .filter { it.id !in visited }
                .sortedBy { it.name }
            if (kids.isEmpty()) return
            val totalWeight = kids.sumOf { weightCache[it.id] ?: 1 }.coerceAtLeast(1)
            var currentAngle = startAngle
            for (kid in kids) {
                visited.add(kid.id)
                val w = weightCache[kid.id] ?: 1
                val kidSweep = sweepAngle * (w.toFloat() / totalWeight.toFloat())
                if (ring > maxRing) maxRing = ring
                sectors.add(
                    SunburstSector(
                        member = kid,
                        ring = ring,
                        startAngle = currentAngle,
                        sweepAngle = kidSweep,
                        isSelfLineage = kid.id in selfLineageIds,
                        descendantsCount = descCache[kid.id] ?: 0,
                    )
                )
                traverse(kid.id, currentAngle, kidSweep, ring + 1)
                currentAngle += kidSweep
            }
        }

        traverse(rootMember.id, -90f, 360f, 1)

        val topAncestor = sectors.maxByOrNull { it.descendantsCount }
            ?.takeIf { it.descendantsCount > 0 }
            ?.let { it.member to it.descendantsCount }

        return SunburstLayout(
            root = rootMember,
            sectors = sectors,
            maxRing = maxRing.coerceAtLeast(1),
            totalInChart = visited.size,
            topAncestorWithDescendants = topAncestor,
        )
    }

    fun collectDescendants(root: FamilyMember, members: List<FamilyMember>): List<FamilyMember> {
        val byId = members.associateBy { it.id }
        val result = mutableListOf<FamilyMember>()
        val seen = mutableSetOf<String>()
        val queue = ArrayDeque<FamilyMember>()
        queue.add(root)
        seen.add(root.id)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            result.add(cur)
            members.filter { it.fatherId == cur.id || it.motherId == cur.id }.forEach { child ->
                if (seen.add(child.id)) queue.add(child)
            }
        }
        return result.ifEmpty { listOfNotNull(byId[root.id]) }
    }

    fun computeRichStats(
        allMembers: List<FamilyMember>,
        selfMemberId: String?,
        treeName: String,
        onlySelfBranch: Boolean,
    ): RichTreeStats {
        val byId = allMembers.associateBy { it.id }
        val self = selfMemberId?.let { byId[it] } ?: allMembers.firstOrNull { it.linkedUserId.isNotBlank() }

        val scopeMembers = if (onlySelfBranch && self != null) {
            collectDescendants(self, allMembers)
        } else {
            allMembers
        }

        val layout = TreeLayoutEngine.computeLayout(scopeMembers)
        val total = scopeMembers.size
        val living = scopeMembers.count { it.alive }
        val deceased = total - living
        val livingPercent = if (total == 0) 0 else ((living * 100f) / total).toInt()
        val males = scopeMembers.count { it.genderEnum == Gender.MALE }
        val females = total - males

        // In-laws: spouses who have no parents recorded in the tree
        val inLawsCount = scopeMembers.count { m ->
            val hasParent = (m.fatherId.isNotBlank() && m.fatherId in byId) || (m.motherId.isNotBlank() && m.motherId in byId)
            !hasParent && m.spouseIds.any { it in byId }
        }

        // Branches
        val branches = scopeMembers
            .map { it.branchName.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
        val rootChildrenCount = findEarliestRoot(scopeMembers, selfMemberId)?.let { r ->
            scopeMembers.count { it.fatherId == r.id || it.motherId == r.id }
        } ?: 0
        val branchCount = if (branches.isNotEmpty()) branches.size else rootChildrenCount

        // Average children per parent family
        val parentsWithKids = scopeMembers.mapNotNull { m ->
            val kids = scopeMembers.count { it.fatherId == m.id || it.motherId == m.id }
            if (kids > 0) kids else null
        }
        val avgChildren = if (parentsWithKids.isNotEmpty()) {
            parentsWithKids.average().toFloat()
        } else 0f

        // Generation distribution
        val genDist = layout.nodes
            .groupingBy { it.level + 1 }
            .eachCount()
            .entries
            .sortedBy { it.key }
            .map { it.key to it.value }
        val largestGen = genDist.maxByOrNull { it.second }?.first ?: 1

        // Data completeness breakdown (birthDate, birthCity, phone, notes)
        val missingBirth = scopeMembers.count { it.birthDate.isBlank() }
        val missingCity = scopeMembers.count { it.birthCity.isBlank() }
        val missingPhone = scopeMembers.count { it.phone.isBlank() }
        val missingNotes = scopeMembers.count { it.notes.isBlank() }
        val fullyComplete = scopeMembers.count {
            it.birthDate.isNotBlank() && it.birthCity.isNotBlank() && it.phone.isNotBlank()
        }
        val totalSlots = (total * 3).coerceAtLeast(1)
        val filledSlots = (total - missingBirth) + (total - missingCity) + (total - missingPhone)
        val completenessPct = if (total == 0) 0 else ((filledSlots * 100f) / totalSlots).toInt()

        // FREE Unlocked Analytics: Top Male & Female Names
        val topMaleNames = scopeMembers
            .filter { it.genderEnum == Gender.MALE && it.name.isNotBlank() }
            .groupingBy { it.name.trim() }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(8)
            .map { it.key to it.value }

        val topFemaleNames = scopeMembers
            .filter { it.genderEnum == Gender.FEMALE && it.name.isNotBlank() }
            .groupingBy { it.name.trim() }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(8)
            .map { it.key to it.value }

        // FREE Unlocked Analytics: Birth Cities
        val birthCities = scopeMembers
            .map { it.birthCity.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(8)
            .map { it.key to it.value }

        // FREE Unlocked Analytics: Monthly Growth (from createdAt timestamps)
        val monthFormat = SimpleDateFormat("MMM yy", Locale.forLanguageTag("ar"))
        val monthlyGrowth = scopeMembers
            .mapNotNull { it.createdAt?.toDate() }
            .sorted()
            .groupingBy { monthFormat.format(it) }
            .eachCount()
            .entries
            .toList()
            .takeLast(6)
            .map { it.key to it.value }

        val title = if (onlySelfBranch && self != null) {
            val lineage = buildLineageChain(self, allMembers, treeName)
            "ذرية ${lineage.fullChainText.ifBlank { self.name }}"
        } else {
            treeName
        }

        val subtitle = if (onlySelfBranch) "أنت وذريتك في شجرة $treeName" else "كل أفراد الشجرة"

        return RichTreeStats(
            title = title,
            subtitle = subtitle,
            totalMembers = total,
            generationCount = layout.generationCount,
            branchCount = branchCount,
            inLawsCount = inLawsCount,
            livingCount = living,
            deceasedCount = deceased,
            livingPercent = livingPercent,
            maleCount = males,
            femaleCount = females,
            avgChildrenPerFamily = avgChildren,
            generationDistribution = genDist,
            largestGeneration = largestGen,
            completenessPercent = completenessPct,
            fullyCompleteCount = fullyComplete,
            missingBirthDateCount = missingBirth,
            missingBirthCityCount = missingCity,
            missingPhoneCount = missingPhone,
            missingNotesCount = missingNotes,
            topMaleNames = topMaleNames,
            topFemaleNames = topFemaleNames,
            birthCities = birthCities,
            monthlyGrowth = monthlyGrowth,
            branchCounts = branches,
            hasAnyBirthDate = scopeMembers.any { it.birthDate.isNotBlank() },
        )
    }

    fun buildRecentChanges(members: List<FamilyMember>): List<FamilyMember> =
        members.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }.take(25)
}
