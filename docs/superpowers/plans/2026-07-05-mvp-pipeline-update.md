# FinMaze MVP Pipeline Update Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rebuild the FinMaze MVP loop (home → levels → map → AR nav → mission → question → analysis) per `SPEC.md` v0.3, replacing the current v0.2 code and content with the job/investment/phone-installment storyline from `level.md`, per the decisions recorded in `docs/superpowers/specs/2026-07-05-mvp-pipeline-update-design.md`.

**Architecture:** MVVM with Compose Navigation, single in-memory `SessionState` shared via `SessionViewModel`. `MissionPart`/`PartStatus`/`FinMazeAiService`/`MissionPartRepository`/`QuestionContent` naming (already used by `SPEC.md` v0.3 text) replaces the legacy v0.2 code naming (`MissionNode`/`NodeStatus`/`RiskExplanationService`/`ScenarioContent`) still present in the repo. Content and prompts are simplified-Chinese; UI assets (`part*_qua.png`/`part*_title.png`) stay as-is (traditional-Chinese art).

**Tech Stack:** Kotlin, Jetpack Compose + Navigation, Retrofit/OkHttp/kotlinx.serialization (existing BlueLM plumbing, reused as-is), osmdroid, FusedLocationProviderClient, CameraX (new), Media3 ExoPlayer (new), SensorManager `TYPE_ROTATION_VECTOR` (new).

## Global Constraints

