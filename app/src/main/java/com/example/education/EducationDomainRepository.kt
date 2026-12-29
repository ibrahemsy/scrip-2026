package com.example.education

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Reads the shared education-domain catalog packaged in app/src/main/assets.
 * The Gradle source set points to the repository-level assets/education-domains directory.
 */
class EducationDomainRepository(context: Context) {
    private val appContext = context.applicationContext

    @Volatile
    private var catalogCache: EducationDomainCatalog? = null

    private val familyCache = ConcurrentHashMap<String, List<EducationDomainTrack>>()

    @Volatile
    private var expandedDomainCache: List<EducationSpecialtyDomain>? = null

    /**
     * Loads 200 primary anchors, 165 unique family sub-specialties, and 160 supplemental fields.
     * IDs are stable and appended in the order of their source catalogues.
     */
    suspend fun loadExpandedDomains(): List<EducationSpecialtyDomain> = withContext(Dispatchers.IO) {
        expandedDomainCache ?: synchronized(this@EducationDomainRepository) {
            expandedDomainCache ?: run {
                val baseRoot = JSONObject(readAsset("domain-taxonomy-200.json"))
                val baseItems = baseRoot.getJSONArray("domains")
                val domains = ArrayList<EducationSpecialtyDomain>(EXPANDED_DOMAIN_COUNT)
                for (index in 0 until baseItems.length()) {
                    val item = baseItems.getJSONObject(index)
                    domains += EducationSpecialtyDomain(
                        id = item.requiredText("id"),
                        titleAr = item.requiredText("titleAr"),
                        titleEn = item.requiredText("titleEn"),
                        groupTitleAr = item.requiredText("groupTitleAr"),
                        groupTitleEn = item.requiredText("groupTitleEn"),
                        subdomains = item.stringArray("subdomains"),
                        visualizationPlan = item.stringArray("visualizationPlan"),
                        visualizationProfileId = item.requiredText("visualizationProfileId"),
                        visualizationExamplesAr = item.stringArray("visualizationExamplesAr"),
                        specialtyScopeNoteAr = item.requiredText("specialtyScopeNoteAr"),
                    )
                }

                val profileById = domains.distinctBy { it.visualizationProfileId }
                    .associateBy { it.visualizationProfileId }
                val names = domains.mapTo(mutableSetOf()) { it.titleAr }
                val familyArray = JSONObject(readAsset("catalog.json")).getJSONArray("families")

                for (familyIndex in 0 until familyArray.length()) {
                    val family = familyArray.getJSONObject(familyIndex)
                    val familyId = family.requiredText("id")
                    val profileId = FAMILY_PROFILE_IDS[familyId]
                        ?: throw IllegalArgumentException("No visual profile is mapped for $familyId.")
                    val profile = profileById[profileId]
                        ?: throw IllegalArgumentException("Missing visual profile $profileId for $familyId.")
                    val sourceFile = family.requiredText("file")
                    require(sourceFile.startsWith("families/") && !sourceFile.contains("..")) {
                        "Invalid family asset path for $familyId."
                    }
                    val records = JSONObject(readAsset(sourceFile)).getJSONArray("domains")
                    val subjectAreas = linkedMapOf<String, String>()
                    val subjectFocuses = linkedMapOf<String, LinkedHashSet<String>>()
                    for (recordIndex in 0 until records.length()) {
                        val record = records.getJSONObject(recordIndex)
                        val arabic = record.requiredText("subjectAreaAr")
                        val english = record.requiredText("subjectAreaEn")
                        val focus = record.requiredText("competencyFocusAr")
                        val previous = subjectAreas.putIfAbsent(arabic, english)
                        require(previous == null || previous == english) {
                            "Conflicting English labels for subject area $arabic."
                        }
                        subjectFocuses.getOrPut(arabic) { linkedSetOf() }.add(focus)
                    }
                    require(subjectAreas.keys == family.stringArray("subjectAreasAr").toSet()) {
                        "Family subject-area index does not match $sourceFile."
                    }

                    for ((arabic, english) in subjectAreas) {
                        if (!names.add(arabic)) continue
                        val focuses = subjectFocuses[arabic]?.toList().orEmpty()
                        require(focuses.size == 10) {
                            "Subject area $arabic must provide ten distinct competency focuses, got ${focuses.size}."
                        }
                        val examples = listOf(
                            "رسم تفصيلي يوضح ${focuses[3]} في $arabic",
                            "مخطط تحليلي يشرح ${focuses[4]} ضمن $arabic",
                            "خريطة مفاهيم تربط ${focuses[5]} بمفاهيم $arabic",
                            "مقارنة منظمة تعرض ${focuses[6]} في $arabic",
                            "تسلسل بصري يوضح ${focuses[7]} في $arabic",
                            "مثال تطبيقي مصور حول ${focuses[8]} في $arabic",
                        )
                        domains += EducationSpecialtyDomain(
                            id = String.format(Locale.ROOT, "D%03d", domains.size + 1),
                            titleAr = arabic,
                            titleEn = english,
                            groupTitleAr = profile.groupTitleAr,
                            groupTitleEn = profile.groupTitleEn,
                            subdomains = listOf(
                                "$arabic — ${focuses[0]}",
                                "$arabic — ${focuses[1]}",
                                "$arabic — ${focuses[2]}",
                            ),
                            visualizationPlan = profile.visualizationPlan,
                            visualizationProfileId = profileId,
                            visualizationExamplesAr = examples,
                            specialtyScopeNoteAr = profile.specialtyScopeNoteAr,
                        )
                    }
                }

                val supplementalArray = JSONArray().apply {
                    listOf("specialty-expansion-60.json", "specialty-expansion-100.json").forEach { assetName ->
                        val source = JSONObject(readAsset(assetName)).getJSONArray("domains")
                        for (index in 0 until source.length()) put(source.getJSONObject(index))
                    }
                }
                val profileByGroup = (0 until baseItems.length()).map { baseItems.getJSONObject(it) }
                    .distinctBy { it.requiredText("groupId") }
                    .associateBy { it.requiredText("groupId") }
                for (supplementalIndex in 0 until supplementalArray.length()) {
                    val item = supplementalArray.getJSONObject(supplementalIndex)
                    val arabic = item.requiredText("titleAr")
                    val english = item.requiredText("titleEn")
                    require(names.add(arabic)) { "Duplicate supplemental specialty title: $arabic." }
                    val groupId = item.requiredText("groupId")
                    val profile = profileByGroup[groupId]
                        ?: throw IllegalArgumentException("Missing visual profile for supplemental group $groupId.")
                    val subdomains = item.stringArray("subdomains")
                    require(subdomains.size == 3 && subdomains.distinct().size == 3) {
                        "Supplemental specialty $arabic must define three distinct subdomains."
                    }
                    val examples = listOf(
                        "خريطة مكونات $arabic: ${subdomains[0]}",
                        "مخطط عمليات يوضح ${subdomains[1]} ضمن $arabic",
                        "رسم تطبيقي يربط ${subdomains[0]} و${subdomains[2]} في $arabic",
                        "مصفوفة مقارنة بين تطبيقات ${subdomains[1]} و${subdomains[2]}",
                        "خط زمني أو تسلسل مراحل ${subdomains[0]}",
                        "مثال تحليلي حول ${subdomains[2]} في $arabic",
                    )
                    domains += EducationSpecialtyDomain(
                        id = String.format(Locale.ROOT, "D%03d", domains.size + 1),
                        titleAr = arabic,
                        titleEn = english,
                        groupTitleAr = profile.requiredText("groupTitleAr"),
                        groupTitleEn = profile.requiredText("groupTitleEn"),
                        subdomains = subdomains.map { "$arabic — $it" },
                        visualizationPlan = profile.stringArray("visualizationPlan"),
                        visualizationProfileId = profile.requiredText("visualizationProfileId"),
                        visualizationExamplesAr = examples,
                        specialtyScopeNoteAr = profile.requiredText("specialtyScopeNoteAr"),
                    )
                }

                require(domains.size == EXPANDED_DOMAIN_COUNT) {
                    "Expanded specialty taxonomy expected $EXPANDED_DOMAIN_COUNT entries, got ${domains.size}."
                }
                require(domains.map { it.id }.distinct().size == domains.size) {
                    "Expanded domain taxonomy contains duplicate IDs."
                }
                require(domains.map { it.titleAr }.distinct().size == domains.size) {
                    "Expanded domain taxonomy contains duplicate Arabic titles."
                }
                require(domains.all { it.visualizationExamplesAr.size >= 6 }) {
                    "Every specialty must provide at least six subject-specific visual examples."
                }
                domains.toList().also { expandedDomainCache = it }
            }
        }
    }

