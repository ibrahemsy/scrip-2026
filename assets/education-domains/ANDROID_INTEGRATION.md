# Android / Kotlin integration

The education-domain catalog is stored once at the repository root in
`assets/education-domains/`. The Android module packages that directory as
application assets through `app/build.gradle.kts`; do not copy the 40 family
files into a second folder.

## Kotlin API

Use `com.example.education.EducationDomainRepository` from a ViewModel or
another lifecycle-aware component:

```kotlin
private val domainRepository = EducationDomainRepository(applicationContext)

viewModelScope.launch {
    val catalog = domainRepository.loadCatalog()
    val medicineFamily = domainRepository.loadFamily("01-medicine")
    val selectedTrack = domainRepository.findTrack("01-001")
}
```

The repository reads the catalog and one family file at a time. Its suspend
functions perform file reading and JSON parsing on `Dispatchers.IO`, and it
caches the catalog and previously loaded families in memory. Calling
`findTrack("01-001")` opens only the owning family file, not all 40 files.

## Returned data

- `EducationDomainCatalog`: version, total record count and family list.
- `EducationDomainFamily`: Arabic/English family names, subject-area labels,
  record count and the relative JSON asset path.
- `EducationDomainTrack`: bilingual title and learning metadata, learning
  objectives, 8 drawing specifications, 3D specifications, animation plans,
  simulation scenarios, assessment blueprint and safety-review metadata.

Drawing, 3D, animation and simulation entries are specifications. They do not
represent rendered images, models, videos or executable simulations.

## Packaging

The Android Gradle source set points at `../assets/education-domains` from
the `app` module. This packages the JSON files without another runtime JSON
library. The repository uses Android's built-in `org.json` API and the
Kotlin coroutines dependency already declared by the app.

## Integrity check

From the repository root run:

```bash
python tools/validate_education_domains.py
```

The validator checks JSON parsing, the repository schema keywords used by the
catalog, required properties, family/file counts, ID uniqueness and ranges,
family ownership, and drawing/3D/animation/simulation specification counts.
It uses only the Python standard library.

Structural validation is not a substitute for subject-matter review,
professional accreditation, safety review or testing the rendered media.