- minSdk 26, compileSdk 37, targetSdk 36 (unchanged, do not touch `app/build.gradle.kts` version fields other than adding dependencies).
- All user-facing and AI-prompt text is **simplified Chinese**, mainland-register phrasing (per design spec §內容決策, overrides `level.md`'s traditional-Chinese draft wording; do not change the already-produced `res/drawable`/`res/raw` assets).
- No PII input fields anywhere (SPEC §8): only age (Int), occupation (String enum-like), education (`EducationLevel`) on the home screen.
- Camera is preview-only — never capture/record/save; released the moment the question screen is entered (SPEC §8).
- Location is foreground-only, single/periodic reads for the arrival trigger, never persisted or uploaded (SPEC §8).
- Every BlueLM call (`explain`/`analyze`) must go through the existing retry/error-mapping pattern (`BlueLmErrorMapper`, `BlueLmException`) and must have a hand-authored fallback so the flow can always complete without a crash (SPEC §7.6, D3).
- Disclaimer text is exactly: `本內容為 AI 生成,僅供金融素養學習與反詐教育使用,不構成投資建議或金融服務推薦。` — reuse the existing `DisclaimerBlock` composable verbatim, do not restyle it.
- Naming: use `partId` (not `nodeId`), `MissionPart` (not `MissionNode`), `PartStatus` (not `NodeStatus`), `FinMazeAiService` (not `RiskExplanationService`), `MissionPartRepository`, `QuestionContent` throughout. Where a task says "delete", the file must actually be removed (`git rm` or plain deletion), not just left unreferenced.
- Run `./gradlew testDebugUnitTest` (fast JVM tests) after every task that touches Kotlin source; run it from the project root `/Users/yehweipingrubi/AndroidStudioProjects/FinMaze`.

---

## Task 1: Gradle dependencies + Manifest permissions

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/AndroidManifest.xml`

**Interfaces:**
- Produces: CameraX (`androidx.camera.core.*`, `androidx.camera.camera2.*`, `androidx.camera.lifecycle.*`, `androidx.camera.view.PreviewView`) and Media3 (`androidx.media3.exoplayer.ExoPlayer`, `androidx.media3.ui.PlayerView`) become available to later tasks (19, 21).

- [x] **Step 1: Add version entries to the catalog**

Open `gradle/libs.versions.toml` and add to `[versions]` (after `playServicesLocation = "21.4.0"`):

```toml
camerax = "1.4.1"
media3 = "1.5.1"
```

Add to `[libraries]` (after `play-services-location = ...`):

```toml
camerax-core = { group = "androidx.camera", name = "camera-core", version.ref = "camerax" }
camerax-camera2 = { group = "androidx.camera", name = "camera-camera2", version.ref = "camerax" }
camerax-lifecycle = { group = "androidx.camera", name = "camera-lifecycle", version.ref = "camerax" }
camerax-view = { group = "androidx.camera", name = "camera-view", version.ref = "camerax" }
media3-exoplayer = { group = "androidx.media3", name = "media3-exoplayer", version.ref = "media3" }
media3-ui = { group = "androidx.media3", name = "media3-ui", version.ref = "media3" }
```

- [x] **Step 2: Add the dependencies to the app module**

In `app/build.gradle.kts`, inside the `dependencies { ... }` block, right after `implementation(libs.play.services.location)`, add:

```kotlin
    implementation(libs.camerax.core)
    implementation(libs.camerax.camera2)
    implementation(libs.camerax.lifecycle)
    implementation(libs.camerax.view)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
```

- [x] **Step 3: Add the CAMERA permission and feature declaration**

In `app/src/main/AndroidManifest.xml`, after the existing `ACCESS_COARSE_LOCATION` permission line, add:

```xml
    <uses-permission android:name="android.permission.CAMERA" />

    <uses-feature android:name="android.hardware.camera.any" android:required="false" />
```

- [x] **Step 4: Verify the project still syncs and compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: `BUILD SUCCESSFUL` (no source changes yet, this only proves the new dependencies resolve).

- [x] **Step 5: Commit**

```bash
git add gradle/libs.versions.toml app/build.gradle.kts app/src/main/AndroidManifest.xml
git commit -m "build: add CameraX and Media3 dependencies, CAMERA permission"
```

---

## Task 2: Theme colors from color.md

**Files:**
- Modify: `app/src/main/java/com/example/finmaze/ui/theme/Color.kt`
- Modify: `app/src/main/java/com/example/finmaze/ui/theme/ExtendedColors.kt`
- Modify: `app/src/main/java/com/example/finmaze/ui/theme/Theme.kt`
- Test: `app/src/test/java/com/example/finmaze/ui/theme/ColorTest.kt`

**Interfaces:**
- Produces: `LightPrimary`/`DarkPrimary` etc. (same names as before, new values), `FinMazeExtendedColors` with `partLockedBg/Fg`, `partTargetBg/Fg`, `partCompletedBg/Fg`, `successBg/Fg`, `warningBg/Fg`, `infoBg/Fg` (risk* tokens removed). `FinMazeExtendedTheme.colors` accessor unchanged (consumed by Task 21/22's `DisclaimerBlock` usage and Task 17's marker renderer).

- [x] **Step 1: Write the failing test**

Create `app/src/test/java/com/example/finmaze/ui/theme/ColorTest.kt`:

```kotlin
package com.example.finmaze.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class ColorTest {

    @Test
    fun `light primary matches color md core palette`() {
        assertEquals(0xFF3B695E.toInt(), LightPrimary.value.toInt())
        assertEquals(0xFFFFFFFF.toInt(), LightOnPrimary.value.toInt())
        assertEquals(0xFFD1E8E2.toInt(), LightSecondary.value.toInt())
        assertEquals(0xFFFDFBF7.toInt(), LightSurface.value.toInt())
        assertEquals(0xFFF5F3EE.toInt(), LightBackground.value.toInt())
    }

    @Test
    fun `light semantic colors match color md system status palette`() {
        assertEquals(0xFFBA1A1A.toInt(), LightError.value.toInt())
        assertEquals(0xFFE6A23C.toInt(), LightExtendedColors.warningFg.value.toInt().let { LightExtendedColors.warningBg.value.toInt() })
        assertEquals(0xFF2E7D32.toInt(), LightExtendedColors.successBg.value.toInt())
        assertEquals(0xFF1976D2.toInt(), LightExtendedColors.infoBg.value.toInt())
    }

    @Test
    fun `extended colors no longer expose risk tokens and expose part tokens instead`() {
        // Compile-time check: these properties must exist on FinMazeExtendedColors.
        val colors = LightExtendedColors
        assertEquals(colors.partLockedBg, colors.partLockedBg)
        assertEquals(colors.partTargetBg, colors.partTargetBg)
        assertEquals(colors.partCompletedBg, colors.partCompletedBg)
    }
}
```

- [x] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.ui.theme.ColorTest"`
Expected: FAIL to compile — `LightPrimary` still has the old value `0xFF0F6F63`, and `partLockedBg` doesn't exist yet.

- [x] **Step 3: Rewrite Color.kt**

Replace the entire contents of `app/src/main/java/com/example/finmaze/ui/theme/Color.kt` with:

```kotlin
package com.example.finmaze.ui.theme

import androidx.compose.ui.graphics.Color

// ---- Light (color.md 一、核心介面配色) ----
val LightPrimary = Color(0xFF3B695E)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFD1E8E2)
val LightOnPrimaryContainer = Color(0xFF0B2E27)

val LightSecondary = Color(0xFFD1E8E2)
val LightOnSecondary = Color(0xFF0B2E27)
val LightSecondaryContainer = Color(0xFFD1E8E2)
val LightOnSecondaryContainer = Color(0xFF0B2E27)

val LightTertiary = Color(0xFF3B695E)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFD1E8E2)
val LightOnTertiaryContainer = Color(0xFF0B2E27)

val LightBackground = Color(0xFFF5F3EE)
val LightOnBackground = Color(0xFF1F2421)
val LightSurface = Color(0xFFFDFBF7)
val LightOnSurface = Color(0xFF1F2421)
val LightSurfaceVariant = Color(0xFFE7E4DC)
val LightOnSurfaceVariant = Color(0xFF4B5450)
val LightOutline = Color(0xFFB9C0BB)
val LightOutlineVariant = Color(0xFFDCE0DA)

val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFF9DEDC)
val LightOnErrorContainer = Color(0xFF410E0B)

// ---- Dark (手動依明暗對比調整,color.md 僅提供 Light 值) ----
val DarkPrimary = Color(0xFF9FCBBE)
val DarkOnPrimary = Color(0xFF0B2E27)
val DarkPrimaryContainer = Color(0xFF23473D)
val DarkOnPrimaryContainer = Color(0xFFB9E4D6)

val DarkSecondary = Color(0xFF9FCBBE)
val DarkOnSecondary = Color(0xFF0B2E27)
val DarkSecondaryContainer = Color(0xFF23473D)
val DarkOnSecondaryContainer = Color(0xFFB9E4D6)

val DarkTertiary = Color(0xFF9FCBBE)
val DarkOnTertiary = Color(0xFF0B2E27)
val DarkTertiaryContainer = Color(0xFF23473D)
val DarkOnTertiaryContainer = Color(0xFFB9E4D6)

val DarkBackground = Color(0xFF14181A)
val DarkOnBackground = Color(0xFFE4E6E2)
val DarkSurface = Color(0xFF1C2124)
val DarkOnSurface = Color(0xFFE4E6E2)
val DarkSurfaceVariant = Color(0xFF2C3330)
val DarkOnSurfaceVariant = Color(0xFFAAB2AC)
val DarkOutline = Color(0xFF4A5450)
val DarkOutlineVariant = Color(0xFF2B3330)

val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF601410)
val DarkErrorContainer = Color(0xFF601410)
val DarkOnErrorContainer = Color(0xFFFFB4AB)
```

- [x] **Step 4: Rewrite ExtendedColors.kt**

Replace the entire contents of `app/src/main/java/com/example/finmaze/ui/theme/ExtendedColors.kt` with:

```kotlin
package com.example.finmaze.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class FinMazeExtendedColors(
    val partLockedBg: Color,
    val partLockedFg: Color,
    val partTargetBg: Color,
    val partTargetFg: Color,
    val partCompletedBg: Color,
    val partCompletedFg: Color,
    val successBg: Color,
    val successFg: Color,
    val warningBg: Color,
    val warningFg: Color,
    val infoBg: Color,
    val infoFg: Color,
)

val LightExtendedColors = FinMazeExtendedColors(
    partLockedBg = Color(0xFFE7E4DC), partLockedFg = Color(0xFF5B6460),
    partTargetBg = Color(0xFFFCEFC9), partTargetFg = Color(0xFF5A3D02),
    partCompletedBg = Color(0xFFD1E8E2), partCompletedFg = Color(0xFF0B2E27),
    successBg = Color(0xFF2E7D32), successFg = Color(0xFFFFFFFF),
    warningBg = Color(0xFFE6A23C), warningFg = Color(0xFF2B1C00),
    infoBg = Color(0xFF1976D2), infoFg = Color(0xFFFFFFFF),
)

val DarkExtendedColors = FinMazeExtendedColors(
    partLockedBg = Color(0xFF2C3330), partLockedFg = Color(0xFF9FB0AC),
    partTargetBg = Color(0xFF402D06), partTargetFg = Color(0xFFFFE1A6),
    partCompletedBg = Color(0xFF23473D), partCompletedFg = Color(0xFFB9E4D6),
    successBg = Color(0xFF1B5E20), successFg = Color(0xFFCDF2DD),
    warningBg = Color(0xFF8A5B00), warningFg = Color(0xFFFFE1A6),
    infoBg = Color(0xFF0D47A1), infoFg = Color(0xFFD8E8FB),
)

val LocalFinMazeExtendedColors = staticCompositionLocalOf { LightExtendedColors }
```

- [x] **Step 5: Update Theme.kt colorScheme wiring**

In `app/src/main/java/com/example/finmaze/ui/theme/Theme.kt`, no structural changes are needed — `LightColorScheme`/`DarkColorScheme` reference the same top-level val names, which now resolve to the new colors. Confirm the file still compiles as-is (no edit required if names are unchanged).

- [x] **Step 6: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.ui.theme.ColorTest"`
Expected: PASS.

- [x] **Step 7: Commit**

```bash
git add app/src/main/java/com/example/finmaze/ui/theme/Color.kt app/src/main/java/com/example/finmaze/ui/theme/ExtendedColors.kt app/src/test/java/com/example/finmaze/ui/theme/ColorTest.kt
git commit -m "feat: apply color.md palette, replace risk tokens with part status tokens"
```

---

## Task 3: UserProfile + EducationLevel domain model

**Files:**
- Modify: `app/src/main/java/com/example/finmaze/domain/model/UserProfile.kt`
- Test: `app/src/test/java/com/example/finmaze/domain/model/UserProfileTest.kt`

**Interfaces:**
- Produces: `EducationLevel` enum (`MIDDLE_SCHOOL`, `HIGH_SCHOOL`, `COLLEGE`, `GRADUATE`) with `label: String`; `UserProfile(age: Int, occupation: String, education: EducationLevel)`. Consumed by Task 10 (`SessionState`), Task 12 (prompt builders), Task 15 (`HomeScreen`).

- [x] **Step 1: Write the failing test**

Create `app/src/test/java/com/example/finmaze/domain/model/UserProfileTest.kt`:

```kotlin
package com.example.finmaze.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class UserProfileTest {

    @Test
    fun `EducationLevel exposes the four SPEC options with labels`() {
        assertEquals(
            listOf("國中(含以下)", "高中職", "專科/大學", "碩士(含以上)"),
            EducationLevel.entries.map { it.label }
        )
    }

    @Test
    fun `UserProfile stores age, occupation and education`() {
        val profile = UserProfile(age = 20, occupation = "學生", education = EducationLevel.COLLEGE)
        assertEquals(20, profile.age)
        assertEquals("學生", profile.occupation)
        assertEquals(EducationLevel.COLLEGE, profile.education)
    }
}
```

- [x] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.model.UserProfileTest"`
Expected: FAIL — `AgeGroup`/`FinanceLevel`-based `UserProfile` doesn't have `age`/`occupation`/`education`, `EducationLevel` doesn't exist.

- [x] **Step 3: Rewrite UserProfile.kt**

Replace the entire contents of `app/src/main/java/com/example/finmaze/domain/model/UserProfile.kt` with:

```kotlin
package com.example.finmaze.domain.model

enum class EducationLevel(val label: String) {
    MIDDLE_SCHOOL("國中(含以下)"),
    HIGH_SCHOOL("高中職"),
    COLLEGE("專科/大學"),
    GRADUATE("碩士(含以上)"),
}

data class UserProfile(
    val age: Int,
    val occupation: String,
    val education: EducationLevel,
)
```

- [x] **Step 4: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.model.UserProfileTest"`
Expected: PASS (unrelated files referencing the old `AgeGroup`/`FinanceLevel` shape will fail to compile — that's expected and fixed by later tasks; this task's own test target passes in isolation once the module recompiles clean at the end of Task 14).

- [x] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/finmaze/domain/model/UserProfile.kt app/src/test/java/com/example/finmaze/domain/model/UserProfileTest.kt
git commit -m "feat: replace AgeGroup/FinanceLevel with age/occupation/EducationLevel profile"
```

---

## Task 4: PartStatus enum

**Files:**
- Create: `app/src/main/java/com/example/finmaze/domain/model/PartStatus.kt`
- Test: `app/src/test/java/com/example/finmaze/domain/model/PartStatusTest.kt`

**Interfaces:**
- Produces: `enum class PartStatus { LOCKED, TARGET, COMPLETED }`. Consumed by Task 5 (`MissionPart` is separate but status lives alongside it in state), Task 10 (`SessionState`), Task 17 (`PartMarkerRenderer`/`MapScreen`).

- [x] **Step 1: Write the failing test**

Create `app/src/test/java/com/example/finmaze/domain/model/PartStatusTest.kt`:

```kotlin
package com.example.finmaze.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PartStatusTest {

    @Test
    fun `PartStatus has exactly LOCKED, TARGET, COMPLETED in that order`() {
        assertEquals(listOf(PartStatus.LOCKED, PartStatus.TARGET, PartStatus.COMPLETED), PartStatus.entries)
    }
}
```

- [x] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.model.PartStatusTest"`
Expected: FAIL — `PartStatus` is unresolved.

- [x] **Step 3: Create PartStatus.kt**

```kotlin
package com.example.finmaze.domain.model

enum class PartStatus {
    LOCKED,
    TARGET,
    COMPLETED,
}
```

- [x] **Step 4: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.model.PartStatusTest"`
Expected: PASS.

- [x] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/finmaze/domain/model/PartStatus.kt app/src/test/java/com/example/finmaze/domain/model/PartStatusTest.kt
git commit -m "feat: add PartStatus (LOCKED/TARGET/COMPLETED) replacing NodeStatus"
```

---

## Task 5: MissionPart + PartOption models

**Files:**
- Create: `app/src/main/java/com/example/finmaze/domain/model/MissionPart.kt`
- Create: `app/src/main/java/com/example/finmaze/domain/model/PartOption.kt`
- Test: `app/src/test/java/com/example/finmaze/domain/model/MissionPartTest.kt`

**Interfaces:**
- Produces: `data class PartOption(val id: String, val text: String)`; `data class MissionPart(val id: String, val order: Int, val latitude: Double, val longitude: Double, val locationLabel: String, val titleAsset: String, val videoAsset: String, val quaAsset: String, val introLine: String, val questionId: String)`. Consumed by Task 9 (`MissionPartRepository`), Task 10 (`SessionState`), Task 17/19/21 (screens).

- [x] **Step 1: Write the failing test**

Create `app/src/test/java/com/example/finmaze/domain/model/MissionPartTest.kt`:

```kotlin
package com.example.finmaze.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MissionPartTest {

    @Test
    fun `PartOption is a plain id-text holder`() {
        val option = PartOption(id = "A", text = "先支付保证金,反正之后会退。")
        assertEquals("A", option.id)
        assertEquals("先支付保证金,反正之后会退。", option.text)
    }

    @Test
    fun `MissionPart is a plain data holder with all SPEC section 4_1 fields`() {
        val part = MissionPart(
            id = "part1",
            order = 1,
            latitude = 24.1788411,
            longitude = 120.6466322,
            locationLabel = "逢甲大學大門口",
            titleAsset = "part1_title",
            videoAsset = "part1_video",
            quaAsset = "part1_qua",
            introLine = "第一次找工作时,薪水固然重要,但更重要的是保护自己的个人信息。",
            questionId = "part1",
        )
        assertEquals(1, part.order)
        assertEquals("逢甲大學大門口", part.locationLabel)
        assertEquals("part1_qua", part.quaAsset)
    }
}
```

- [x] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.model.MissionPartTest"`
Expected: FAIL — `MissionPart`/`PartOption` unresolved.

- [x] **Step 3: Create PartOption.kt**

```kotlin
package com.example.finmaze.domain.model

data class PartOption(
    val id: String,
    val text: String,
)
```

- [x] **Step 4: Create MissionPart.kt**

```kotlin
package com.example.finmaze.domain.model

data class MissionPart(
    val id: String,
    val order: Int,
    val latitude: Double,
    val longitude: Double,
    val locationLabel: String,
    val titleAsset: String,
    val videoAsset: String,
    val quaAsset: String,
    val introLine: String,
    val questionId: String,
)
```

- [x] **Step 5: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.model.MissionPartTest"`
Expected: PASS.

- [x] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/finmaze/domain/model/MissionPart.kt app/src/main/java/com/example/finmaze/domain/model/PartOption.kt app/src/test/java/com/example/finmaze/domain/model/MissionPartTest.kt
git commit -m "feat: add MissionPart/PartOption models replacing MissionNode"
```

---

## Task 6: ConceptLesson, PersonalityReport, LevelMeta models

**Files:**
- Create: `app/src/main/java/com/example/finmaze/domain/model/ConceptLesson.kt`
- Create: `app/src/main/java/com/example/finmaze/domain/model/PersonalityReport.kt`
- Create: `app/src/main/java/com/example/finmaze/domain/model/LevelMeta.kt`
- Test: `app/src/test/java/com/example/finmaze/domain/model/ConceptLessonTest.kt`
- Test: `app/src/test/java/com/example/finmaze/domain/model/LevelMetaTest.kt`

**Interfaces:**
- Produces: `data class ConceptLesson(val partId: String, val explanation: String, val advice: String)`; `data class PersonalityReport(val personality: String, val knowledgeAdvice: String)`; `data class LevelMeta(val levelId: String, val title: String, val difficulty: Int, val questionCount: Int, val unlocked: Boolean)`. Consumed by Task 10 (`SessionState`), Task 8 (`LevelRepository`), Task 12/13 (`FinMazeAiService`), Task 16/20/22 (screens).

- [x] **Step 1: Write the failing tests**

Create `app/src/test/java/com/example/finmaze/domain/model/ConceptLessonTest.kt`:

```kotlin
package com.example.finmaze.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ConceptLessonTest {

    @Test
    fun `ConceptLesson has no risk level field, only partId, explanation and advice`() {
        val lesson = ConceptLesson(partId = "part1", explanation = "解释文字", advice = "学习建议文字")
        assertEquals("part1", lesson.partId)
        assertEquals("解释文字", lesson.explanation)
        assertEquals("学习建议文字", lesson.advice)
    }

    @Test
    fun `PersonalityReport stores personality and knowledgeAdvice`() {
        val report = PersonalityReport(personality = "你是守护者", knowledgeAdvice = "持续查证")
        assertEquals("你是守护者", report.personality)
        assertEquals("持续查证", report.knowledgeAdvice)
    }
}
```

Create `app/src/test/java/com/example/finmaze/domain/model/LevelMetaTest.kt`:

```kotlin
package com.example.finmaze.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LevelMetaTest {

    @Test
    fun `LevelMeta is a plain data holder`() {
        val meta = LevelMeta(levelId = "level1", title = "大學生活系列之一：初入社會", difficulty = 1, questionCount = 3, unlocked = true)
        assertEquals("大學生活系列之一：初入社會", meta.title)
        assertEquals(3, meta.questionCount)
    }

    @Test
    fun `locked levels expose unlocked false`() {
        val meta = LevelMeta(levelId = "level2", title = "投資的第一桶金", difficulty = 2, questionCount = 4, unlocked = false)
        assertFalse(meta.unlocked)
    }
}
```

- [x] **Step 2: Run tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.model.ConceptLessonTest" --tests "com.example.finmaze.domain.model.LevelMetaTest"`
Expected: FAIL — none of the three classes exist yet.

- [x] **Step 3: Create ConceptLesson.kt**

```kotlin
package com.example.finmaze.domain.model

data class ConceptLesson(
    val partId: String,
    val explanation: String,
    val advice: String,
)
```

- [x] **Step 4: Create PersonalityReport.kt**

```kotlin
package com.example.finmaze.domain.model

data class PersonalityReport(
    val personality: String,
    val knowledgeAdvice: String,
)
```

- [x] **Step 5: Create LevelMeta.kt**

```kotlin
package com.example.finmaze.domain.model

data class LevelMeta(
    val levelId: String,
    val title: String,
    val difficulty: Int,
    val questionCount: Int,
    val unlocked: Boolean,
)
```

- [x] **Step 6: Run tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.model.ConceptLessonTest" --tests "com.example.finmaze.domain.model.LevelMetaTest"`
Expected: PASS.

- [x] **Step 7: Commit**

```bash
git add app/src/main/java/com/example/finmaze/domain/model/ConceptLesson.kt app/src/main/java/com/example/finmaze/domain/model/PersonalityReport.kt app/src/main/java/com/example/finmaze/domain/model/LevelMeta.kt app/src/test/java/com/example/finmaze/domain/model/ConceptLessonTest.kt app/src/test/java/com/example/finmaze/domain/model/LevelMetaTest.kt
git commit -m "feat: add ConceptLesson/PersonalityReport/LevelMeta models"
```

---

## Task 7: QuestionContent (part1/2/3 options + fallback lessons)

**Files:**
- Create: `app/src/main/java/com/example/finmaze/domain/QuestionContent.kt`
- Test: `app/src/test/java/com/example/finmaze/domain/QuestionContentTest.kt`

**Interfaces:**
- Consumes: `PartOption` (Task 5).
- Produces: `data class FallbackLesson(val explanation: String, val advice: String)`; `data class QuestionEntry(val questionId: String, val scenarioLabel: String, val options: List<PartOption>, val fallback: Map<String, FallbackLesson>)`; `object QuestionContent { val byQuestionId: Map<String, QuestionEntry> }`. Consumed by Task 9 (`MissionPartRepository` links `questionId`), Task 12/13 (prompt builders read `scenarioLabel`/option text/fallback), Task 20 (`QuestionScreen` renders `options`).

- [x] **Step 1: Write the failing test**

Create `app/src/test/java/com/example/finmaze/domain/QuestionContentTest.kt`:

```kotlin
package com.example.finmaze.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionContentTest {

    @Test
    fun `has exactly part1, part2 and part3 entries`() {
        assertEquals(setOf("part1", "part2", "part3"), QuestionContent.byQuestionId.keys)
    }

    @Test
    fun `every entry has exactly options A, B and C`() {
        QuestionContent.byQuestionId.values.forEach { entry ->
            assertEquals(listOf("A", "B", "C"), entry.options.map { it.id })
        }
    }

    @Test
    fun `every option has a fallback lesson for AI failure`() {
        QuestionContent.byQuestionId.values.forEach { entry ->
            entry.options.forEach { option ->
                assertTrue(
                    "missing fallback for ${entry.questionId}/${option.id}",
                    entry.fallback.containsKey(option.id)
                )
                val fallback = entry.fallback.getValue(option.id)
                assertTrue(fallback.explanation.isNotBlank())
                assertTrue(fallback.advice.isNotBlank())
            }
        }
    }

    @Test
    fun `part1 option A is the impulsive pay-deposit choice`() {
        val part1 = QuestionContent.byQuestionId.getValue("part1")
        assertEquals("先支付保证金,反正之后会退。", part1.options.first { it.id == "A" }.text)
    }
}
```

- [x] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.QuestionContentTest"`
Expected: FAIL — `QuestionContent` unresolved.

- [x] **Step 3: Create QuestionContent.kt**

```kotlin
package com.example.finmaze.domain

import com.example.finmaze.domain.model.PartOption

data class FallbackLesson(
    val explanation: String,
    val advice: String,
)

data class QuestionEntry(
    val questionId: String,
    val scenarioLabel: String,
    val options: List<PartOption>,
    val fallback: Map<String, FallbackLesson>,
)

/**
 * 3 個固定情境的完整內容(取代 SPEC §6,內容來自 level.md 的打工/投資/手機分期三階段故事)。
 * 劇情本身已內嵌於 part*_qua.png,這裡只保留選項文字與 AI 失敗時的兜底文案。
 */
object QuestionContent {

    private val part1 = QuestionEntry(
        questionId = "part1",
        scenarioLabel = "校园兼职招聘,对方要求先付保证金才能上工",
        options = listOf(
            PartOption("A", "先支付保证金,反正之后会退。"),
            PartOption("B", "向对方询问是否能从第一个月薪水直接扣除保证金。"),
            PartOption("C", "暂停应征,搜索公司信息与评价,再决定是否加入。"),
        ),
        fallback = mapOf(
            "A" to FallbackLesson(
                explanation = "正规雇主不会要求员工预先支付保证金才能上工,这是「预收费诈骗」的典型话术,钱一旦转出多半无法追回。",
                advice = "任何要求「先付款才能开始工作」的兼职邀约,都要先查证公司是否真实存在。",
            ),
            "B" to FallbackLesson(
                explanation = "主动询问能否从薪水扣除保证金,说明你有警觉,但对方若仍坚持「必须先付」,就已经是危险信号,光靠询问无法排除诈骗风险。",
                advice = "遇到不合理的预付要求,应直接查证公司背景,而不只是讨价还价。",
            ),
            "C" to FallbackLesson(
                explanation = "暂停应征、主动查证公司信息与评价,是面对可疑兼职邀约最正确的做法,能有效避开预收费诈骗。",
                advice = "求职时保持「不预付、先查证」的习惯,是保护自己最基本的方式。",
            ),
        ),
    )

    private val part2 = QuestionEntry(
        questionId = "part2",
        scenarioLabel = "室友邀请加入LINE投资群,「老师」要求先转账才能获得VIP名额",
        options = listOf(
            PartOption("A", "先投入5,000元,试试看效果。"),
            PartOption("B", "询问老师更多信息,再决定是否投入。"),
            PartOption("C", "先查询这间公司是否合法,以及是否有投资警示信息。"),
        ),
        fallback = mapOf(
            "A" to FallbackLesson(
                explanation = "「今天有VIP名额」「今晚12点截止」是典型的限时催促话术,搭配群组里营造出的高获利假象,很可能是投资诈骗或资金盘。",
                advice = "任何「稳赚不赔」又要求限时决定的投资邀约,都应高度怀疑。",
            ),
            "B" to FallbackLesson(
                explanation = "多问细节比直接转账好,但对方若持续用话术营造紧迫感、无法出示合法金融牌照,仅凭询问仍难以判断真伪。",
                advice = "遇到高获利邀约,应主动查询官方金融监理机关的警示名单,而不是只听对方说明。",
            ),
            "C" to FallbackLesson(
                explanation = "查证该平台是否合法、是否列在投资警示名单,是辨识投资诈骗最正确的做法,能避免被话术牵着走。",
                advice = "保持「天下没有稳赚不赔的投资」的警觉心。",
            ),
        ),
    )

    private val part3 = QuestionEntry(
        questionId = "part3",
        scenarioLabel = "手机门市学生分期方案,店员催促当天办理",
        options = listOf(
            PartOption("A", "趁优惠还在,今天直接申办分期。"),
            PartOption("B", "请店员详细说明总付款金额、分期期数与利息,再决定是否购买。"),
            PartOption("C", "回家重新规划自己的预算,考虑是否真的需要最新款,或等待其他方案。"),
        ),
        fallback = mapOf(
            "A" to FallbackLesson(
                explanation = "「今天是最后一天」「现在办最划算」是常见的限时促销话术,容易让人忽略分期背后的总利息与长期负担,仓促决定容易超出预算。",
                advice = "任何分期方案都应先看清总费用,再决定是否申办。",
            ),
            "B" to FallbackLesson(
                explanation = "询问总金额与利息是理性消费的第一步,但如果没有实际比较预算与其他方案,仍可能因为「问完就想买」而超支。",
                advice = "拿到完整费率说明后,先跟自己的预算比对,而不是当场决定。",
            ),
            "C" to FallbackLesson(
                explanation = "回家重新规划预算、评估是否真的需要,是避免冲动消费与过度负债最稳妥的做法。",
                advice = "消费前问自己「这是需要还是想要」,能有效避免非必要的分期负担。",
            ),
        ),
    )

    val byQuestionId: Map<String, QuestionEntry> = listOf(part1, part2, part3).associateBy { it.questionId }
}
```

- [x] **Step 4: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.QuestionContentTest"`
Expected: PASS.

- [x] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/finmaze/domain/QuestionContent.kt app/src/test/java/com/example/finmaze/domain/QuestionContentTest.kt
git commit -m "feat: add QuestionContent with level.md job/investment/phone storyline"
```

---

## Task 8: LevelRepository

**Files:**
- Create: `app/src/main/java/com/example/finmaze/domain/LevelRepository.kt`
- Test: `app/src/test/java/com/example/finmaze/domain/LevelRepositoryTest.kt`

**Interfaces:**
- Consumes: `LevelMeta` (Task 6).
- Produces: `object LevelRepository { fun defaultLevels(): List<LevelMeta> }`. Consumed by Task 16 (`LevelListScreen`).

- [x] **Step 1: Write the failing test**

Create `app/src/test/java/com/example/finmaze/domain/LevelRepositoryTest.kt`:

```kotlin
package com.example.finmaze.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelRepositoryTest {

    @Test
    fun `returns 3 levels, only the first unlocked`() {
        val levels = LevelRepository.defaultLevels()
        assertEquals(3, levels.size)
        assertTrue(levels[0].unlocked)
        assertFalse(levels[1].unlocked)
        assertFalse(levels[2].unlocked)
    }

    @Test
    fun `first level is the 3-part 初入社會 chapter`() {
        val first = LevelRepository.defaultLevels().first()
        assertEquals("level1", first.levelId)
        assertEquals("大學生活系列之一：初入社會", first.title)
        assertEquals(3, first.questionCount)
    }
}
```

- [x] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.LevelRepositoryTest"`
Expected: FAIL — `LevelRepository` unresolved.

- [x] **Step 3: Create LevelRepository.kt**

```kotlin
package com.example.finmaze.domain

import com.example.finmaze.domain.model.LevelMeta

/**
 * 關卡列表資料(SPEC §4.3)。僅第一關「大學生活系列之一：初入社會」可進入;
 * 其餘為自由設計之占位資料,不可進入(SPEC §13 Non-Goals)。
 */
object LevelRepository {
    fun defaultLevels(): List<LevelMeta> = listOf(
        LevelMeta(
            levelId = "level1",
            title = "大學生活系列之一：初入社會",
            difficulty = 1,
            questionCount = 3,
            unlocked = true,
        ),
        LevelMeta(
            levelId = "level2",
            title = "投資的第一桶金",
            difficulty = 2,
            questionCount = 4,
            unlocked = false,
        ),
        LevelMeta(
            levelId = "level3",
            title = "租屋不踩雷",
            difficulty = 3,
            questionCount = 5,
            unlocked = false,
        ),
    )
}
```

- [x] **Step 4: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.LevelRepositoryTest"`
Expected: PASS.

- [x] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/finmaze/domain/LevelRepository.kt app/src/test/java/com/example/finmaze/domain/LevelRepositoryTest.kt
git commit -m "feat: add LevelRepository with level list placeholder data"
```

---

## Task 9: MissionPartRepository

**Files:**
- Create: `app/src/main/java/com/example/finmaze/domain/MissionPartRepository.kt`
- Test: `app/src/test/java/com/example/finmaze/domain/MissionPartRepositoryTest.kt`

**Interfaces:**
- Consumes: `MissionPart` (Task 5), `QuestionContent.byQuestionId` (Task 7).
- Produces: `object MissionPartRepository { fun defaultParts(): List<MissionPart> }`. Consumed by Task 10 (`SessionState.defaultPartStates`), Task 17 (`MapScreen`), Task 19/21 (AR nav / mission screens).

- [x] **Step 1: Write the failing test**

Create `app/src/test/java/com/example/finmaze/domain/MissionPartRepositoryTest.kt`:

```kotlin
package com.example.finmaze.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MissionPartRepositoryTest {

    @Test
    fun `returns 3 parts ordered 1 to 3, each linked to a real QuestionContent entry`() {
        val parts = MissionPartRepository.defaultParts()
        assertEquals(3, parts.size)
        assertEquals(listOf(1, 2, 3), parts.map { it.order })
        parts.forEach { part ->
            assertTrue(
                "part ${part.id} references an unknown questionId",
                QuestionContent.byQuestionId.containsKey(part.questionId)
            )
        }
    }

    @Test
    fun `part1 is the campus front-gate job scam location`() {
        val part1 = MissionPartRepository.defaultParts().first()
        assertEquals("part1", part1.id)
        assertEquals("逢甲大學大門口", part1.locationLabel)
        assertEquals(24.1788411, part1.latitude, 0.0000001)
        assertEquals(120.6466322, part1.longitude, 0.0000001)
        assertEquals("part1_title", part1.titleAsset)
        assertEquals("part1_video", part1.videoAsset)
        assertEquals("part1_qua", part1.quaAsset)
    }

    @Test
    fun `part2 and part3 use the college of business and Renyan building coordinates`() {
        val parts = MissionPartRepository.defaultParts()
        val part2 = parts[1]
        val part3 = parts[2]
        assertEquals("逢甲大學商學院", part2.locationLabel)
        assertEquals("逢甲大學人言大樓正門口", part3.locationLabel)
    }
}
```

- [x] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.MissionPartRepositoryTest"`
Expected: FAIL — `MissionPartRepository` unresolved.

- [x] **Step 3: Create MissionPartRepository.kt**

```kotlin
package com.example.finmaze.domain

import com.example.finmaze.domain.model.MissionPart

/**
 * 逢甲大學 3 個地點的座標(SPEC §4.2,依現場覆核後的實測值)。
 */
object MissionPartRepository {
    fun defaultParts(): List<MissionPart> = listOf(
        MissionPart(
            id = "part1",
            order = 1,
            latitude = 24.1788411,
            longitude = 120.6466322,
            locationLabel = "逢甲大學大門口",
            titleAsset = "part1_title",
            videoAsset = "part1_video",
            quaAsset = "part1_qua",
            introLine = "第一次找工作时,薪水固然重要,但更重要的是保护自己的个人信息。",
            questionId = "part1",
        ),
        MissionPart(
            id = "part2",
            order = 2,
            latitude = 24.1783581,
            longitude = 120.6494951,
            locationLabel = "逢甲大學商學院",
            titleAsset = "part2_title",
            videoAsset = "part2_video",
            quaAsset = "part2_qua",
            introLine = "每一次投资决策,都反映了你面对风险的方式。",
            questionId = "part2",
        ),
        MissionPart(
            id = "part3",
            order = 3,
            latitude = 24.1797159,
            longitude = 120.6485496,
            locationLabel = "逢甲大學人言大樓正門口",
            titleAsset = "part3_title",
            videoAsset = "part3_video",
            quaAsset = "part3_qua",
            introLine = "真正的理性消费,不只是买得起,而是买得安心。",
            questionId = "part3",
        ),
    )
}
```

- [x] **Step 4: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.MissionPartRepositoryTest"`
Expected: PASS.

- [x] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/finmaze/domain/MissionPartRepository.kt app/src/test/java/com/example/finmaze/domain/MissionPartRepositoryTest.kt
git commit -m "feat: add MissionPartRepository with the 3 Fengchia University coordinates"
```

---

## Task 10: SessionState + SessionViewModel rewrite

**Files:**
- Modify: `app/src/main/java/com/example/finmaze/state/SessionState.kt`
- Modify: `app/src/main/java/com/example/finmaze/state/SessionViewModel.kt`
- Test: `app/src/test/java/com/example/finmaze/state/SessionViewModelTest.kt` (replace entire contents)

**Interfaces:**
- Consumes: `MissionPart`/`PartStatus` (Tasks 4,5), `MissionPartRepository.defaultParts()` (Task 9), `UserProfile` (Task 3), `ConceptLesson`/`PersonalityReport` (Task 6).
- Produces: `data class MissionPartState(val part: MissionPart, val status: PartStatus)`; `data class SessionState(val profile: UserProfile? = null, val currentLevelId: String? = null, val parts: List<MissionPartState> = defaultPartStates(), val decisions: Map<String, String> = emptyMap(), val lessons: Map<String, ConceptLesson> = emptyMap(), val currentPartId: String? = null, val personality: PersonalityReport? = null)`; `fun defaultPartStates(): List<MissionPartState>`; `SessionViewModel` with `state: StateFlow<SessionState>`, `setProfile(profile: UserProfile)`, `enterLevel(levelId: String)`, `selectOption(partId: String, optionId: String)`, `completePart(partId: String, lesson: ConceptLesson)`, `setPersonality(report: PersonalityReport)`, `reset()`. Consumed by every screen task (15-23).

- [x] **Step 1: Write the failing test**

Replace the entire contents of `app/src/test/java/com/example/finmaze/state/SessionViewModelTest.kt` with:

```kotlin
package com.example.finmaze.state

import com.example.finmaze.domain.model.ConceptLesson
import com.example.finmaze.domain.model.EducationLevel
import com.example.finmaze.domain.model.PartStatus
import com.example.finmaze.domain.model.PersonalityReport
import com.example.finmaze.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionViewModelTest {

    @Test
    fun `initial state has part1 as TARGET and the rest LOCKED`() {
        val vm = SessionViewModel()
        val parts = vm.state.value.parts
        assertEquals(PartStatus.TARGET, parts[0].status)
        assertEquals(PartStatus.LOCKED, parts[1].status)
        assertEquals(PartStatus.LOCKED, parts[2].status)
    }

    @Test
    fun `setProfile stores the profile`() {
        val vm = SessionViewModel()
        val profile = UserProfile(age = 20, occupation = "學生", education = EducationLevel.COLLEGE)
        vm.setProfile(profile)
        assertEquals(profile, vm.state.value.profile)
    }

    @Test
    fun `enterLevel stores the current level id`() {
        val vm = SessionViewModel()
        vm.enterLevel("level1")
        assertEquals("level1", vm.state.value.currentLevelId)
    }

    @Test
    fun `selectOption records the decision and current part`() {
        val vm = SessionViewModel()
        val partId = vm.state.value.parts[0].part.id
        vm.selectOption(partId, "C")
        assertEquals("C", vm.state.value.decisions[partId])
        assertEquals(partId, vm.state.value.currentPartId)
    }

    @Test
    fun `completePart marks the part completed, unlocks the next one and stores the lesson`() {
        val vm = SessionViewModel()
        val partId = vm.state.value.parts[0].part.id
        val lesson = ConceptLesson(partId = partId, explanation = "做得好", advice = "保持警觉")

        vm.completePart(partId, lesson)

        val state = vm.state.value
        assertEquals(PartStatus.COMPLETED, state.parts[0].status)
        assertEquals(PartStatus.TARGET, state.parts[1].status)
        assertEquals(lesson, state.lessons[partId])
    }

    @Test
    fun `setPersonality stores the personality report`() {
        val vm = SessionViewModel()
        val report = PersonalityReport(personality = "守护者", knowledgeAdvice = "持续查证")
        vm.setPersonality(report)
        assertEquals(report, vm.state.value.personality)
    }

    @Test
    fun `reset restores the initial state`() {
        val vm = SessionViewModel()
        val partId = vm.state.value.parts[0].part.id
        vm.setProfile(UserProfile(age = 25, occupation = "上班族", education = EducationLevel.GRADUATE))
        vm.enterLevel("level1")
        vm.selectOption(partId, "A")
        vm.completePart(partId, ConceptLesson(partId, "e", "a"))
        vm.setPersonality(PersonalityReport("p", "k"))

        vm.reset()

        val state = vm.state.value
        assertNull(state.profile)
        assertNull(state.currentLevelId)
        assertNull(state.personality)
        assertEquals(PartStatus.TARGET, state.parts[0].status)
        assertEquals(PartStatus.LOCKED, state.parts[1].status)
        assertEquals(emptyMap<String, String>(), state.decisions)
        assertEquals(emptyMap<String, ConceptLesson>(), state.lessons)
    }
}
```

- [x] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.state.SessionViewModelTest"`
Expected: FAIL — old `SessionState`/`SessionViewModel` still reference `NodeStatus`/`RiskExplanation`, no `enterLevel`/`completePart`/`setPersonality`.

- [x] **Step 3: Rewrite SessionState.kt**

Replace the entire contents of `app/src/main/java/com/example/finmaze/state/SessionState.kt` with:

```kotlin
package com.example.finmaze.state

import com.example.finmaze.domain.MissionPartRepository
import com.example.finmaze.domain.model.ConceptLesson
import com.example.finmaze.domain.model.MissionPart
import com.example.finmaze.domain.model.PartStatus
import com.example.finmaze.domain.model.PersonalityReport
import com.example.finmaze.domain.model.UserProfile

data class MissionPartState(
    val part: MissionPart,
    val status: PartStatus,
)

data class SessionState(
    val profile: UserProfile? = null,
    val currentLevelId: String? = null,
    val parts: List<MissionPartState> = defaultPartStates(),
    val decisions: Map<String, String> = emptyMap(),
    val lessons: Map<String, ConceptLesson> = emptyMap(),
    val currentPartId: String? = null,
    val personality: PersonalityReport? = null,
)

fun defaultPartStates(): List<MissionPartState> =
    MissionPartRepository.defaultParts().mapIndexed { index, part ->
        MissionPartState(part = part, status = if (index == 0) PartStatus.TARGET else PartStatus.LOCKED)
    }
```

- [x] **Step 4: Rewrite SessionViewModel.kt**

Replace the entire contents of `app/src/main/java/com/example/finmaze/state/SessionViewModel.kt` with:

```kotlin
package com.example.finmaze.state

import androidx.lifecycle.ViewModel
import com.example.finmaze.domain.model.ConceptLesson
import com.example.finmaze.domain.model.PartStatus
import com.example.finmaze.domain.model.PersonalityReport
import com.example.finmaze.domain.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SessionViewModel : ViewModel() {

    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    fun setProfile(profile: UserProfile) {
        _state.update { it.copy(profile = profile) }
    }

    fun enterLevel(levelId: String) {
        _state.update { it.copy(currentLevelId = levelId) }
    }

    fun selectOption(partId: String, optionId: String) {
        _state.update { current ->
            current.copy(
                decisions = current.decisions + (partId to optionId),
                currentPartId = partId,
            )
        }
    }

    fun completePart(partId: String, lesson: ConceptLesson) {
        _state.update { current ->
            val completedIndex = current.parts.indexOfFirst { it.part.id == partId }
            val updatedParts = current.parts.mapIndexed { index, partState ->
                when {
                    index == completedIndex -> partState.copy(status = PartStatus.COMPLETED)
                    index == completedIndex + 1 && partState.status == PartStatus.LOCKED ->
                        partState.copy(status = PartStatus.TARGET)
                    else -> partState
                }
            }
            current.copy(
                parts = updatedParts,
                lessons = current.lessons + (partId to lesson),
            )
        }
    }

    fun setPersonality(report: PersonalityReport) {
        _state.update { it.copy(personality = report) }
    }

    fun reset() {
        _state.value = SessionState()
    }
}
```

- [x] **Step 5: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.state.SessionViewModelTest"`
Expected: PASS.

- [x] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/finmaze/state/SessionState.kt app/src/main/java/com/example/finmaze/state/SessionViewModel.kt app/src/test/java/com/example/finmaze/state/SessionViewModelTest.kt
git commit -m "feat: rewrite SessionState/SessionViewModel around MissionPart/PartStatus"
```

---

## Task 11: FinMazeDestinations rewrite

**Files:**
- Modify: `app/src/main/java/com/example/finmaze/navigation/FinMazeDestinations.kt`
- Test: `app/src/test/java/com/example/finmaze/navigation/FinMazeDestinationsTest.kt` (replace entire contents)

**Interfaces:**
- Produces: `HOME`, `LEVELS`, `MAP`, `ARNAV`, `MISSION`, `QUESTION`, `ANALYSIS` route constants; `arnavRoute(partId)`, `missionRoute(partId)`, `questionRoute(partId)` builders. Consumed by Task 23 (`FinMazeApp`) and every screen task that navigates.

- [x] **Step 1: Write the failing test**

Replace the entire contents of `app/src/test/java/com/example/finmaze/navigation/FinMazeDestinationsTest.kt` with:

```kotlin
package com.example.finmaze.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class FinMazeDestinationsTest {

    @Test
    fun `arnavRoute builds the SPEC arnav slash partId path`() {
        assertEquals("arnav/part2", FinMazeDestinations.arnavRoute("part2"))
    }

    @Test
    fun `missionRoute builds the SPEC mission slash partId path`() {
        assertEquals("mission/part3", FinMazeDestinations.missionRoute("part3"))
    }

    @Test
    fun `questionRoute builds the SPEC question slash partId path`() {
        assertEquals("question/part1", FinMazeDestinations.questionRoute("part1"))
    }

    @Test
    fun `static routes match SPEC section 3_2`() {
        assertEquals("home", FinMazeDestinations.HOME)
        assertEquals("levels", FinMazeDestinations.LEVELS)
        assertEquals("map", FinMazeDestinations.MAP)
        assertEquals("arnav/{partId}", FinMazeDestinations.ARNAV)
        assertEquals("mission/{partId}", FinMazeDestinations.MISSION)
        assertEquals("question/{partId}", FinMazeDestinations.QUESTION)
        assertEquals("analysis", FinMazeDestinations.ANALYSIS)
    }
}
```

- [x] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.navigation.FinMazeDestinationsTest"`
Expected: FAIL — old destinations object only has `HOME`/`MAP`/`SCENARIO`/`CARD`/`REPORT`/`BACKPACK`.

- [x] **Step 3: Rewrite FinMazeDestinations.kt**

Replace the entire contents of `app/src/main/java/com/example/finmaze/navigation/FinMazeDestinations.kt` with:

```kotlin
package com.example.finmaze.navigation

object FinMazeDestinations {
    const val HOME = "home"
    const val LEVELS = "levels"
    const val MAP = "map"
    const val ARNAV = "arnav/{partId}"
    const val MISSION = "mission/{partId}"
    const val QUESTION = "question/{partId}"
    const val ANALYSIS = "analysis"

    fun arnavRoute(partId: String) = "arnav/$partId"
    fun missionRoute(partId: String) = "mission/$partId"
    fun questionRoute(partId: String) = "question/$partId"
}
```

- [x] **Step 4: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.navigation.FinMazeDestinationsTest"`
Expected: PASS.

- [x] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/finmaze/navigation/FinMazeDestinations.kt app/src/test/java/com/example/finmaze/navigation/FinMazeDestinationsTest.kt
git commit -m "feat: rewrite navigation routes for levels/arnav/mission/question/analysis"
```

---

## Task 12: FinMazeAiService interface + prompt builders

**Files:**
- Create: `app/src/main/java/com/example/finmaze/domain/FinMazeAiService.kt`
- Create: `app/src/main/java/com/example/finmaze/domain/ConceptLessonPromptBuilder.kt`
- Create: `app/src/main/java/com/example/finmaze/domain/PersonalityPromptBuilder.kt`
- Test: `app/src/test/java/com/example/finmaze/domain/ConceptLessonPromptBuilderTest.kt`
- Test: `app/src/test/java/com/example/finmaze/domain/PersonalityPromptBuilderTest.kt`

**Interfaces:**
- Consumes: `ConceptLesson`, `PersonalityReport`, `UserProfile` (Tasks 3, 6).
- Produces: `data class AnswerRecord(val partId: String, val optionId: String)`; `interface FinMazeAiService { suspend fun explain(partId: String, optionId: String, profile: UserProfile): Result<ConceptLesson>; suspend fun analyze(answers: List<AnswerRecord>, profile: UserProfile): Result<PersonalityReport> }`; `object ConceptLessonPromptBuilder { const val SYSTEM_PROMPT; fun buildUserPrompt(scenarioLabel: String, optionText: String, profile: UserProfile): String }`; `data class AnswerSummary(val scenarioLabel: String, val optionText: String)`; `object PersonalityPromptBuilder { const val SYSTEM_PROMPT; fun buildUserPrompt(profile: UserProfile, answers: List<AnswerSummary>): String }`. Consumed by Task 14 (`BlueLmFinMazeAiService`).

- [x] **Step 1: Write the failing tests**

Create `app/src/test/java/com/example/finmaze/domain/ConceptLessonPromptBuilderTest.kt`:

```kotlin
package com.example.finmaze.domain

import com.example.finmaze.domain.model.EducationLevel
import com.example.finmaze.domain.model.UserProfile
import org.junit.Assert.assertTrue
import org.junit.Test

class ConceptLessonPromptBuilderTest {

    @Test
    fun `system prompt forbids investment advice and asks for a xuexi jianyi marker`() {
        assertTrue(ConceptLessonPromptBuilder.SYSTEM_PROMPT.contains("绝不提供任何投资建议"))
        assertTrue(ConceptLessonPromptBuilder.SYSTEM_PROMPT.contains("学习建议"))
    }

    @Test
    fun `user prompt embeds profile, scenario label, option text and the advice marker instruction`() {
        val profile = UserProfile(age = 20, occupation = "學生", education = EducationLevel.COLLEGE)
        val prompt = ConceptLessonPromptBuilder.buildUserPrompt(
            scenarioLabel = "校园兼职招聘,对方要求先付保证金才能上工",
            optionText = "先支付保证金,反正之后会退。",
            profile = profile,
        )

        assertTrue(prompt.contains("20"))
        assertTrue(prompt.contains("學生"))
        assertTrue(prompt.contains("專科/大學"))
        assertTrue(prompt.contains("校园兼职招聘,对方要求先付保证金才能上工"))
        assertTrue(prompt.contains("先支付保证金,反正之后会退。"))
        assertTrue(prompt.contains("学习建议:"))
    }
}
```

Create `app/src/test/java/com/example/finmaze/domain/PersonalityPromptBuilderTest.kt`:

```kotlin
package com.example.finmaze.domain

import com.example.finmaze.domain.model.EducationLevel
import com.example.finmaze.domain.model.UserProfile
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalityPromptBuilderTest {

    @Test
    fun `system prompt embeds the 6-type personality reference table and forbids investment advice`() {
        val prompt = PersonalityPromptBuilder.SYSTEM_PROMPT
        assertTrue(prompt.contains("守护者"))
        assertTrue(prompt.contains("分析家"))
        assertTrue(prompt.contains("规划者"))
        assertTrue(prompt.contains("机会探索者"))
        assertTrue(prompt.contains("冲动决策者"))
        assertTrue(prompt.contains("从众依赖者"))
        assertTrue(prompt.contains("绝不提供任何投资建议"))
        assertTrue(prompt.contains("金融人格特质:"))
        assertTrue(prompt.contains("金融知识建议:"))
    }

    @Test
    fun `user prompt embeds profile and all 3 answers in order`() {
        val profile = UserProfile(age = 20, occupation = "學生", education = EducationLevel.COLLEGE)
        val prompt = PersonalityPromptBuilder.buildUserPrompt(
            profile = profile,
            answers = listOf(
                AnswerSummary("校园兼职招聘,对方要求先付保证金才能上工", "暂停应征,搜索公司信息与评价,再决定是否加入。"),
                AnswerSummary("室友邀请加入LINE投资群,「老师」要求先转账才能获得VIP名额", "先查询这间公司是否合法,以及是否有投资警示信息。"),
                AnswerSummary("手机门市学生分期方案,店员催促当天办理", "回家重新规划自己的预算,考虑是否真的需要最新款,或等待其他方案。"),
            ),
        )

        assertTrue(prompt.contains("20"))
        assertTrue(prompt.contains("學生"))
        assertTrue(prompt.contains("專科/大學"))
        assertTrue(prompt.contains("暂停应征,搜索公司信息与评价,再决定是否加入。"))
        assertTrue(prompt.contains("先查询这间公司是否合法,以及是否有投资警示信息。"))
        assertTrue(prompt.contains("回家重新规划自己的预算,考虑是否真的需要最新款,或等待其他方案。"))
    }
}
```

- [x] **Step 2: Run tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.ConceptLessonPromptBuilderTest" --tests "com.example.finmaze.domain.PersonalityPromptBuilderTest"`
Expected: FAIL — none of the classes exist yet.

- [x] **Step 3: Create FinMazeAiService.kt**

```kotlin
package com.example.finmaze.domain

import com.example.finmaze.domain.model.ConceptLesson
import com.example.finmaze.domain.model.PersonalityReport
import com.example.finmaze.domain.model.UserProfile

data class AnswerRecord(
    val partId: String,
    val optionId: String,
)

interface FinMazeAiService {
    suspend fun explain(partId: String, optionId: String, profile: UserProfile): Result<ConceptLesson>
    suspend fun analyze(answers: List<AnswerRecord>, profile: UserProfile): Result<PersonalityReport>
}
```

- [x] **Step 4: Create ConceptLessonPromptBuilder.kt**

```kotlin
package com.example.finmaze.domain

import com.example.finmaze.domain.model.UserProfile

object ConceptLessonPromptBuilder {

    const val SYSTEM_PROMPT = "你是一位金融反诈与消费素养教育助理,只负责针对使用者在诈骗/金融风险情境中的判断做「观念教学」。" +
        "语气亲切、明确、精简。绝不提供任何投资建议、理财推荐或金融产品推荐。" +
        "请用两三句话说明风险与正确做法,并在最后独立给出一句「学习建议」。"

    fun buildUserPrompt(scenarioLabel: String, optionText: String, profile: UserProfile): String {
        return "使用者年龄「${profile.age}」、职业「${profile.occupation}」、最高学历「${profile.education.label}」。" +
            "在「$scenarioLabel」情境中,他选择了:「$optionText」。" +
            "请用两三句话解释此选择的风险与正确做法,并在最后用「学习建议:」开头给出一句学习建议。"
    }
}
```

- [x] **Step 5: Create PersonalityPromptBuilder.kt**

```kotlin
package com.example.finmaze.domain

import com.example.finmaze.domain.model.UserProfile

data class AnswerSummary(
    val scenarioLabel: String,
    val optionText: String,
)

object PersonalityPromptBuilder {

    const val SYSTEM_PROMPT = "你是一位金融素养教育助理。请参考下方的金融人格类型对照表,根据使用者在三个情境中的选择," +
        "判断他最符合哪一种类型,并归纳他的「金融人格特质」与「金融知识建议」。语气亲切、精简、正向。" +
        "绝不提供任何投资建议、理财推荐或金融产品推荐,只做素养层面的观察与学习方向建议。" +
        "请严格用以下格式输出,不要有多余文字:\n" +
        "金融人格特质:<说明属于哪一型并用两三句描述>\n" +
        "金融知识建议:<两三句>\n\n" +
        "金融人格类型对照表:\n" +
        "| 人格类型 | 行为特征 | 代表选择倾向 |\n" +
        "|---|---|---|\n" +
        "| 守护者(Guardian) | 习惯查证信息、风险意识高 | 多选C |\n" +
        "| 分析家(Analyst) | 会收集信息、询问细节后再决定 | 多选B |\n" +
        "| 规划者(Planner) | 重视预算与长期规划,消费理性 | 三次选择皆偏向审慎决策 |\n" +
        "| 机会探索者(Opportunity Seeker) | 喜欢把握新机会,但偶尔忽略风险 | A、B混合 |\n" +
        "| 冲动决策者(Impulsive) | 容易因高薪、高报酬或限时优惠快速行动 | 多选A |\n" +
        "| 从众依赖者(Social Follower) | 容易相信朋友、群组或热门信息 | 容易受他人影响而选择行动 |"

    fun buildUserPrompt(profile: UserProfile, answers: List<AnswerSummary>): String {
        val answerLines = answers.mapIndexed { index, answer ->
            "${index + 1}.「${answer.scenarioLabel}」→ 选择:「${answer.optionText}」"
        }.joinToString("\n")

        return "使用者年龄「${profile.age}」、职业「${profile.occupation}」、最高学历「${profile.education.label}」。" +
            "他在三个情境中的选择如下:\n$answerLines\n" +
            "请依据对照表判断他最符合哪一型,归纳他的金融人格特质与金融知识建议。"
    }
}
```

- [x] **Step 6: Run tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.ConceptLessonPromptBuilderTest" --tests "com.example.finmaze.domain.PersonalityPromptBuilderTest"`
Expected: PASS.

- [x] **Step 7: Commit**

```bash
git add app/src/main/java/com/example/finmaze/domain/FinMazeAiService.kt app/src/main/java/com/example/finmaze/domain/ConceptLessonPromptBuilder.kt app/src/main/java/com/example/finmaze/domain/PersonalityPromptBuilder.kt app/src/test/java/com/example/finmaze/domain/ConceptLessonPromptBuilderTest.kt app/src/test/java/com/example/finmaze/domain/PersonalityPromptBuilderTest.kt
git commit -m "feat: add FinMazeAiService interface and explain/analyze prompt builders"
```

---

## Task 13: Response parsers (ConceptLesson + Personality)

**Files:**
- Create: `app/src/main/java/com/example/finmaze/domain/ConceptLessonResponseParser.kt`
- Create: `app/src/main/java/com/example/finmaze/domain/PersonalityResponseParser.kt`
- Test: `app/src/test/java/com/example/finmaze/domain/ConceptLessonResponseParserTest.kt`
- Test: `app/src/test/java/com/example/finmaze/domain/PersonalityResponseParserTest.kt`

**Interfaces:**
- Produces: `object ConceptLessonResponseParser { fun parse(rawContent: String, defaultAdvice: String): Pair<String, String> }`; `object PersonalityResponseParser { fun parse(rawContent: String, defaultPersonality: String, defaultAdvice: String): Pair<String, String> }`; `object PersonalityFallback { const val PERSONALITY: String; const val ADVICE: String }`. Consumed by Task 14 (`BlueLmFinMazeAiService`) and Task 24 (`AnalysisViewModel`).

- [x] **Step 1: Write the failing tests**

Create `app/src/test/java/com/example/finmaze/domain/ConceptLessonResponseParserTest.kt`:

```kotlin
package com.example.finmaze.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ConceptLessonResponseParserTest {

    @Test
    fun `splits explanation and advice on the simplified halfwidth marker`() {
        val (explanation, advice) = ConceptLessonResponseParser.parse(
            "这个选择风险很高,容易造成财物损失。学习建议:先查证再行动。",
            defaultAdvice = "fallback advice",
        )
        assertEquals("这个选择风险很高,容易造成财物损失。", explanation)
        assertEquals("先查证再行动。", advice)
    }

    @Test
    fun `splits on the fullwidth colon variant`() {
        val (explanation, advice) = ConceptLessonResponseParser.parse(
            "做得很好。学习建议：保持警觉心。",
            defaultAdvice = "fallback advice",
        )
        assertEquals("做得很好。", explanation)
        assertEquals("保持警觉心。", advice)
    }

    @Test
    fun `falls back to the provided default advice when no marker is found`() {
        val (explanation, advice) = ConceptLessonResponseParser.parse(
            "这是一段完全没有标记的说明文字。",
            defaultAdvice = "预设学习建议",
        )
        assertEquals("这是一段完全没有标记的说明文字。", explanation)
        assertEquals("预设学习建议", advice)
    }
}
```

Create `app/src/test/java/com/example/finmaze/domain/PersonalityResponseParserTest.kt`:

```kotlin
package com.example.finmaze.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PersonalityResponseParserTest {

    @Test
    fun `splits personality and advice on the simplified markers`() {
        val (personality, advice) = PersonalityResponseParser.parse(
            "金融人格特质:你属于守护者,习惯查证信息。\n金融知识建议:持续保持查证习惯。",
            defaultPersonality = "fallback personality",
            defaultAdvice = "fallback advice",
        )
        assertEquals("你属于守护者,习惯查证信息。", personality)
        assertEquals("持续保持查证习惯。", advice)
    }

    @Test
    fun `falls back to defaults when no markers are found`() {
        val (personality, advice) = PersonalityResponseParser.parse(
            "这是一段完全没有标记的文字。",
            defaultPersonality = "预设人格文案",
            defaultAdvice = "预设建议文案",
        )
        assertEquals("这是一段完全没有标记的文字。", personality)
        assertEquals("预设建议文案", advice)
    }
}
```

- [x] **Step 2: Run tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.ConceptLessonResponseParserTest" --tests "com.example.finmaze.domain.PersonalityResponseParserTest"`
Expected: FAIL — neither parser exists yet.

- [x] **Step 3: Create ConceptLessonResponseParser.kt**

```kotlin
package com.example.finmaze.domain

/**
 * 依 SPEC §7.5:以「學習建議:」(prompt 要求 AI 用簡體「学习建议:」開頭)為界,
 * 前段是 explanation,後段是 advice;找不到標記則整段是 explanation,advice 用呼叫端傳入的
 * 該選項固定預設句(QuestionContent.fallback[optionId].advice)。
 */
object ConceptLessonResponseParser {
    private val MARKERS = listOf("学习建议:", "学习建议：", "學習建議:", "學習建議：")

    fun parse(rawContent: String, defaultAdvice: String): Pair<String, String> {
        for (marker in MARKERS) {
            val index = rawContent.indexOf(marker)
            if (index >= 0) {
                val explanation = rawContent.substring(0, index).trim()
                val advice = rawContent.substring(index + marker.length).trim()
                if (explanation.isNotEmpty() && advice.isNotEmpty()) {
                    return explanation to advice
                }
            }
        }
        return rawContent.trim() to defaultAdvice
    }
}
```

- [x] **Step 4: Create PersonalityFallback.kt**

This holds the one shared generic fallback copy for AI failures on the analysis page, so both the data-layer service (Task 14) and the UI-layer "查看基本說明" action (Task 24) use the exact same text instead of duplicating it.

```kotlin
package com.example.finmaze.domain

/**
 * SPEC §7.6/D3:人格分析失敗時的通用兜底綜合文案(不特別分型)。
 */
object PersonalityFallback {
    const val PERSONALITY = "本次分析暂时无法生成,但从你三次决策的整体表现来看,你已经开始培养查证与判断的习惯,这是识别金融风险最重要的第一步。"
    const val ADVICE = "建议持续养成「先查证、再行动」的习惯,面对任何高报酬或限时优惠的邀约,都先冷静思考再决定。"
}
```

- [x] **Step 5: Create PersonalityResponseParser.kt**

```kotlin
package com.example.finmaze.domain

/**
 * 依 SPEC §7.5:以「金融人格特质:」「金融知识建议:」兩個標記拆解;
 * 缺任一標記則整段置於 personality,advice 用呼叫端傳入的通用兜底綜合句。
 */
object PersonalityResponseParser {
    private val ADVICE_MARKERS = listOf("金融知识建议:", "金融知识建议：", "金融知識建議:", "金融知識建議：")
    private val PERSONALITY_MARKERS = listOf("金融人格特质:", "金融人格特质：", "金融人格特質:", "金融人格特質：")

    fun parse(rawContent: String, defaultPersonality: String, defaultAdvice: String): Pair<String, String> {
        for (adviceMarker in ADVICE_MARKERS) {
            val index = rawContent.indexOf(adviceMarker)
            if (index >= 0) {
                var personality = rawContent.substring(0, index).trim()
                val advice = rawContent.substring(index + adviceMarker.length).trim()
                for (personalityMarker in PERSONALITY_MARKERS) {
                    if (personality.startsWith(personalityMarker)) {
                        personality = personality.removePrefix(personalityMarker).trim()
                        break
                    }
                }
                if (personality.isNotEmpty() && advice.isNotEmpty()) {
                    return personality to advice
                }
            }
        }
        return rawContent.trim() to defaultAdvice
    }
}
```

- [x] **Step 6: Run tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.domain.ConceptLessonResponseParserTest" --tests "com.example.finmaze.domain.PersonalityResponseParserTest"`
Expected: PASS.

- [x] **Step 7: Commit**

```bash
git add app/src/main/java/com/example/finmaze/domain/ConceptLessonResponseParser.kt app/src/main/java/com/example/finmaze/domain/PersonalityResponseParser.kt app/src/main/java/com/example/finmaze/domain/PersonalityFallback.kt app/src/test/java/com/example/finmaze/domain/ConceptLessonResponseParserTest.kt app/src/test/java/com/example/finmaze/domain/PersonalityResponseParserTest.kt
git commit -m "feat: add ConceptLesson/Personality response parsers and shared fallback copy"
```

---

## Task 14: BlueLmFinMazeAiService (data layer implementation)

**Files:**
- Create: `app/src/main/java/com/example/finmaze/data/BlueLmFinMazeAiService.kt`

**Interfaces:**
- Consumes: `BlueLmApi`, `ChatMessageDto`/`ChatRequestDto` (existing, unchanged), `BlueLmErrorMapper`/`BlueLmException` (existing, unchanged), `FinMazeAiService`/`AnswerRecord` (Task 12), `ConceptLessonPromptBuilder`/`PersonalityPromptBuilder`/`AnswerSummary` (Task 12), `ConceptLessonResponseParser`/`PersonalityResponseParser`/`PersonalityFallback` (Task 13), `QuestionContent` (Task 7).
- Produces: `class BlueLmFinMazeAiService(private val api: BlueLmApi) : FinMazeAiService`. Consumed by Task 20 (`QuestionScreen`) and Task 22 (`AnalysisScreen`), constructed the same way the old `BlueLmRiskExplanationService(NetworkModule.api)` was.

No unit test for this class: it wraps Retrofit's `BlueLmApi` the same way the previous `BlueLmRiskExplanationService` did, and that class was never unit-tested either (no mocking library is in the test dependencies — see `gradle/libs.versions.toml`). Its correctness is verified at the ViewModel layer (Tasks 20, 22 fake `FinMazeAiService` directly) and by the manual on-device BlueLM smoke test in Task 25.

- [x] **Step 1: Create BlueLmFinMazeAiService.kt**

```kotlin
package com.example.finmaze.data

import com.example.finmaze.BuildConfig
import com.example.finmaze.data.remote.BlueLmApi
import com.example.finmaze.data.remote.dto.ChatMessageDto
import com.example.finmaze.data.remote.dto.ChatRequestDto
import com.example.finmaze.domain.AnswerRecord
import com.example.finmaze.domain.AnswerSummary
import com.example.finmaze.domain.BlueLmErrorMapper
import com.example.finmaze.domain.BlueLmException
import com.example.finmaze.domain.ConceptLessonPromptBuilder
import com.example.finmaze.domain.ConceptLessonResponseParser
import com.example.finmaze.domain.FinMazeAiService
import com.example.finmaze.domain.PersonalityFallback
import com.example.finmaze.domain.PersonalityPromptBuilder
import com.example.finmaze.domain.PersonalityResponseParser
import com.example.finmaze.domain.QuestionContent
import com.example.finmaze.domain.model.ConceptLesson
import com.example.finmaze.domain.model.PersonalityReport
import com.example.finmaze.domain.model.UserProfile
import kotlinx.coroutines.delay
import java.io.IOException
import java.util.UUID

class BlueLmFinMazeAiService(private val api: BlueLmApi) : FinMazeAiService {

    override suspend fun explain(
        partId: String,
        optionId: String,
        profile: UserProfile,
    ): Result<ConceptLesson> {
        val entry = QuestionContent.byQuestionId[partId] ?: return Result.failure(BlueLmException.Unknown)
        val option = entry.options.find { it.id == optionId } ?: return Result.failure(BlueLmException.Unknown)
        val fallbackAdvice = entry.fallback[optionId]?.advice.orEmpty()

        val request = ChatRequestDto(
            model = "Doubao-Seed-2.0-pro",
            messages = listOf(
                ChatMessageDto(role = "system", content = ConceptLessonPromptBuilder.SYSTEM_PROMPT),
                ChatMessageDto(
                    role = "user",
                    content = ConceptLessonPromptBuilder.buildUserPrompt(entry.scenarioLabel, option.text, profile),
                ),
            ),
            businessid = "aigc" + BuildConfig.BLUELM_APP_ID,
        )

        return callWithRetry(request) { content ->
            val (explanation, advice) = ConceptLessonResponseParser.parse(content, fallbackAdvice)
            ConceptLesson(partId = partId, explanation = explanation, advice = advice)
        }
    }

    override suspend fun analyze(
        answers: List<AnswerRecord>,
        profile: UserProfile,
    ): Result<PersonalityReport> {
        val summaries = mutableListOf<AnswerSummary>()
        for (answer in answers) {
            val entry = QuestionContent.byQuestionId[answer.partId] ?: return Result.failure(BlueLmException.Unknown)
            val option = entry.options.find { it.id == answer.optionId } ?: return Result.failure(BlueLmException.Unknown)
            summaries.add(AnswerSummary(scenarioLabel = entry.scenarioLabel, optionText = option.text))
        }

        val request = ChatRequestDto(
            model = "Doubao-Seed-2.0-pro",
            messages = listOf(
                ChatMessageDto(role = "system", content = PersonalityPromptBuilder.SYSTEM_PROMPT),
                ChatMessageDto(
                    role = "user",
                    content = PersonalityPromptBuilder.buildUserPrompt(profile, summaries),
                ),
            ),
            temperature = 0.7,
            maxTokens = 1536,
            businessid = "aigc" + BuildConfig.BLUELM_APP_ID,
        )

        return callWithRetry(request) { content ->
            val (personality, advice) = PersonalityResponseParser.parse(
                content,
                defaultPersonality = PersonalityFallback.PERSONALITY,
                defaultAdvice = PersonalityFallback.ADVICE,
            )
            PersonalityReport(personality = personality, knowledgeAdvice = advice)
        }
    }

    private suspend fun <T> callWithRetry(
        request: ChatRequestDto,
        rateLimitAttempt: Int = 0,
        useCamelCaseRequestId: Boolean = false,
        onSuccess: (String) -> T,
    ): Result<T> {
        val requestId = UUID.randomUUID().toString()
        val params = if (useCamelCaseRequestId) {
            mapOf("requestId" to requestId)
        } else {
            mapOf("request_id" to requestId)
        }

        val response = try {
            api.chatCompletions(params, request)
        } catch (e: IOException) {
            return Result.failure(BlueLmException.Network(e))
        }

        val body = response.body()
        val error = BlueLmErrorMapper.mapCode(body?.code, body?.msg, response.code())

        if (error == BlueLmException.ParamError && !useCamelCaseRequestId) {
            return callWithRetry(request, rateLimitAttempt, useCamelCaseRequestId = true, onSuccess = onSuccess)
        }
        if (error == BlueLmException.RateLimited && rateLimitAttempt < RATE_LIMIT_BACKOFF_MS.size) {
            delay(RATE_LIMIT_BACKOFF_MS[rateLimitAttempt])
            return callWithRetry(request, rateLimitAttempt + 1, useCamelCaseRequestId, onSuccess)
        }
        if (error != null) {
            return Result.failure(error)
        }

        val content = body?.choices?.firstOrNull()?.message?.content
            ?: return Result.failure(BlueLmException.Unknown)

        return Result.success(onSuccess(content))
    }

    companion object {
        private val RATE_LIMIT_BACKOFF_MS = listOf(1_000L, 2_000L)
    }
}
```

- [x] **Step 2: Verify it compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: `BUILD SUCCESSFUL` (this file has no test, but must compile against the interfaces from Tasks 7, 12, 13).

- [x] **Step 3: Commit**

```bash
git add app/src/main/java/com/example/finmaze/data/BlueLmFinMazeAiService.kt
git commit -m "feat: implement FinMazeAiService against the BlueLM chat completions API"
```

---

## Task 15: Delete legacy v0.2 files

**Files:**
- Delete: `app/src/main/java/com/example/finmaze/ui/backpack/BackpackScreen.kt`
- Delete: `app/src/main/java/com/example/finmaze/ui/report/ReportScreen.kt`
- Delete: `app/src/main/java/com/example/finmaze/ui/card/KnowledgeCardScreen.kt`
- Delete: `app/src/main/java/com/example/finmaze/ui/card/KnowledgeCardViewModel.kt`
- Delete: `app/src/main/java/com/example/finmaze/ui/scenario/ScenarioScreen.kt`
- Delete: `app/src/main/java/com/example/finmaze/ui/map/NodeMarkerRenderer.kt` (replaced by `PartMarkerRenderer.kt` in Task 18)
- Delete: `app/src/main/java/com/example/finmaze/domain/model/MissionNode.kt`
- Delete: `app/src/main/java/com/example/finmaze/domain/MissionNodeRepository.kt`
- Delete: `app/src/main/java/com/example/finmaze/domain/model/NodeStatus.kt`
- Delete: `app/src/main/java/com/example/finmaze/domain/ScenarioContent.kt`
- Delete: `app/src/main/java/com/example/finmaze/domain/model/RiskLevel.kt`
- Delete: `app/src/main/java/com/example/finmaze/domain/model/RiskExplanation.kt`
- Delete: `app/src/main/java/com/example/finmaze/domain/RiskExplanationService.kt`
- Delete: `app/src/main/java/com/example/finmaze/domain/RiskExplanationPromptBuilder.kt`
- Delete: `app/src/main/java/com/example/finmaze/domain/RiskExplanationResponseParser.kt`
- Delete: `app/src/main/java/com/example/finmaze/data/BlueLmRiskExplanationService.kt`
- Delete: `app/src/test/java/com/example/finmaze/domain/model/DomainModelsTest.kt` (superseded by `UserProfileTest`, `PartStatusTest`, `MissionPartTest` from Tasks 3-5)
- Delete: `app/src/test/java/com/example/finmaze/domain/ScenarioContentTest.kt` (superseded by `QuestionContentTest`/`MissionPartRepositoryTest`)
- Delete: `app/src/test/java/com/example/finmaze/domain/RiskExplanationPromptBuilderTest.kt` (superseded by `ConceptLessonPromptBuilderTest`)
- Delete: `app/src/test/java/com/example/finmaze/domain/RiskExplanationResponseParserTest.kt` (superseded by `ConceptLessonResponseParserTest`)
- Delete: `app/src/test/java/com/example/finmaze/ui/card/KnowledgeCardViewModelTest.kt` (superseded by `QuestionViewModelTest` from Task 21)

**Interfaces:** None — pure removal. This task exists as its own checkpoint because these files reference types deleted/renamed in Tasks 3-13 (`AgeGroup`, `FinanceLevel`, `NodeStatus`, `RiskLevel`, `RiskExplanation`, `ScenarioContent`, `RiskExplanationService`), so the module cannot compile until they are gone.

- [x] **Step 1: Delete the files**

```bash
git rm app/src/main/java/com/example/finmaze/ui/backpack/BackpackScreen.kt
git rm app/src/main/java/com/example/finmaze/ui/report/ReportScreen.kt
git rm app/src/main/java/com/example/finmaze/ui/card/KnowledgeCardScreen.kt
git rm app/src/main/java/com/example/finmaze/ui/card/KnowledgeCardViewModel.kt
git rm app/src/main/java/com/example/finmaze/ui/scenario/ScenarioScreen.kt
git rm app/src/main/java/com/example/finmaze/ui/map/NodeMarkerRenderer.kt
git rm app/src/main/java/com/example/finmaze/domain/model/MissionNode.kt
git rm app/src/main/java/com/example/finmaze/domain/MissionNodeRepository.kt
git rm app/src/main/java/com/example/finmaze/domain/model/NodeStatus.kt
git rm app/src/main/java/com/example/finmaze/domain/ScenarioContent.kt
git rm app/src/main/java/com/example/finmaze/domain/model/RiskLevel.kt
git rm app/src/main/java/com/example/finmaze/domain/model/RiskExplanation.kt
git rm app/src/main/java/com/example/finmaze/domain/RiskExplanationService.kt
git rm app/src/main/java/com/example/finmaze/domain/RiskExplanationPromptBuilder.kt
git rm app/src/main/java/com/example/finmaze/domain/RiskExplanationResponseParser.kt
git rm app/src/main/java/com/example/finmaze/data/BlueLmRiskExplanationService.kt
git rm app/src/test/java/com/example/finmaze/domain/model/DomainModelsTest.kt
git rm app/src/test/java/com/example/finmaze/domain/ScenarioContentTest.kt
git rm app/src/test/java/com/example/finmaze/domain/RiskExplanationPromptBuilderTest.kt
git rm app/src/test/java/com/example/finmaze/domain/RiskExplanationResponseParserTest.kt
git rm app/src/test/java/com/example/finmaze/ui/card/KnowledgeCardViewModelTest.kt
```

- [x] **Step 2: Grep for dangling references**

Run: `grep -rn "NodeStatus\|MissionNode\|RiskLevel\|RiskExplanation\|ScenarioContent\|AgeGroup\|FinanceLevel\|BackpackScreen\|ReportScreen\|KnowledgeCard\|ScenarioScreen\|NodeMarkerRenderer" app/src/main app/src/test`
Expected: no output (the still-uncompiled `FinMazeApp.kt`, `MapScreen.kt`, `HomeScreen.kt` references get fixed in Tasks 16-18, 23 — if this grep finds hits in files *other than those four*, something was missed and must be deleted/fixed now).

- [x] **Step 3: Commit**

```bash
git commit -m "chore: delete legacy v0.2 screens, models and tests"
```

---

## Task 16: HomeScreen rewrite (age slider + occupation + education)

**Files:**
- Modify: `app/src/main/java/com/example/finmaze/ui/home/HomeScreen.kt`

**Interfaces:**
- Consumes: `UserProfile`, `EducationLevel` (Task 3).
- Produces: `@Composable fun HomeScreen(onStart: (UserProfile) -> Unit, modifier: Modifier = Modifier)`, same signature as before. Consumed by Task 24 (`FinMazeApp`).

No unit test: Composable screens are not unit-tested anywhere in this codebase (only `ViewModel`s and plain domain logic are — see `KnowledgeCardViewModelTest`, `SessionViewModelTest`). This screen is verified visually in Task 25's manual walkthrough. SPEC §5.1 allows occupation to be either a dropdown or a single-select group; this plan uses a single-select group (same pattern the old `HomeScreen` already used for age/finance level) to avoid depending on `ExposedDropdownMenuBox`'s API, which has churned across recent Compose Material3 versions.

- [x] **Step 1: Rewrite HomeScreen.kt**

Replace the entire contents of `app/src/main/java/com/example/finmaze/ui/home/HomeScreen.kt` with:

```kotlin
package com.example.finmaze.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.finmaze.domain.model.EducationLevel
import com.example.finmaze.domain.model.UserProfile

private val OCCUPATION_OPTIONS = listOf("學生", "上班族", "自由業", "退休", "其他")

@Composable
fun HomeScreen(onStart: (UserProfile) -> Unit, modifier: Modifier = Modifier) {
    var age by remember { mutableStateOf(20f) }
    var occupation by remember { mutableStateOf<String?>(null) }
    var education by remember { mutableStateOf<EducationLevel?>(null) }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            Text("財智迷宮 FinMaze", style = MaterialTheme.typography.displayLarge)
            Text("在踏入校園前,先讓我們認識你", style = MaterialTheme.typography.bodyLarge)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("你的年齡:${age.toInt()}", style = MaterialTheme.typography.titleMedium)
                Slider(
                    value = age,
                    onValueChange = { age = it },
                    valueRange = 12f..80f,
                    steps = 67,
                )
            }

            OptionGroup(
                title = "你的職業",
                options = OCCUPATION_OPTIONS,
                selected = occupation,
                labelOf = { it },
                onSelect = { occupation = it },
            )

            OptionGroup(
                title = "你的最高學歷",
                options = EducationLevel.entries,
                selected = education,
                labelOf = { it.label },
                onSelect = { education = it },
            )

            Button(
                onClick = {
                    val selectedOccupation = occupation
                    val selectedEducation = education
                    if (selectedOccupation != null && selectedEducation != null) {
                        onStart(
                            UserProfile(
                                age = age.toInt(),
                                occupation = selectedOccupation,
                                education = selectedEducation,
                            )
                        )
                    }
                },
                enabled = occupation != null && education != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("開始")
            }
        }
    }
}

@Composable
private fun <T> OptionGroup(
    title: String,
    options: List<T>,
    selected: T?,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Column(Modifier.selectableGroup()) {
            options.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = option == selected,
                            onClick = { onSelect(option) },
                            role = Role.RadioButton,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = option == selected, onClick = { onSelect(option) })
                    Text(labelOf(option), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
```

- [x] **Step 2: Verify it compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: `BUILD SUCCESSFUL` for this file specifically (the overall module may still fail until Tasks 17-24 fix the remaining callers of deleted APIs — that's expected at this point in the plan).

- [x] **Step 3: Commit**

```bash
git add app/src/main/java/com/example/finmaze/ui/home/HomeScreen.kt
git commit -m "feat: rewrite HomeScreen with age slider, occupation and education"
```

---

## Task 17: LevelListScreen

**Files:**
- Create: `app/src/main/java/com/example/finmaze/ui/levels/LevelListScreen.kt`

**Interfaces:**
- Consumes: `LevelRepository.defaultLevels()` (Task 8), `FinMazeExtendedTheme.colors.partTargetBg/Fg`, `partLockedBg/Fg` (Task 2).
- Produces: `@Composable fun LevelListScreen(onLevelSelected: (levelId: String) -> Unit)`. Consumed by Task 24 (`FinMazeApp`).

No unit test (Composable screen — see Task 16's rationale). `LevelRepository`'s data is already covered by `LevelRepositoryTest` (Task 8).

- [x] **Step 1: Create LevelListScreen.kt**

```kotlin
package com.example.finmaze.ui.levels

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.finmaze.domain.LevelRepository
import com.example.finmaze.domain.model.LevelMeta
import com.example.finmaze.ui.theme.FinMazeExtendedTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelListScreen(onLevelSelected: (levelId: String) -> Unit) {
    val levels = LevelRepository.defaultLevels()

    Scaffold(
        topBar = { TopAppBar(title = { Text("選擇關卡") }) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(levels, key = { it.levelId }) { level ->
                LevelCard(level = level, onClick = { if (level.unlocked) onLevelSelected(level.levelId) })
            }
        }
    }
}

@Composable
private fun LevelCard(level: LevelMeta, onClick: () -> Unit) {
    val colors = FinMazeExtendedTheme.colors
    val containerColor = if (level.unlocked) colors.partTargetBg else colors.partLockedBg
    val contentColor = if (level.unlocked) colors.partTargetFg else colors.partLockedFg

    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = contentColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(level.title, style = MaterialTheme.typography.titleLarge)
            Text("★".repeat(level.difficulty), style = MaterialTheme.typography.bodyLarge)
            Text("${level.questionCount} 題", style = MaterialTheme.typography.bodyMedium)
            if (!level.unlocked) {
                Text("🔒 敬請期待", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
```

- [x] **Step 2: Verify it compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: this file compiles cleanly against Task 8's `LevelRepository` and Task 2's `FinMazeExtendedTheme`.

- [x] **Step 3: Commit**

```bash
git add app/src/main/java/com/example/finmaze/ui/levels/LevelListScreen.kt
git commit -m "feat: add LevelListScreen"
```

---

## Task 18: PartMarkerRenderer (zoom scaling) + MapScreen rewrite

**Files:**
- Create: `app/src/main/java/com/example/finmaze/ui/map/PartMarkerRenderer.kt`
- Modify: `app/src/main/java/com/example/finmaze/ui/map/MapScreen.kt`
- Test: `app/src/test/java/com/example/finmaze/ui/map/PartMarkerRendererTest.kt`

**Interfaces:**
- Consumes: `PartStatus` (Task 4), `MissionPartState` (Task 10).
- Produces: `object PartMarkerRenderer { const val BASE_ZOOM: Double; const val BASE_ICON_SIZE_DP: Int; const val MIN_ICON_SIZE_DP: Int; const val MAX_ICON_SIZE_DP: Int; fun computeIconSizeDp(zoomLevel: Double): Int; fun iconResFor(status: PartStatus): Int; fun buildMarker(mapView: MapView, partState: MissionPartState, zoomLevel: Double, onClick: () -> Unit): Marker }`. `MapScreen(sessionViewModel: SessionViewModel, onOpenArNav: (partId: String) -> Unit)` (signature drops the old `onOpenScenario`/`onOpenBackpack`/`onOpenReport`). Consumed by Task 24 (`FinMazeApp`).

- [x] **Step 1: Write the failing test**

Create `app/src/test/java/com/example/finmaze/ui/map/PartMarkerRendererTest.kt`:

```kotlin
package com.example.finmaze.ui.map

import com.example.finmaze.domain.model.PartStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PartMarkerRendererTest {

    @Test
    fun `icon size at the base zoom level equals the base size`() {
        assertEquals(PartMarkerRenderer.BASE_ICON_SIZE_DP, PartMarkerRenderer.computeIconSizeDp(PartMarkerRenderer.BASE_ZOOM))
    }

    @Test
    fun `icon size grows when zoomed in past the base zoom level`() {
        val sizeAtBase = PartMarkerRenderer.computeIconSizeDp(PartMarkerRenderer.BASE_ZOOM)
        val sizeZoomedIn = PartMarkerRenderer.computeIconSizeDp(PartMarkerRenderer.BASE_ZOOM * 1.5)
        assertTrue(sizeZoomedIn > sizeAtBase)
    }

    @Test
    fun `icon size is clamped between the minimum and maximum`() {
        assertEquals(PartMarkerRenderer.MIN_ICON_SIZE_DP, PartMarkerRenderer.computeIconSizeDp(1.0))
        assertEquals(PartMarkerRenderer.MAX_ICON_SIZE_DP, PartMarkerRenderer.computeIconSizeDp(50.0))
    }

    @Test
    fun `each PartStatus maps to a distinct drawable resource`() {
        val resIds = PartStatus.entries.map { PartMarkerRenderer.iconResFor(it) }
        assertEquals(3, resIds.toSet().size)
    }
}
```

- [x] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.ui.map.PartMarkerRendererTest"`
Expected: FAIL — `PartMarkerRenderer` unresolved.

- [x] **Step 3: Create PartMarkerRenderer.kt**

```kotlin
package com.example.finmaze.ui.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import androidx.core.content.ContextCompat
import com.example.finmaze.domain.model.PartStatus
import com.example.finmaze.state.MissionPartState
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

/**
 * 地圖地點圖示,依 PartStatus 換圖、依 zoom 等級縮放大小(SPEC §4.4)。
 */
object PartMarkerRenderer {
    const val BASE_ZOOM = 16.5
    const val BASE_ICON_SIZE_DP = 36
    const val MIN_ICON_SIZE_DP = 20
    const val MAX_ICON_SIZE_DP = 56

    fun computeIconSizeDp(zoomLevel: Double): Int {
        val scale = zoomLevel / BASE_ZOOM
        val sizeDp = (BASE_ICON_SIZE_DP * scale).toInt()
        return sizeDp.coerceIn(MIN_ICON_SIZE_DP, MAX_ICON_SIZE_DP)
    }

    fun iconResFor(status: PartStatus): Int = when (status) {
        PartStatus.LOCKED -> android.R.drawable.ic_lock_lock
        PartStatus.TARGET -> android.R.drawable.star_big_on
        PartStatus.COMPLETED -> android.R.drawable.checkbox_on_background
    }

    fun buildMarker(mapView: MapView, partState: MissionPartState, zoomLevel: Double, onClick: () -> Unit): Marker {
        val sizePx = (computeIconSizeDp(zoomLevel) * mapView.context.resources.displayMetrics.density).toInt()
        val baseDrawable = ContextCompat.getDrawable(mapView.context, iconResFor(partState.status))!!
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        baseDrawable.setBounds(0, 0, sizePx, sizePx)
        baseDrawable.draw(Canvas(bitmap))

        return Marker(mapView).apply {
            position = GeoPoint(partState.part.latitude, partState.part.longitude)
            title = partState.part.locationLabel
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            icon = BitmapDrawable(mapView.context.resources, bitmap)
            setOnMarkerClickListener { _, _ ->
                onClick()
                true
            }
        }
    }
}
```

- [x] **Step 4: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.ui.map.PartMarkerRendererTest"`
Expected: PASS.

- [x] **Step 5: Rewrite MapScreen.kt**

Replace the entire contents of `app/src/main/java/com/example/finmaze/ui/map/MapScreen.kt` with:

```kotlin
package com.example.finmaze.ui.map

import android.Manifest
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.finmaze.data.location.PlayerLocationProvider
import com.example.finmaze.domain.model.PartStatus
import com.example.finmaze.state.SessionViewModel
import kotlinx.coroutines.launch
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    sessionViewModel: SessionViewModel,
    onOpenArNav: (partId: String) -> Unit,
) {
    val state by sessionViewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val locationProvider = remember { PlayerLocationProvider(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapViewRef = remember { mutableStateOf<MapView?>(null) }

    var playerLocation by remember { mutableStateOf<Location?>(null) }
    var lockedPartMessage by remember { mutableStateOf<String?>(null) }
    var zoomLevel by remember { mutableDoubleStateOf(PartMarkerRenderer.BASE_ZOOM) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapViewRef.value?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapViewRef.value?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        // 使用者同意或拒絕都不阻斷主流程(SPEC §9);同意才嘗試讀取一次位置
        coroutineScope.launch { playerLocation = locationProvider.getLastKnownLocation() }
    }

    LaunchedEffect(Unit) {
        if (locationProvider.hasLocationPermission()) {
            playerLocation = locationProvider.getLastKnownLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    val completedCount = state.parts.count { it.status == PartStatus.COMPLETED }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("已完成 $completedCount/${state.parts.size}") }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        controller.setZoom(zoomLevel)
                        controller.setCenter(GeoPoint(24.1793, 120.6480))
                        addMapListener(object : MapListener {
                            override fun onScroll(event: ScrollEvent?): Boolean = false
                            override fun onZoom(event: ZoomEvent?): Boolean {
                                zoomLevel = event?.zoomLevel ?: zoomLevel
                                return false
                            }
                        })
                    }.also { mapViewRef.value = it }
                },
                update = { mapView ->
                    mapView.overlays.clear()
                    playerLocation?.let { location ->
                        mapView.overlays.add(
                            Marker(mapView).apply {
                                position = GeoPoint(location.latitude, location.longitude)
                                title = "你的位置"
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            }
                        )
                    }
                    state.parts.forEach { partState ->
                        mapView.overlays.add(
                            PartMarkerRenderer.buildMarker(mapView, partState, zoomLevel) {
                                when (partState.status) {
                                    PartStatus.LOCKED -> lockedPartMessage = "請先完成前一個地點"
                                    PartStatus.TARGET -> onOpenArNav(partState.part.id)
                                    PartStatus.COMPLETED -> lockedPartMessage = "這個地點已經完成了"
                                }
                            }
                        )
                    }
                    mapView.invalidate()
                },
                onRelease = { it.onDetach() },
            )
        }
    }

    lockedPartMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { lockedPartMessage = null },
            confirmButton = {
                TextButton(onClick = { lockedPartMessage = null }) { Text("知道了") }
            },
            text = { Text(message, style = MaterialTheme.typography.bodyLarge) },
        )
    }
}
```

- [x] **Step 6: Verify it compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: this file and `PartMarkerRenderer.kt` compile cleanly (overall module may still fail until Tasks 19-24 land).

- [x] **Step 7: Commit**

```bash
git add app/src/main/java/com/example/finmaze/ui/map/PartMarkerRenderer.kt app/src/main/java/com/example/finmaze/ui/map/MapScreen.kt app/src/test/java/com/example/finmaze/ui/map/PartMarkerRendererTest.kt
git commit -m "feat: rewrite MapScreen with zoom-scaled PartStatus markers"
```

---

## Task 19: BearingCalculator + ArrivalDetector (pure AR-nav logic)

**Files:**
- Create: `app/src/main/java/com/example/finmaze/ui/arnav/BearingCalculator.kt`
- Create: `app/src/main/java/com/example/finmaze/ui/arnav/ArrivalDetector.kt`
- Test: `app/src/test/java/com/example/finmaze/ui/arnav/BearingCalculatorTest.kt`
- Test: `app/src/test/java/com/example/finmaze/ui/arnav/ArrivalDetectorTest.kt`

**Interfaces:**
- Produces: `object BearingCalculator { fun rotationForArrow(deviceAzimuthDeg: Float, targetBearingDeg: Float): Float; fun smooth(previous: Float, target: Float, factor: Float = 0.2f): Float }`; `class ArrivalDetector(radiusMeters: Float = 5f, requiredConsecutive: Int = 3) { val hasArrived: Boolean; fun onDistanceReading(distanceMeters: Float): Boolean; fun forceArrive(); fun reset() }`. Consumed by Task 21 (`ARNavViewModel`).

These two classes take plain `Float`/`Double` inputs (no `android.location.Location`, no `SensorManager`) specifically so they can be unit-tested without Robolectric — the Android-specific glue (reading real sensor/location values) lives in Task 20 and stays untested, consistent with how `PlayerLocationProvider` is already untested in this codebase.

- [x] **Step 1: Write the failing tests**

Create `app/src/test/java/com/example/finmaze/ui/arnav/BearingCalculatorTest.kt`:

```kotlin
package com.example.finmaze.ui.arnav

import org.junit.Assert.assertEquals
import org.junit.Test

class BearingCalculatorTest {

    @Test
    fun `rotation is the simple difference when target is ahead of device heading`() {
        assertEquals(90f, BearingCalculator.rotationForArrow(deviceAzimuthDeg = 0f, targetBearingDeg = 90f), 0.001f)
    }

    @Test
    fun `rotation wraps around the 0-360 boundary`() {
        assertEquals(20f, BearingCalculator.rotationForArrow(deviceAzimuthDeg = 350f, targetBearingDeg = 10f), 0.001f)
    }

    @Test
    fun `smooth moves fully to target when factor is 1`() {
        assertEquals(10f, BearingCalculator.smooth(previous = 350f, target = 10f, factor = 1f), 0.001f)
    }

    @Test
    fun `smooth takes the shortest path across the 0-360 boundary instead of the long way round`() {
        // previous=350, target=10 are only 20 degrees apart via the wrap, not 340 degrees the other way.
        val halfway = BearingCalculator.smooth(previous = 350f, target = 10f, factor = 0.5f)
        assertEquals(0f, halfway, 0.001f)
    }
}
```

Create `app/src/test/java/com/example/finmaze/ui/arnav/ArrivalDetectorTest.kt`:

```kotlin
package com.example.finmaze.ui.arnav

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArrivalDetectorTest {

    @Test
    fun `does not arrive until required consecutive readings are all within radius`() {
        val detector = ArrivalDetector(radiusMeters = 5f, requiredConsecutive = 3)
        assertFalse(detector.onDistanceReading(4f))
        assertFalse(detector.onDistanceReading(3f))
        assertTrue(detector.onDistanceReading(2f))
    }

    @Test
    fun `a reading outside the radius resets the consecutive count`() {
        val detector = ArrivalDetector(radiusMeters = 5f, requiredConsecutive = 3)
        detector.onDistanceReading(4f)
        detector.onDistanceReading(4f)
        assertFalse(detector.onDistanceReading(50f))
        assertFalse(detector.onDistanceReading(4f))
        assertFalse(detector.onDistanceReading(4f))
        assertTrue(detector.onDistanceReading(4f))
    }

    @Test
    fun `forceArrive immediately marks arrival for the developer simulate-arrival button`() {
        val detector = ArrivalDetector(radiusMeters = 5f, requiredConsecutive = 3)
        detector.forceArrive()
        assertTrue(detector.hasArrived)
        assertTrue(detector.onDistanceReading(999f))
    }

    @Test
    fun `reset clears both the arrival flag and the consecutive count`() {
        val detector = ArrivalDetector(radiusMeters = 5f, requiredConsecutive = 3)
        detector.forceArrive()
        detector.reset()
        assertFalse(detector.hasArrived)
        assertFalse(detector.onDistanceReading(4f))
    }
}
```

- [x] **Step 2: Run tests to verify they fail**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.ui.arnav.BearingCalculatorTest" --tests "com.example.finmaze.ui.arnav.ArrivalDetectorTest"`
Expected: FAIL — neither class exists yet.

- [x] **Step 3: Create BearingCalculator.kt**

```kotlin
package com.example.finmaze.ui.arnav

/**
 * SPEC §4.6:箭頭旋轉角度 = 目標方位角 − 裝置方位角,轉為 0~360,並做平滑處理避免抖動。
 */
object BearingCalculator {

    fun rotationForArrow(deviceAzimuthDeg: Float, targetBearingDeg: Float): Float {
        return ((targetBearingDeg - deviceAzimuthDeg) % 360f + 360f) % 360f
    }

    fun smooth(previous: Float, target: Float, factor: Float = 0.2f): Float {
        val shortestDelta = ((target - previous + 540f) % 360f) - 180f
        return (previous + shortestDelta * factor + 360f) % 360f
    }
}
```

- [x] **Step 4: Create ArrivalDetector.kt**

```kotlin
package com.example.finmaze.ui.arnav

/**
 * SPEC §4.5:距離 ≤ 觸發半徑且連續數次讀數皆在半徑內才觸發抵達(去抖動,避免 GPS 抖動誤觸)。
 */
class ArrivalDetector(
    private val radiusMeters: Float = 5f,
    private val requiredConsecutive: Int = 3,
) {
    private var consecutiveCount = 0

    var hasArrived: Boolean = false
        private set

    fun onDistanceReading(distanceMeters: Float): Boolean {
        if (hasArrived) return true
        if (distanceMeters <= radiusMeters) {
            consecutiveCount++
        } else {
            consecutiveCount = 0
        }
        if (consecutiveCount >= requiredConsecutive) {
            hasArrived = true
        }
        return hasArrived
    }

    fun forceArrive() {
        hasArrived = true
    }

    fun reset() {
        consecutiveCount = 0
        hasArrived = false
    }
}
```

- [x] **Step 5: Run tests to verify they pass**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.ui.arnav.BearingCalculatorTest" --tests "com.example.finmaze.ui.arnav.ArrivalDetectorTest"`
Expected: PASS.

- [x] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/finmaze/ui/arnav/BearingCalculator.kt app/src/main/java/com/example/finmaze/ui/arnav/ArrivalDetector.kt app/src/test/java/com/example/finmaze/ui/arnav/BearingCalculatorTest.kt app/src/test/java/com/example/finmaze/ui/arnav/ArrivalDetectorTest.kt
git commit -m "feat: add BearingCalculator and ArrivalDetector pure AR-nav logic"
```

---

## Task 20: OrientationProvider + periodic location updates

**Files:**
- Create: `app/src/main/java/com/example/finmaze/data/sensor/OrientationProvider.kt`
- Modify: `app/src/main/java/com/example/finmaze/data/location/PlayerLocationProvider.kt`

**Interfaces:**
- Produces: `class OrientationProvider(context: Context) { fun azimuthDegrees(): Flow<Float> }`; adds `fun observeLocationUpdates(intervalMs: Long = 1500L): Flow<Location>` to the existing `PlayerLocationProvider` (its existing `hasLocationPermission()`/`getLastKnownLocation()` are unchanged). Consumed by Task 21 (`ARNavViewModel`).

No unit tests: both classes wrap live Android sensor/location APIs (`SensorManager`, `FusedLocationProviderClient`) the same way the existing, untested `PlayerLocationProvider.getLastKnownLocation()` does. Verified on-device in Task 25.

- [x] **Step 1: Create OrientationProvider.kt**

```kotlin
package com.example.finmaze.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * SPEC §4.6:以 TYPE_ROTATION_VECTOR 取得裝置目前朝向方位角(azimuth,相對於地磁北)。
 */
class OrientationProvider(context: Context) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    fun azimuthDegrees(): Flow<Float> = callbackFlow {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rotationMatrix = FloatArray(9)
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                val orientation = FloatArray(3)
                SensorManager.getOrientation(rotationMatrix, orientation)
                val azimuthDeg = (Math.toDegrees(orientation[0].toDouble()).toFloat() + 360f) % 360f
                trySend(azimuthDeg)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val sensor = rotationSensor
        if (sensor != null) {
            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }
        awaitClose { sensorManager.unregisterListener(listener) }
    }
}
```

- [x] **Step 2: Add observeLocationUpdates to PlayerLocationProvider.kt**

In `app/src/main/java/com/example/finmaze/data/location/PlayerLocationProvider.kt`, add these imports right after the existing `import kotlinx.coroutines.suspendCancellableCoroutine` line:

```kotlin
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
```

Then add this method to the `PlayerLocationProvider` class, right after `getLastKnownLocation()`:

```kotlin
    /**
     * SPEC §4.5:AR 導航頁期間固定間隔讀取玩家位置,用於距離觸發判定。僅前景使用,不持久化。
     */
    @SuppressLint("MissingPermission")
    fun observeLocationUpdates(intervalMs: Long = 1500L): Flow<Location> = callbackFlow {
        if (!hasLocationPermission()) {
            close()
            return@callbackFlow
        }
        val client = LocationServices.getFusedLocationProviderClient(context)
        val request = LocationRequest.Builder(intervalMs)
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { trySend(it) }
            }
        }
        client.requestLocationUpdates(request, callback, android.os.Looper.getMainLooper())
        awaitClose { client.removeLocationUpdates(callback) }
    }