    suspend fun loadCatalog(): EducationDomainCatalog = withContext(Dispatchers.IO) {
        catalogCache ?: synchronized(this@EducationDomainRepository) {
            catalogCache ?: run {
                val root = JSONObject(readAsset("catalog.json"))
                val familyArray = root.getJSONArray("families")
                val families = ArrayList<EducationDomainFamily>(familyArray.length())

                for (index in 0 until familyArray.length()) {
                    val item = familyArray.getJSONObject(index)
                    val familyId = item.requiredText("id")
                    families += EducationDomainFamily(
                        id = familyId,
                        titleAr = item.requiredText("titleAr"),
                        titleEn = item.requiredText("titleEn"),
                        recordCount = item.getInt("recordCount"),
                        file = item.requiredText("file"),
                        idPrefix = item.optString("idPrefix", familyId.take(2)),
                        subjectAreasAr = item.stringArray("subjectAreasAr"),
                    )
                }

                val catalog = EducationDomainCatalog(
                    title = root.requiredText("title"),
                    version = root.requiredText("version"),
                    totalRecords = root.getInt("totalRecords"),
                    familyCount = root.getInt("familyCount"),
                    families = families,
                )
                require(catalog.families.size == catalog.familyCount) {
                    "Catalog family count does not match its family list."
                }
                require(catalog.families.map { it.id }.distinct().size == catalog.families.size) {
                    "Catalog contains duplicate family IDs."
                }

                catalogCache = catalog
                catalog
            }
        }
    }

