package com.example.education

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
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

    /** Loads the separate 200-specialty taxonomy used by the expanded domain browser. */
    suspend fun loadExpandedDomains(): List<EducationSpecialtyDomain> = withContext(Dispatchers.IO) {
        expandedDomainCache ?: synchronized(this@EducationDomainRepository) {
            expandedDomainCache ?: run {
                val root = JSONObject(readAsset("domain-taxonomy-200.json"))
                val items = root.getJSONArray("domains")
                val domains = ArrayList<EducationSpecialtyDomain>(items.length())
                for (index in 0 until items.length()) {
                    val item = items.getJSONObject(index)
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
                require(domains.size == root.getInt("domainCount")) {
                    "Expanded domain count does not match its taxonomy manifest."
                }
                require(domains.map { it.id }.distinct().size == domains.size) {
                    "Expanded domain taxonomy contains duplicate IDs."
                }
                require(domains.all { it.visualizationExamplesAr.size >= 6 }) {
                    "Every specialty must provide at least six group-specific visual examples."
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