```

- [x] **Step 3: Verify it compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: `BUILD SUCCESSFUL` for these two files (`play-services-location`'s `LocationRequest`/`LocationCallback`/`Priority` are already available via the existing `play-services-location` dependency).

- [x] **Step 4: Commit**

```bash
git add app/src/main/java/com/example/finmaze/data/sensor/OrientationProvider.kt app/src/main/java/com/example/finmaze/data/location/PlayerLocationProvider.kt
git commit -m "feat: add OrientationProvider and periodic location updates for AR nav"
```

---

## Task 21: ARNavViewModel + ARNavScreen (CameraX + arrow + distance trigger)

**Files:**
- Create: `app/src/main/java/com/example/finmaze/ui/arnav/ArNavViewModel.kt`
- Create: `app/src/main/java/com/example/finmaze/ui/arnav/ARNavScreen.kt`

**Interfaces:**
- Consumes: `BearingCalculator`/`ArrivalDetector` (Task 19), `PlayerLocationProvider`/`OrientationProvider` (Task 20), `MissionPart`/`MissionPartRepository` (Tasks 5, 9).
- Produces: `data class ArNavUiState(val arrowRotationDeg: Float = 0f, val distanceMeters: Float? = null, val hasArrived: Boolean = false)`; `class ArNavViewModel(part: MissionPart, locationProvider: PlayerLocationProvider, orientationProvider: OrientationProvider, arrivalDetector: ArrivalDetector = ArrivalDetector()) : ViewModel() { val uiState: StateFlow<ArNavUiState>; fun simulateArrival() }`; `@Composable fun ARNavScreen(partId: String, onArrived: (partId: String) -> Unit, onBackToMap: () -> Unit)`. Consumed by Task 24 (`FinMazeApp`).

No unit test for `ArNavViewModel`/`ARNavScreen` themselves: `android.location.Location.distanceTo()`/`bearingTo()` throw `Stub!` under the plain-JVM unit test `android.jar` (no Robolectric in this project's test dependencies), so this class can only be exercised on a real device/emulator — that's why Task 19 extracted `BearingCalculator`/`ArrivalDetector` as the pure, tested core; this task is the untested Android wiring around them, verified on-device in Task 25.

- [x] **Step 1: Create ArNavViewModel.kt**

```kotlin
package com.example.finmaze.ui.arnav