    /** Loads one family file (250 records in the current catalog) and caches it in memory. */
    suspend fun loadFamily(familyId: String): List<EducationDomainTrack> {
        val family = loadCatalog().families.firstOrNull { it.id == familyId }
            ?: throw NoSuchElementException("Unknown education family: $familyId")

        require(
            family.file.startsWith("families/") &&
                !family.file.startsWith("/") &&
                !family.file.contains("..")
        ) {
            "Invalid family asset path for $familyId"
        }

        return withContext(Dispatchers.IO) {
            familyCache[familyId] ?: synchronized(familyCache) {
                familyCache[familyId] ?: run {
                    val root = JSONObject(readAsset(family.file))
                    val domainArray = root.getJSONArray("domains")
                    require(domainArray.length() == family.recordCount) {
                        "Family $familyId expected " + family.recordCount +
                            " records, got " + domainArray.length() + "."
                    }

                    val records = ArrayList<EducationDomainTrack>(domainArray.length())
                    val ids = HashSet<String>(domainArray.length())

                    for (index in 0 until domainArray.length()) {
                        val track = parseTrack(domainArray.getJSONObject(index))
                        require(track.id.matches(TRACK_ID)) {
                            "Invalid education track ID: " + track.id
                        }
                        require(track.id.startsWith(family.idPrefix + "-")) {
                            "Track " + track.id + " does not belong to " + familyId + "."
                        }
                        require(track.familyId == familyId) {
                            "Track " + track.id + " has a mismatched familyId."
                        }
                        require(ids.add(track.id)) {
                            "Duplicate education track ID: " + track.id
                        }
                        require(track.drawingSpecs.size == 8) {
                            "Track " + track.id + " must define exactly 8 drawing specifications."
                        }
                        require(track.threeDSpecs.size == 3) {
                            "Track " + track.id + " must define exactly 3 3D specifications."
                        }
                        require(track.animationSpecs.size == 3) {
                            "Track " + track.id + " must define exactly 3 animation specifications."
                        }
                        require(track.simulationSpecs.size == 3) {
                            "Track " + track.id + " must define exactly 3 simulation specifications."
                        }
                        records += track
                    }

                    records.toList().also { familyCache[familyId] = it }
                }
            }
        }
    }

    /** Finds a track by ID, for example 01-001, without opening all 40 family files. */
    suspend fun findTrack(trackId: String): EducationDomainTrack? {
        if (!trackId.matches(TRACK_ID)) return null
        val prefix = trackId.substringBefore("-")
        val family = loadCatalog().families.firstOrNull { it.idPrefix == prefix } ?: return null
        return loadFamily(family.id).firstOrNull { it.id == trackId }
    }

    fun clearCache() {
        synchronized(this) {
            catalogCache = null
        }
        familyCache.clear()
        expandedDomainCache = null
    }