import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finmaze.data.location.PlayerLocationProvider
import com.example.finmaze.data.sensor.OrientationProvider
import com.example.finmaze.domain.model.MissionPart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ArNavUiState(
    val arrowRotationDeg: Float = 0f,
    val distanceMeters: Float? = null,
    val hasArrived: Boolean = false,
)

class ArNavViewModel(
    private val part: MissionPart,
    private val locationProvider: PlayerLocationProvider,
    private val orientationProvider: OrientationProvider,
    private val arrivalDetector: ArrivalDetector = ArrivalDetector(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ArNavUiState())
    val uiState: StateFlow<ArNavUiState> = _uiState.asStateFlow()

    private var latestAzimuthDeg = 0f
    private var latestBearingDeg = 0f

    init {
        viewModelScope.launch {
            orientationProvider.azimuthDegrees().collect { azimuth ->
                latestAzimuthDeg = azimuth
                recomputeRotation()
            }
        }
        viewModelScope.launch {
            locationProvider.observeLocationUpdates().collect { location -> onLocationUpdate(location) }
        }
    }

    private fun onLocationUpdate(location: Location) {
        val target = Location("target").apply {
            latitude = part.latitude
            longitude = part.longitude
        }
        latestBearingDeg = location.bearingTo(target)
        val distance = location.distanceTo(target)
        recomputeRotation()
        val arrived = arrivalDetector.onDistanceReading(distance)
        _uiState.update { it.copy(distanceMeters = distance, hasArrived = arrived) }
    }

    private fun recomputeRotation() {
        val targetRotation = BearingCalculator.rotationForArrow(latestAzimuthDeg, latestBearingDeg)
        _uiState.update { it.copy(arrowRotationDeg = BearingCalculator.smooth(it.arrowRotationDeg, targetRotation)) }
    }

    fun simulateArrival() {
        arrivalDetector.forceArrive()
        _uiState.update { it.copy(hasArrived = true) }
    }
}
```

- [x] **Step 2: Create ARNavScreen.kt**

```kotlin
package com.example.finmaze.ui.arnav

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.finmaze.BuildConfig
import com.example.finmaze.R
import com.example.finmaze.data.location.PlayerLocationProvider
import com.example.finmaze.data.sensor.OrientationProvider
import com.example.finmaze.domain.MissionPartRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ARNavScreen(
    partId: String,
    onArrived: (partId: String) -> Unit,
    onBackToMap: () -> Unit,
) {
    val part = remember(partId) { MissionPartRepository.defaultParts().first { it.id == partId } }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val viewModel = viewModel<ArNavViewModel>(
        key = partId,
        factory = viewModelFactory {
            initializer {
                ArNavViewModel(
                    part = part,
                    locationProvider = PlayerLocationProvider(context),
                    orientationProvider = OrientationProvider(context),
                )
            }
        }
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    LaunchedEffect(uiState.hasArrived) {
        if (uiState.hasArrived) onArrived(partId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("前往:${part.locationLabel}") },
                navigationIcon = { TextButton(onClick = onBackToMap) { Text("← 返回地圖") } },
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            // SPEC §9:拒絕相機權限時,AR 導航頁改以純色背景 + 箭頭(方位仍可用感測器)。
            if (hasCameraPermission) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    onRelease = { ProcessCameraProvider.getInstance(context).get().unbindAll() },
                )
            }

            Image(
                painter = painterResource(id = R.drawable.arrow),
                contentDescription = "導航箭頭",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 160.dp)
                    .rotate(uiState.arrowRotationDeg),
            )

            uiState.distanceMeters?.let { distance ->
                Text(
                    "距離約 ${distance.toInt()} 公尺",
                    modifier = Modifier.align(Alignment.BottomStart).padding(24.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            if (BuildConfig.DEBUG) {
                Button(
                    onClick = viewModel::simulateArrival,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
                ) {
                    Text("模擬抵達")
                }
            }
        }
    }
}
```

- [x] **Step 3: Verify it compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: `BUILD SUCCESSFUL` for these two files.

- [x] **Step 4: Commit**

```bash
git add app/src/main/java/com/example/finmaze/ui/arnav/ArNavViewModel.kt app/src/main/java/com/example/finmaze/ui/arnav/ARNavScreen.kt
git commit -m "feat: add ARNavScreen with CameraX preview, rotating arrow and arrival trigger"
```

---

## Task 22: QuestionViewModel + QuestionScreen (A/B/C answer + 3-state concept lesson)

**Files:**
- Create: `app/src/main/java/com/example/finmaze/ui/question/QuestionViewModel.kt`
- Create: `app/src/main/java/com/example/finmaze/ui/question/QuestionScreen.kt`
- Test: `app/src/test/java/com/example/finmaze/ui/question/QuestionViewModelTest.kt`

**Interfaces:**
- Consumes: `FinMazeAiService`/`AnswerRecord` (Task 12), `ConceptLesson` (Task 6), `QuestionContent` (Task 7), `BlueLmException` (existing), `SessionViewModel`/`SessionState` (Task 10), `DisclaimerBlock` (existing, unchanged), `BlueLmFinMazeAiService`/`NetworkModule` (Task 14 / existing).
- Produces: `sealed interface QuestionUiState { data object Loading; data class Success(val lesson: ConceptLesson); data class Error(val message: String) }`; `class QuestionViewModel(partId: String, optionId: String, profile: UserProfile, service: FinMazeAiService) : ViewModel() { val uiState: StateFlow<QuestionUiState>; fun retry(); fun useFallback() }`; `@Composable fun QuestionScreen(partId: String, sessionViewModel: SessionViewModel, onNextPart: () -> Unit, onGoToAnalysis: () -> Unit)`. Consumed by Task 24 (`FinMazeApp`).

This single screen replaces both the old `ScenarioScreen` (option picking) and `KnowledgeCardScreen` (AI lesson) per the design spec's merge decision — it shows the A/B/C options first, then swaps to the 3-state lesson in place once an option is picked, matching SPEC §5.6.

- [x] **Step 1: Write the failing test**

Create `app/src/test/java/com/example/finmaze/ui/question/QuestionViewModelTest.kt`:

```kotlin
package com.example.finmaze.ui.question

import com.example.finmaze.domain.AnswerRecord
import com.example.finmaze.domain.BlueLmException
import com.example.finmaze.domain.FinMazeAiService
import com.example.finmaze.domain.model.ConceptLesson
import com.example.finmaze.domain.model.EducationLevel
import com.example.finmaze.domain.model.PersonalityReport
import com.example.finmaze.domain.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class FakeFinMazeAiService(
    private val explainResult: Result<ConceptLesson>,
) : FinMazeAiService {
    var callCount = 0
        private set

    override suspend fun explain(partId: String, optionId: String, profile: UserProfile): Result<ConceptLesson> {
        callCount++
        return explainResult
    }

    override suspend fun analyze(answers: List<AnswerRecord>, profile: UserProfile): Result<PersonalityReport> {
        throw UnsupportedOperationException("not used in this test")
    }
}

class QuestionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val profile = UserProfile(age = 20, occupation = "學生", education = EducationLevel.COLLEGE)

    @Test
    fun `starts loading then becomes Success when the service succeeds`() = runTest {
        val lesson = ConceptLesson(partId = "part1", explanation = "做得好", advice = "保持警觉")
        val service = FakeFinMazeAiService(Result.success(lesson))

        val vm = QuestionViewModel(partId = "part1", optionId = "C", profile = profile, service = service)

        assertEquals(QuestionUiState.Success(lesson), vm.uiState.value)
        assertEquals(1, service.callCount)
    }

    @Test
    fun `becomes Error with the BlueLmException message when the service fails`() = runTest {
        val service = FakeFinMazeAiService(Result.failure(BlueLmException.RateLimited))

        val vm = QuestionViewModel(partId = "part1", optionId = "A", profile = profile, service = service)

        val state = vm.uiState.value
        assertTrue(state is QuestionUiState.Error)
        assertEquals("請求太頻繁,請稍候再試。", (state as QuestionUiState.Error).message)
    }

    @Test
    fun `retry calls the service again`() = runTest {
        val service = FakeFinMazeAiService(Result.failure(BlueLmException.Unknown))
        val vm = QuestionViewModel("part1", "B", profile, service)

        vm.retry()

        assertEquals(2, service.callCount)
    }

    @Test
    fun `useFallback produces Success from QuestionContent fallback copy without calling the service again`() = runTest {
        val service = FakeFinMazeAiService(Result.failure(BlueLmException.QuotaExceeded))
        val vm = QuestionViewModel("part1", "A", profile, service)

        vm.useFallback()

        val state = vm.uiState.value
        assertTrue(state is QuestionUiState.Success)
        val lesson = (state as QuestionUiState.Success).lesson
        assertEquals("part1", lesson.partId)
        assertTrue(lesson.explanation.contains("预收费诈骗"))
        assertEquals(1, service.callCount)
    }
}
```

- [x] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.ui.question.QuestionViewModelTest"`
Expected: FAIL — `QuestionViewModel`/`QuestionUiState` unresolved.