    private fun readAsset(path: String): String =
        appContext.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }

    private fun parseTrack(json: JSONObject): EducationDomainTrack =
        EducationDomainTrack(
            id = json.requiredText("id"),
            recordType = json.requiredText("recordType"),
            titleAr = json.requiredText("titleAr"),
            titleEn = json.requiredText("titleEn"),
            familyId = json.requiredText("familyId"),
            familyTitleAr = json.optString("familyTitleAr"),
            familyTitleEn = json.optString("familyTitleEn"),
            subjectAreaAr = json.requiredText("subjectAreaAr"),
            subjectAreaEn = json.requiredText("subjectAreaEn"),
            competencyFocusId = json.requiredText("competencyFocusId"),
            competencyFocusAr = json.optString("competencyFocusAr"),
            competencyFocusEn = json.optString("competencyFocusEn"),
            learningContextId = json.requiredText("learningContextId"),
            learningContextAr = json.optString("learningContextAr"),
            learningContextEn = json.optString("learningContextEn"),
            targetLevels = json.stringArray("targetLevels"),
            learningObjectivesAr = json.stringArray("learningObjectivesAr"),
            learningObjectivesEn = json.stringArray("learningObjectivesEn"),
            drawingSpecs = json.objectArray("drawingSpecs"),
            threeDSpecs = json.objectArray("threeDSpecs"),
            animationSpecs = json.objectArray("animationSpecs"),
            simulationSpecs = json.objectArray("simulationSpecs"),
            assessmentBlueprint = json.getJSONObject("assessmentBlueprint"),
            safetyReview = json.getJSONObject("safetyReview"),
        )

    private fun JSONObject.requiredText(key: String): String {
        val value = getString(key)
        require(value.isNotBlank()) { "Required field '$key' is blank." }
        return value
    }

    private fun JSONObject.stringArray(key: String): List<String> =
        getJSONArray(key).toStringList()

    private fun JSONObject.objectArray(key: String): List<JSONObject> =
        getJSONArray(key).objectList()

    private fun JSONArray.toStringList(): List<String> =
        List(length()) { index -> getString(index) }

    private fun JSONArray.objectList(): List<JSONObject> =
        List(length()) { index -> getJSONObject(index) }

    private companion object {
        const val EXPANDED_DOMAIN_COUNT = 525
        val FAMILY_PROFILE_IDS = mapOf(
            "01-medicine" to "G01",
            "02-dentistry" to "G02",
            "03-nursing" to "G01",
            "04-first-aid" to "G01",
            "05-pharmacy" to "G01",
            "06-biology" to "G03",
            "07-chemistry" to "G04",
            "08-physics" to "G05",
            "09-mathematics" to "G05",
            "10-computer-science" to "G06",
            "11-software" to "G06",
            "12-artificial-intelligence" to "G07",
            "13-cybersecurity" to "G07",
            "14-electrical-engineering" to "G08",
            "15-mechanical-engineering" to "G09",
            "16-civil-engineering" to "G10",
            "17-architecture" to "G11",
            "18-automotive" to "G09",
            "19-aviation" to "G20",
            "20-agriculture" to "G12",
            "21-veterinary" to "G03",
            "22-environment" to "G13",
            "23-geology" to "G13",
            "24-astronomy" to "G13",
            "25-business" to "G14",
            "26-accounting" to "G14",
            "27-finance" to "G14",
            "28-economics" to "G14",
            "29-law" to "G15",
            "30-education" to "G16",
            "31-languages" to "G16",
            "32-literature" to "G17",
            "33-poetry" to "G17",
            "34-visual-arts" to "G18",
            "35-music" to "G18",
            "36-design" to "G18",
            "37-beauty" to "G19",
            "38-culinary" to "G19",
            "39-sports" to "G20",
            "40-logistics" to "G20",
        )
        val TRACK_ID = Regex("^[0-9]{2}-[0-9]{3}$")
    }
}

data class EducationSpecialtyDomain(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val groupTitleAr: String,
    val groupTitleEn: String,
    val subdomains: List<String>,
    val visualizationPlan: List<String>,
    val visualizationProfileId: String,
    val visualizationExamplesAr: List<String>,
    val specialtyScopeNoteAr: String,
)

data class EducationDomainCatalog(
    val title: String,
    val version: String,
    val totalRecords: Int,
    val familyCount: Int,
    val families: List<EducationDomainFamily>,
)

data class EducationDomainFamily(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val recordCount: Int,
    val file: String,
    val idPrefix: String,
    val subjectAreasAr: List<String>,
)

data class EducationDomainTrack(
    val id: String,
    val recordType: String,
    val titleAr: String,
    val titleEn: String,
    val familyId: String,
    val familyTitleAr: String,
    val familyTitleEn: String,
    val subjectAreaAr: String,
    val subjectAreaEn: String,
    val competencyFocusId: String,
    val competencyFocusAr: String,
    val competencyFocusEn: String,
    val learningContextId: String,
    val learningContextAr: String,
    val learningContextEn: String,
    val targetLevels: List<String>,
    val learningObjectivesAr: List<String>,
    val learningObjectivesEn: List<String>,
    val drawingSpecs: List<JSONObject>,
    val threeDSpecs: List<JSONObject>,
    val animationSpecs: List<JSONObject>,
    val simulationSpecs: List<JSONObject>,
    val assessmentBlueprint: JSONObject,
    val safetyReview: JSONObject,
)