- [x] **Step 3: Create QuestionViewModel.kt**

```kotlin
package com.example.finmaze.ui.question

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finmaze.domain.BlueLmException
import com.example.finmaze.domain.FinMazeAiService
import com.example.finmaze.domain.QuestionContent
import com.example.finmaze.domain.model.ConceptLesson
import com.example.finmaze.domain.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface QuestionUiState {
    data object Loading : QuestionUiState
    data class Success(val lesson: ConceptLesson) : QuestionUiState
    data class Error(val message: String) : QuestionUiState
}

class QuestionViewModel(
    private val partId: String,
    private val optionId: String,
    private val profile: UserProfile,
    private val service: FinMazeAiService,
) : ViewModel() {

    private val _uiState = MutableStateFlow<QuestionUiState>(QuestionUiState.Loading)
    val uiState: StateFlow<QuestionUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun retry() = load()

    fun useFallback() {
        val entry = QuestionContent.byQuestionId.getValue(partId)
        val fallback = entry.fallback.getValue(optionId)
        _uiState.value = QuestionUiState.Success(
            ConceptLesson(partId = partId, explanation = fallback.explanation, advice = fallback.advice)
        )
    }

    private fun load() {
        _uiState.value = QuestionUiState.Loading
        viewModelScope.launch {
            val result = service.explain(partId, optionId, profile)
            _uiState.value = result.fold(
                onSuccess = { QuestionUiState.Success(it) },
                onFailure = { throwable ->
                    val message = (throwable as? BlueLmException)?.message ?: "發生未知錯誤,請重試。"
                    QuestionUiState.Error(message)
                },
            )
        }
    }
}
```

- [x] **Step 4: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.ui.question.QuestionViewModelTest"`
Expected: PASS.

- [x] **Step 5: Create QuestionScreen.kt**

```kotlin
package com.example.finmaze.ui.question

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.finmaze.data.BlueLmFinMazeAiService
import com.example.finmaze.data.remote.NetworkModule
import com.example.finmaze.domain.QuestionContent
import com.example.finmaze.domain.model.ConceptLesson
import com.example.finmaze.domain.model.UserProfile
import com.example.finmaze.state.SessionViewModel
import com.example.finmaze.ui.components.DisclaimerBlock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionScreen(
    partId: String,
    sessionViewModel: SessionViewModel,
    onNextPart: () -> Unit,
    onGoToAnalysis: () -> Unit,
) {
    val sessionState by sessionViewModel.state.collectAsStateWithLifecycle()
    val entry = QuestionContent.byQuestionId[partId] ?: return
    val profile = sessionState.profile ?: return
    val cachedLesson = sessionState.lessons[partId]
    val selectedOptionId = sessionState.decisions[partId]
    val isLastPart = sessionState.parts.last().part.id == partId

    Scaffold(
        topBar = { TopAppBar(title = { Text("你會怎麼做?") }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            when {
                cachedLesson != null -> QuestionLessonContent(cachedLesson, isLastPart, onNextPart, onGoToAnalysis)
                selectedOptionId != null -> LiveQuestionLessonContent(
                    partId = partId,
                    optionId = selectedOptionId,
                    profile = profile,
                    isLastPart = isLastPart,
                    sessionViewModel = sessionViewModel,
                    onNextPart = onNextPart,
                    onGoToAnalysis = onGoToAnalysis,
                )
                else -> entry.options.forEach { option ->
                    OutlinedButton(
                        onClick = { sessionViewModel.selectOption(partId, option.id) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(option.text, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveQuestionLessonContent(
    partId: String,
    optionId: String,
    profile: UserProfile,
    isLastPart: Boolean,
    sessionViewModel: SessionViewModel,
    onNextPart: () -> Unit,
    onGoToAnalysis: () -> Unit,
) {
    val service = remember { BlueLmFinMazeAiService(NetworkModule.api) }
    val questionViewModel = viewModel<QuestionViewModel>(
        key = "$partId-$optionId",
        factory = viewModelFactory {
            initializer { QuestionViewModel(partId, optionId, profile, service) }
        }
    )
    val uiState by questionViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState) {
        val success = uiState as? QuestionUiState.Success ?: return@LaunchedEffect
        sessionViewModel.completePart(partId, success.lesson)
    }

    when (val state = uiState) {
        is QuestionUiState.Loading -> {
            CircularProgressIndicator()
            Text("AI 正在生成觀念教學...", style = MaterialTheme.typography.bodyLarge)
        }

        is QuestionUiState.Error -> {
            Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = questionViewModel::retry) { Text("重試") }
                OutlinedButton(onClick = questionViewModel::useFallback) { Text("查看基本說明") }
            }
        }

        is QuestionUiState.Success -> QuestionLessonContent(state.lesson, isLastPart, onNextPart, onGoToAnalysis)
    }
}

@Composable
private fun QuestionLessonContent(
    lesson: ConceptLesson,
    isLastPart: Boolean,
    onNextPart: () -> Unit,
    onGoToAnalysis: () -> Unit,
) {
    Text(lesson.explanation, style = MaterialTheme.typography.bodyLarge)
    Text("學習建議:${lesson.advice}", style = MaterialTheme.typography.bodyLarge)
    DisclaimerBlock()
    Button(
        onClick = if (isLastPart) onGoToAnalysis else onNextPart,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(if (isLastPart) "前往 AI 分析" else "前往下一個地點")
    }
}
```

- [x] **Step 6: Verify it compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: `BUILD SUCCESSFUL` for this file.

- [x] **Step 7: Commit**

```bash
git add app/src/main/java/com/example/finmaze/ui/question/QuestionViewModel.kt app/src/main/java/com/example/finmaze/ui/question/QuestionScreen.kt app/src/test/java/com/example/finmaze/ui/question/QuestionViewModelTest.kt
git commit -m "feat: add QuestionScreen merging option picking and 3-state concept lesson"
```

---

## Task 23: MissionScreen (intro line → title+start breathing → video → question card)

**Files:**
- Create: `app/src/main/java/com/example/finmaze/ui/mission/MissionScreen.kt`

**Interfaces:**
- Consumes: `MissionPart`/`MissionPartRepository` (Tasks 5, 9).
- Produces: `@Composable fun MissionScreen(partId: String, onAnswer: (partId: String) -> Unit)`. Consumed by Task 24 (`FinMazeApp`).

No ViewModel and no unit test: this screen has no async AI call, only a local 4-stage UI state machine (`INTRO → TITLE → VIDEO → CARD`) driven by user taps and one ExoPlayer playback-ended callback — adding a `ViewModel` here would be an unused abstraction (YAGNI). Like `ARNavScreen`, it wraps live Android APis (CameraX, Media3 `ExoPlayer`) that only run on-device; verified in Task 25.

- [x] **Step 1: Create MissionScreen.kt**

```kotlin
package com.example.finmaze.ui.mission

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.finmaze.R
import com.example.finmaze.domain.MissionPartRepository

private enum class MissionStage { INTRO, TITLE, VIDEO, CARD }

@Composable
fun MissionScreen(
    partId: String,
    onAnswer: (partId: String) -> Unit,
) {
    val part = remember(partId) { MissionPartRepository.defaultParts().first { it.id == partId } }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var stage by remember(partId) { mutableStateOf(MissionStage.INTRO) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // SPEC §9:拒絕相機權限時,任務頁背景改系統色,流程不阻斷。
        if (hasCameraPermission) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview)
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                onRelease = { ProcessCameraProvider.getInstance(context).get().unbindAll() },
            )
        }

        when (stage) {
            MissionStage.INTRO -> IntroStage(introLine = part.introLine, onContinue = { stage = MissionStage.TITLE })
            MissionStage.TITLE -> TitleStage(titleAsset = part.titleAsset, onStart = { stage = MissionStage.VIDEO })
            MissionStage.VIDEO -> VideoStage(videoAsset = part.videoAsset, onPlaybackEnded = { stage = MissionStage.CARD })
            MissionStage.CARD -> CardStage(quaAsset = part.quaAsset, onAnswer = { onAnswer(partId) })
        }
    }
}

@Composable
private fun IntroStage(introLine: String, onContinue: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Card {
            Text(introLine, modifier = Modifier.padding(24.dp), style = MaterialTheme.typography.titleMedium)
        }
        Button(onClick = onContinue, modifier = Modifier.padding(top = 24.dp)) { Text("繼續") }
    }
}

@Composable
private fun TitleStage(titleAsset: String, onStart: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "start_btn_breathing")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "start_btn_scale",
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(bottom = 96.dp),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painter = painterResource(id = titleAssetResId(titleAsset)), contentDescription = "關卡標題")
        Box(modifier = Modifier.padding(top = 48.dp)) {
            Image(
                painter = painterResource(id = R.drawable.start_btn),
                contentDescription = "開始",
                modifier = Modifier
                    .scale(scale)
                    .clickable { onStart() },
            )
        }
    }
}

@Composable
private fun VideoStage(videoAsset: String, onPlaybackEnded: () -> Unit) {
    val context = LocalContext.current
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri("android.resource://${context.packageName}/${videoAssetResId(videoAsset)}"))
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(Unit) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    exoPlayer.pause()
                    onPlaybackEnded()
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx -> PlayerView(ctx).apply { player = exoPlayer; useController = false } },
    )
}

@Composable
private fun CardStage(quaAsset: String, onAnswer: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Card(shape = RoundedCornerShape(12.dp)) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Image(
                    painter = painterResource(id = quaAssetResId(quaAsset)),
                    contentDescription = "情境圖",
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.FillWidth,
                )
                Button(onClick = onAnswer, modifier = Modifier.fillMaxWidth()) { Text("作答") }
            }
        }
    }
}

private fun titleAssetResId(assetName: String): Int = when (assetName) {
    "part1_title" -> R.drawable.part1_title
    "part2_title" -> R.drawable.part2_title
    "part3_title" -> R.drawable.part3_title
    else -> R.drawable.part1_title
}

private fun quaAssetResId(assetName: String): Int = when (assetName) {
    "part1_qua" -> R.drawable.part1_qua
    "part2_qua" -> R.drawable.part2_qua
    "part3_qua" -> R.drawable.part3_qua
    else -> R.drawable.part1_qua
}

private fun videoAssetResId(assetName: String): Int = when (assetName) {
    "part1_video" -> R.raw.part1_video
    "part2_video" -> R.raw.part2_video
    "part3_video" -> R.raw.part3_video
    else -> R.raw.part1_video
}
```

- [x] **Step 2: Verify it compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: `BUILD SUCCESSFUL` for this file (the `part*_title`/`part*_qua`/`part*_video` drawables/raw assets already exist in `res/`, per the repo's current git status).

- [x] **Step 3: Commit**

```bash
git add app/src/main/java/com/example/finmaze/ui/mission/MissionScreen.kt
git commit -m "feat: add MissionScreen with intro line, breathing start button, video and question card"
```

---

## Task 24: AnalysisViewModel + AnalysisScreen

**Files:**
- Create: `app/src/main/java/com/example/finmaze/ui/analysis/AnalysisViewModel.kt`
- Create: `app/src/main/java/com/example/finmaze/ui/analysis/AnalysisScreen.kt`
- Test: `app/src/test/java/com/example/finmaze/ui/analysis/AnalysisViewModelTest.kt`

**Interfaces:**
- Consumes: `FinMazeAiService`/`AnswerRecord` (Task 12), `PersonalityReport`/`UserProfile` (Tasks 3, 6), `PersonalityFallback` (Task 13), `BlueLmException` (existing), `SessionViewModel`/`SessionState` (Task 10), `DisclaimerBlock` (existing), `BlueLmFinMazeAiService`/`NetworkModule` (Task 14 / existing).
- Produces: `sealed interface AnalysisUiState { data object Loading; data class Success(val report: PersonalityReport); data class Error(val message: String) }`; `class AnalysisViewModel(answers: List<AnswerRecord>, profile: UserProfile, service: FinMazeAiService) : ViewModel() { val uiState: StateFlow<AnalysisUiState>; fun retry(); fun useFallback() }`; `@Composable fun AnalysisScreen(sessionViewModel: SessionViewModel, onBackToLevels: () -> Unit)`. Consumed by Task 25 (`FinMazeApp`). This replaces `ReportScreen`.

- [x] **Step 1: Write the failing test**

Create `app/src/test/java/com/example/finmaze/ui/analysis/AnalysisViewModelTest.kt`:

```kotlin
package com.example.finmaze.ui.analysis

import com.example.finmaze.domain.AnswerRecord
import com.example.finmaze.domain.BlueLmException
import com.example.finmaze.domain.FinMazeAiService
import com.example.finmaze.domain.PersonalityFallback
import com.example.finmaze.domain.model.ConceptLesson
import com.example.finmaze.domain.model.EducationLevel
import com.example.finmaze.domain.model.PersonalityReport
import com.example.finmaze.domain.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class FakeFinMazeAiService(
    private val analyzeResult: Result<PersonalityReport>,
) : FinMazeAiService {
    var callCount = 0
        private set

    override suspend fun explain(partId: String, optionId: String, profile: UserProfile): Result<ConceptLesson> {
        throw UnsupportedOperationException("not used in this test")
    }

    override suspend fun analyze(answers: List<AnswerRecord>, profile: UserProfile): Result<PersonalityReport> {
        callCount++
        return analyzeResult
    }
}

class AnalysisViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val profile = UserProfile(age = 20, occupation = "學生", education = EducationLevel.COLLEGE)
    private val answers = listOf(
        AnswerRecord("part1", "C"),
        AnswerRecord("part2", "C"),
        AnswerRecord("part3", "C"),
    )

    @Test
    fun `starts loading then becomes Success when the service succeeds`() = runTest {
        val report = PersonalityReport(personality = "你是守护者", knowledgeAdvice = "持续查证")
        val service = FakeFinMazeAiService(Result.success(report))

        val vm = AnalysisViewModel(answers = answers, profile = profile, service = service)

        assertEquals(AnalysisUiState.Success(report), vm.uiState.value)
        assertEquals(1, service.callCount)
    }

    @Test
    fun `becomes Error with the BlueLmException message when the service fails`() = runTest {
        val service = FakeFinMazeAiService(Result.failure(BlueLmException.QuotaExceeded))

        val vm = AnalysisViewModel(answers = answers, profile = profile, service = service)

        val state = vm.uiState.value
        assertTrue(state is AnalysisUiState.Error)
        assertEquals("今日 AI 用量已達上限,請明日再試,或查看基本說明。", (state as AnalysisUiState.Error).message)
    }

    @Test
    fun `retry calls the service again`() = runTest {
        val service = FakeFinMazeAiService(Result.failure(BlueLmException.Unknown))
        val vm = AnalysisViewModel(answers, profile, service)

        vm.retry()

        assertEquals(2, service.callCount)
    }

    @Test
    fun `useFallback produces Success from the shared PersonalityFallback copy without calling the service again`() = runTest {
        val service = FakeFinMazeAiService(Result.failure(BlueLmException.NoPermission))
        val vm = AnalysisViewModel(answers, profile, service)

        vm.useFallback()

        val state = vm.uiState.value
        assertTrue(state is AnalysisUiState.Success)
        val report = (state as AnalysisUiState.Success).report
        assertEquals(PersonalityFallback.PERSONALITY, report.personality)
        assertEquals(PersonalityFallback.ADVICE, report.knowledgeAdvice)
        assertEquals(1, service.callCount)
    }
}
```

- [x] **Step 2: Run test to verify it fails**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.ui.analysis.AnalysisViewModelTest"`
Expected: FAIL — `AnalysisViewModel`/`AnalysisUiState` unresolved.

- [x] **Step 3: Create AnalysisViewModel.kt**

```kotlin
package com.example.finmaze.ui.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finmaze.domain.AnswerRecord
import com.example.finmaze.domain.BlueLmException
import com.example.finmaze.domain.FinMazeAiService
import com.example.finmaze.domain.PersonalityFallback
import com.example.finmaze.domain.model.PersonalityReport
import com.example.finmaze.domain.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AnalysisUiState {
    data object Loading : AnalysisUiState
    data class Success(val report: PersonalityReport) : AnalysisUiState
    data class Error(val message: String) : AnalysisUiState
}

class AnalysisViewModel(
    private val answers: List<AnswerRecord>,
    private val profile: UserProfile,
    private val service: FinMazeAiService,
) : ViewModel() {

    private val _uiState = MutableStateFlow<AnalysisUiState>(AnalysisUiState.Loading)
    val uiState: StateFlow<AnalysisUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun retry() = load()

    fun useFallback() {
        _uiState.value = AnalysisUiState.Success(
            PersonalityReport(personality = PersonalityFallback.PERSONALITY, knowledgeAdvice = PersonalityFallback.ADVICE)
        )
    }

    private fun load() {
        _uiState.value = AnalysisUiState.Loading
        viewModelScope.launch {
            val result = service.analyze(answers, profile)
            _uiState.value = result.fold(
                onSuccess = { AnalysisUiState.Success(it) },
                onFailure = { throwable ->
                    val message = (throwable as? BlueLmException)?.message ?: "發生未知錯誤,請重試。"
                    AnalysisUiState.Error(message)
                },
            )
        }
    }
}
```

- [x] **Step 4: Run test to verify it passes**

Run: `./gradlew testDebugUnitTest --tests "com.example.finmaze.ui.analysis.AnalysisViewModelTest"`
Expected: PASS.

- [x] **Step 5: Create AnalysisScreen.kt**

```kotlin
package com.example.finmaze.ui.analysis

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.finmaze.data.BlueLmFinMazeAiService
import com.example.finmaze.data.remote.NetworkModule
import com.example.finmaze.domain.AnswerRecord
import com.example.finmaze.domain.model.PersonalityReport
import com.example.finmaze.state.SessionViewModel
import com.example.finmaze.ui.components.DisclaimerBlock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisScreen(
    sessionViewModel: SessionViewModel,
    onBackToLevels: () -> Unit,
) {
    val sessionState by sessionViewModel.state.collectAsStateWithLifecycle()
    val profile = sessionState.profile ?: return
    val answers = sessionState.decisions.map { (partId, optionId) -> AnswerRecord(partId, optionId) }
    val cachedReport = sessionState.personality

    val service = remember { BlueLmFinMazeAiService(NetworkModule.api) }
    val viewModel = viewModel<AnalysisViewModel>(
        factory = viewModelFactory {
            initializer { AnalysisViewModel(answers, profile, service) }
        }
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("你的金融人格分析") }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            when {
                cachedReport != null -> AnalysisContent(cachedReport, onBackToLevels)
                else -> when (val state = uiState) {
                    is AnalysisUiState.Loading -> {
                        CircularProgressIndicator()
                        Text("AI 正在分析你的金融人格...", style = MaterialTheme.typography.bodyLarge)
                    }

                    is AnalysisUiState.Error -> {
                        Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(onClick = viewModel::retry) { Text("重試") }
                            OutlinedButton(onClick = viewModel::useFallback) { Text("查看基本說明") }
                        }
                    }

                    is AnalysisUiState.Success -> {
                        sessionViewModel.setPersonality(state.report)
                        AnalysisContent(state.report, onBackToLevels)
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalysisContent(report: PersonalityReport, onBackToLevels: () -> Unit) {
    Text("金融人格特質", style = MaterialTheme.typography.titleLarge)
    Text(report.personality, style = MaterialTheme.typography.bodyLarge)
    Text("金融知識建議", style = MaterialTheme.typography.titleLarge)
    Text(report.knowledgeAdvice, style = MaterialTheme.typography.bodyLarge)
    DisclaimerBlock()
    Button(onClick = onBackToLevels, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text("回到關卡列表")
    }
}
```

- [x] **Step 6: Verify it compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: `BUILD SUCCESSFUL` for this file.

- [x] **Step 7: Commit**

```bash
git add app/src/main/java/com/example/finmaze/ui/analysis/AnalysisViewModel.kt app/src/main/java/com/example/finmaze/ui/analysis/AnalysisScreen.kt app/src/test/java/com/example/finmaze/ui/analysis/AnalysisViewModelTest.kt
git commit -m "feat: add AnalysisScreen replacing ReportScreen with AI personality analysis"
```

---

## Task 25: FinMazeApp rewrite (wire the full v0.3 NavHost)

**Files:**
- Modify: `app/src/main/java/com/example/finmaze/FinMazeApp.kt`

**Interfaces:**
- Consumes: `FinMazeDestinations` (Task 11), `HomeScreen` (Task 16), `LevelListScreen` (Task 17), `MapScreen` (Task 18), `ARNavScreen` (Task 21), `MissionScreen` (Task 23), `QuestionScreen` (Task 22), `AnalysisScreen` (Task 24), `SessionViewModel` (Task 10).
- Produces: `@Composable fun FinMazeApp(sessionViewModel: SessionViewModel = viewModel())`, same signature as before. `MainActivity.kt` already calls `FinMazeApp()` with no arguments and needs no changes.

Every prior screen task's Interfaces section calls this "Task 24" or "Task 25" (`FinMazeApp`) inconsistently — this is that task, regardless of which number earlier sections cited. This is the task that makes the module compile end-to-end again after Task 15 deleted the v0.2 screens `FinMazeApp.kt` was still wired to. No unit test: navigation graphs are not unit-tested anywhere in this codebase (see Task 16's rationale for why Composable screens aren't either). Verified manually in Task 26.

- [x] **Step 1: Rewrite FinMazeApp.kt**

Replace the entire contents of `app/src/main/java/com/example/finmaze/FinMazeApp.kt` with:

```kotlin
package com.example.finmaze

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.finmaze.navigation.FinMazeDestinations
import com.example.finmaze.state.SessionViewModel
import com.example.finmaze.ui.analysis.AnalysisScreen
import com.example.finmaze.ui.arnav.ARNavScreen
import com.example.finmaze.ui.home.HomeScreen
import com.example.finmaze.ui.levels.LevelListScreen
import com.example.finmaze.ui.map.MapScreen
import com.example.finmaze.ui.mission.MissionScreen
import com.example.finmaze.ui.question.QuestionScreen

@Composable
fun FinMazeApp(sessionViewModel: SessionViewModel = viewModel()) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = FinMazeDestinations.HOME) {
        composable(FinMazeDestinations.HOME) {
            HomeScreen(
                onStart = { profile ->
                    sessionViewModel.setProfile(profile)
                    navController.navigate(FinMazeDestinations.LEVELS)
                }
            )
        }
        composable(FinMazeDestinations.LEVELS) {
            LevelListScreen(
                onLevelSelected = { levelId ->
                    sessionViewModel.enterLevel(levelId)
                    navController.navigate(FinMazeDestinations.MAP)
                }
            )
        }
        composable(FinMazeDestinations.MAP) {
            MapScreen(
                sessionViewModel = sessionViewModel,
                onOpenArNav = { partId -> navController.navigate(FinMazeDestinations.arnavRoute(partId)) },
            )
        }
        composable(FinMazeDestinations.ARNAV) { backStackEntry ->
            val partId = backStackEntry.arguments?.getString("partId").orEmpty()
            ARNavScreen(
                partId = partId,
                onArrived = { arrivedPartId -> navController.navigate(FinMazeDestinations.missionRoute(arrivedPartId)) },
                onBackToMap = { navController.popBackStack() },
            )
        }
        composable(FinMazeDestinations.MISSION) { backStackEntry ->
            val partId = backStackEntry.arguments?.getString("partId").orEmpty()
            MissionScreen(
                partId = partId,
                onAnswer = { answeredPartId -> navController.navigate(FinMazeDestinations.questionRoute(answeredPartId)) },
            )
        }
        composable(FinMazeDestinations.QUESTION) { backStackEntry ->
            val partId = backStackEntry.arguments?.getString("partId").orEmpty()
            QuestionScreen(
                partId = partId,
                sessionViewModel = sessionViewModel,
                onNextPart = { navController.popBackStack(FinMazeDestinations.MAP, inclusive = false) },
                onGoToAnalysis = {
                    navController.navigate(FinMazeDestinations.ANALYSIS) {
                        popUpTo(FinMazeDestinations.MAP) { inclusive = true }
                    }
                },
            )
        }
        composable(FinMazeDestinations.ANALYSIS) {
            AnalysisScreen(
                sessionViewModel = sessionViewModel,
                onBackToLevels = {
                    sessionViewModel.reset()
                    navController.navigate(FinMazeDestinations.LEVELS) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }
    }
}
```

- [x] **Step 2: Verify the whole module compiles and unit tests pass**

Run: `./gradlew testDebugUnitTest`
Expected: `BUILD SUCCESSFUL`, all tests from Tasks 2-24 pass. This is the first point in the plan where the full module (not just one file) must compile clean — if it doesn't, `grep -rn` for any leftover references to deleted v0.2 types (`NodeStatus`, `MissionNode`, `RiskLevel`, `RiskExplanation`, `ScenarioContent`, `AgeGroup`, `FinanceLevel`) or old destinations (`SCENARIO`, `CARD`, `REPORT`, `BACKPACK`, `scenarioRoute`, `cardRoute`) across `app/src/main` and `app/src/test`, and fix them before proceeding.

- [x] **Step 3: Commit**

```bash
git add app/src/main/java/com/example/finmaze/FinMazeApp.kt
git commit -m "feat: wire FinMazeApp NavHost across home/levels/map/arnav/mission/question/analysis"
```

---

## Task 26: Manual on-device verification

**Files:** None — this task runs the app on a real device or emulator and records the outcome; it makes no code changes unless a defect is found, in which case fix it in the file(s) at fault and re-verify from Step 1.

**Interfaces:** None. This is the "on-device smoke test" referenced by Tasks 14, 16, 18 (implicitly via Task 17/18's screens), 20, 21, 23, 25 as the final verification step for everything that cannot be exercised by a JVM unit test (CameraX preview, Media3 playback, `SensorManager`/`FusedLocationProviderClient`, osmdroid map rendering, and the live BlueLM network call).

- [ ] **Step 1: Build and install a debug build on a real device (emulators cannot exercise the camera/rotation-vector sensor/GPS realistically)**

Run: `./gradlew installDebug`

- [ ] **Step 2: Walk the full golden path and confirm each item**

- [ ] Home: age slider, occupation and education selectors all work; "開始" stays disabled until occupation and education are both picked.
- [ ] Levels: only level 1 ("大學生活系列之一：初入社會") is tappable; levels 2-3 show locked state and do not navigate.
- [ ] Map: location permission prompt appears; after granting, player marker and 3 part markers render; part 1 marker shows the TARGET icon, parts 2-3 show LOCKED; marker icon size visibly changes when pinch-zooming.
- [ ] Tapping the LOCKED part2/part3 markers shows the "請先完成前一個地點" dialog and does not navigate.
- [ ] Tapping the TARGET part1 marker opens AR nav: camera permission prompt appears; after granting, camera preview shows behind a rotating arrow; distance-to-target label updates; the debug "模擬抵達" button is visible (debug build) and triggers arrival.
- [ ] Arriving (or simulating arrival) navigates to Mission: intro line → tap "繼續" → title image with a breathing "開始" button → tap it → video plays to completion → question card (`part1_qua.png`) appears → tap "作答".
- [ ] Question: A/B/C options shown without spoiling which is safest; picking one shows a loading spinner, then either the AI-generated explanation + "學習建議" + disclaimer, or (on forced network failure — e.g. airplane mode) an error state with working "重試" and "查看基本說明" buttons; "查看基本說明" shows the hand-authored fallback copy from `QuestionContent`.
- [ ] After part 1's lesson, "前往下一個地點" returns to the map with part1 now COMPLETED and part2 now TARGET; repeat the AR nav → mission → question loop for part2 and part3.
- [ ] After part 3's lesson, the button reads "前往 AI 分析" and navigates to Analysis instead.
- [ ] Analysis: loading spinner, then either the AI-generated 金融人格特質/金融知識建議 + disclaimer, or the same retry/fallback error pattern as Question, using `PersonalityFallback`'s copy.
- [ ] "回到關卡列表" resets the session (back at Levels, only level 1 unlocked again) and re-entering level 1 restarts from part1 TARGET.
- [ ] Denying the camera permission on AR nav/Mission does not crash — screen falls back to a plain background per SPEC §9.
- [ ] Denying the location permission on Map does not crash — map still renders without the player marker.

- [ ] **Step 3: Record the result**

If every item passes, the MVP loop (`home → levels → map → AR nav → mission → question → analysis`) is confirmed working end-to-end on-device — no commit needed for this task. If any item fails, fix the responsible file, re-run `./gradlew testDebugUnitTest`, re-run this task's Step 1-2, and commit the fix with a message describing what broke (e.g. `fix: <what was wrong>`).

---
