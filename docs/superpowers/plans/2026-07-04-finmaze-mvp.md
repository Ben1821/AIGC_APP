# FinMaze MVP v2 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the FinMaze MVP v2 Android app end-to-end per `SPEC.md`: Home → Map (3 逢甲校園 nodes) → Scenario → Knowledge Card (BlueLM AI) → Report, with Backpack as a secondary path, styled with the Waypoint design system.

**Architecture:** Single-Activity Jetpack Compose app, MVVM, in-memory `SessionState` shared across screens via a `ViewModel` created once at the `NavHost` call site, Compose Navigation for routing, Retrofit + OkHttp + kotlinx.serialization for the BlueLM call, osmdroid wrapped in `AndroidView` for the map.

**Tech Stack:** Kotlin 2.2.10, Jetpack Compose (BOM 2026.02.01), Navigation Compose 2.9.8, Retrofit 3.0.0 + OkHttp 5.4.0 + kotlinx-serialization-json 1.9.0, osmdroid-android 6.1.20, play-services-location 21.4.0, JUnit4 + kotlinx-coroutines-test 1.11.0.

## Global Constraints

- `minSdk = 26`, `targetSdk = 36` (SPEC §2, D1) — do not lower.
- No database, no DataStore, no persistence of any kind — app state resets on process death (SPEC §2).
- Model name is fixed to `Doubao-Seed-2.0-pro` — never change it (SPEC §0 "其他已自行處理").
- `request_id` is the default query param name; on BlueLM error code `1001` retry once with `requestId` instead (SPEC §7.5 / BlueLM_API_Reference.md).
- `BLUELM_APP_KEY` lives only in `local.properties` → `BuildConfig`, never hard-coded, never committed with a real value.
- No身分證/銀行帳號/姓名/電話/Email input fields anywhere in the UI (SPEC §8).
- Location is single-shot read only — no background location, no tracking, no persistence (SPEC §8).
- Colors, type, and component shape must come from the Waypoint design system tokens defined in Task 2 — no ad-hoc hex values in screen code.
- Risk level (`HIGH`/`MEDIUM`/`SAFE`) must never be visible before the user picks an option in `ScenarioScreen` (SPEC §5.3, Waypoint anti-pattern C-08).
- **Test scope for this plan:** domain models, `ScenarioContent`, `SessionState` reducers, prompt building, response parsing, and BlueLM error mapping are pure Kotlin and get JUnit tests (TDD). Compose screens (Home/Map/Scenario/Card/Backpack/Report) and the osmdroid integration are UI-only, have no meaningful pure-logic to unit test in an MVP timeline, and are instead verified by `./gradlew :app:compileDebugKotlin` (or `assembleDebug`) plus the manual verification steps written into each of those tasks — this mirrors the "驗證方式" SPEC itself specifies in §10.

---

### Task 1: Gradle dependencies, manifest permissions, BuildConfig key

**Files:**
- Modify: `gradle/libs.versions.toml`
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/AndroidManifest.xml`
- Modify: `local.properties`

**Interfaces:**
- Produces: `BuildConfig.BLUELM_APP_KEY: String`, consumed by Task 8's `NetworkModule`.

- [ ] **Step 1: Add new version catalog entries**

Replace the `[versions]` block in `gradle/libs.versions.toml` with:

```toml
[versions]
agp = "9.2.1"
coreKtx = "1.10.1"
junit = "4.13.2"
junitVersion = "1.1.5"
espressoCore = "3.5.1"
lifecycleRuntimeKtx = "2.11.0"
lifecycleViewmodelCompose = "2.11.0"
lifecycleRuntimeCompose = "2.11.0"
activityCompose = "1.8.0"
kotlin = "2.2.10"
composeBom = "2026.02.01"
navigationCompose = "2.9.8"
retrofit = "3.0.0"
okhttp = "5.4.0"
kotlinxSerializationJson = "1.9.0"
kotlinxCoroutines = "1.11.0"
osmdroid = "6.1.20"
playServicesLocation = "21.4.0"
```

Append these entries to the `[libraries]` block (keep the existing ones):

```toml
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycleViewmodelCompose" }
androidx-lifecycle-runtime-compose = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycleRuntimeCompose" }
androidx-navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }
retrofit-core = { group = "com.squareup.retrofit2", name = "retrofit", version.ref = "retrofit" }
retrofit-converter-kotlinx-serialization = { group = "com.squareup.retrofit2", name = "converter-kotlinx-serialization", version.ref = "retrofit" }
okhttp-core = { group = "com.squareup.okhttp3", name = "okhttp", version.ref = "okhttp" }
okhttp-logging-interceptor = { group = "com.squareup.okhttp3", name = "logging-interceptor", version.ref = "okhttp" }
kotlinx-serialization-json = { group = "org.jetbrains.kotlinx", name = "kotlinx-serialization-json", version.ref = "kotlinxSerializationJson" }
kotlinx-coroutines-test = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-test", version.ref = "kotlinxCoroutines" }
osmdroid-android = { group = "org.osmdroid", name = "osmdroid-android", version.ref = "osmdroid" }
play-services-location = { group = "com.google.android.gms", name = "play-services-location", version.ref = "playServicesLocation" }
```

Append this entry to the `[plugins]` block:

```toml
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
```

- [ ] **Step 2: Update `app/build.gradle.kts`**

Replace the full file with:

```kotlin
import java.util.Properties

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use { load(it) }
    }
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.example.finmaze"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.finmaze"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField(
            "String",
            "BLUELM_APP_KEY",
            "\"${localProperties.getProperty("BLUELM_APP_KEY", "")}\""
        )
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.retrofit.core)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.osmdroid.android)
    implementation(libs.play.services.location)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
```

- [ ] **Step 3: Add permissions to the manifest**

In `app/src/main/AndroidManifest.xml`, add these three lines directly under the `<manifest ...>` opening tag, before `<application`:

```xml
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
    <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
    <uses-permission android:name="android.permission.INTERNET" />
```

- [ ] **Step 4: Add the AppKey placeholder to `local.properties`**

Append this line to `local.properties` (do not touch `sdk.dir`):

```properties
BLUELM_APP_KEY=REPLACE_WITH_REAL_BLUELM_APPKEY
```

- [ ] **Step 5: Verify the project still builds**

Run: `./gradlew :app:assembleDebug`
Expected: `BUILD SUCCESSFUL`. The first run will download the new dependencies (Retrofit, OkHttp, osmdroid, play-services-location, navigation-compose) — expect it to take longer than usual.

- [ ] **Step 6: Commit**

```bash
git add gradle/libs.versions.toml app/build.gradle.kts app/src/main/AndroidManifest.xml local.properties
git commit -m "build: add networking, navigation, map and location dependencies"
```

---

### Task 2: Waypoint design tokens (color, type, theme)

**Files:**
- Modify: `app/src/main/java/com/example/finmaze/ui/theme/Color.kt`
- Modify: `app/src/main/java/com/example/finmaze/ui/theme/Type.kt`
- Modify: `app/src/main/java/com/example/finmaze/ui/theme/Theme.kt`
- Create: `app/src/main/java/com/example/finmaze/ui/theme/ExtendedColors.kt`
- Font assets already placed at `app/src/main/res/font/manrope_medium.ttf`, `manrope_bold.ttf`, `manrope_extrabold.ttf` (static instances cut from the Manrope variable font).

**Interfaces:**
- Produces: `FinMazeTheme { content }` composable (unchanged name/signature, now Waypoint-colored, no dynamic-color param); `FinMazeExtendedTheme.colors` accessor of type `FinMazeExtendedColors`, consumed by every later screen task for risk/node/semantic colors.

- [ ] **Step 1: Replace `Color.kt` with the Waypoint token constants**

```kotlin
package com.example.finmaze.ui.theme

import androidx.compose.ui.graphics.Color

// ---- Light ----
val LightPrimary = Color(0xFF0F6F63)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFC9EFE6)
val LightOnPrimaryContainer = Color(0xFF003D33)

val LightSecondary = Color(0xFF8A5B00)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFFDFA6)
val LightOnSecondaryContainer = Color(0xFF2B1C00)

val LightTertiary = Color(0xFF0B6B57)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFD9F0EA)
val LightOnTertiaryContainer = Color(0xFF0B6B57)

val LightBackground = Color(0xFFF6FAF8)
val LightOnBackground = Color(0xFF10221E)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF10221E)
val LightSurfaceVariant = Color(0xFFE7EFEC)
val LightOnSurfaceVariant = Color(0xFF4B5A56)
val LightOutline = Color(0xFFB9C7C2)
val LightOutlineVariant = Color(0xFFDCE6E2)

val LightError = Color(0xFFB3261E)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFF9DEDC)
val LightOnErrorContainer = Color(0xFF410E0B)

// ---- Dark ----
val DarkPrimary = Color(0xFF7BD9C9)
val DarkOnPrimary = Color(0xFF00382F)
val DarkPrimaryContainer = Color(0xFF00544A)
val DarkOnPrimaryContainer = Color(0xFFA6F2E3)

val DarkSecondary = Color(0xFFFFC24B)
val DarkOnSecondary = Color(0xFF402D06)
val DarkSecondaryContainer = Color(0xFF5C4000)
val DarkOnSecondaryContainer = Color(0xFFFFE1A6)

val DarkTertiary = Color(0xFF7BE0C4)
val DarkOnTertiary = Color(0xFF0E332B)
val DarkTertiaryContainer = Color(0xFF0E332B)
val DarkOnTertiaryContainer = Color(0xFF7BE0C4)

val DarkBackground = Color(0xFF0E1917)
val DarkOnBackground = Color(0xFFE7F3F0)
val DarkSurface = Color(0xFF16211F)
val DarkOnSurface = Color(0xFFE7F3F0)
val DarkSurfaceVariant = Color(0xFF22302D)
val DarkOnSurfaceVariant = Color(0xFFAAB9B5)
val DarkOutline = Color(0xFF465451)
val DarkOutlineVariant = Color(0xFF2B3835)

val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF601410)
val DarkErrorContainer = Color(0xFF601410)
val DarkOnErrorContainer = Color(0xFFFFB4AB)
```

- [ ] **Step 2: Create `ExtendedColors.kt` for risk / node-status / semantic tokens not covered by Material3's `ColorScheme`**

```kotlin
package com.example.finmaze.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class FinMazeExtendedColors(
    val riskHighBg: Color,
    val riskHighFg: Color,
    val riskMediumBg: Color,
    val riskMediumFg: Color,
    val riskSafeBg: Color,
    val riskSafeFg: Color,
    val nodeLockedBg: Color,
    val nodeLockedFg: Color,
    val nodeUnlockedBg: Color,
    val nodeUnlockedFg: Color,
    val nodeCompletedBg: Color,
    val nodeCompletedFg: Color,
    val successBg: Color,
    val successFg: Color,
    val warningBg: Color,
    val warningFg: Color,
    val infoBg: Color,
    val infoFg: Color,
)

val LightExtendedColors = FinMazeExtendedColors(
    riskHighBg = Color(0xFFFDE7E7), riskHighFg = Color(0xFF7A1315),
    riskMediumBg = Color(0xFFFCEFC9), riskMediumFg = Color(0xFF5A3D02),
    riskSafeBg = Color(0xFFDCF3E7), riskSafeFg = Color(0xFF0B5A3B),
    nodeLockedBg = Color(0xFFE4E7E6), nodeLockedFg = Color(0xFF5B6B67),
    nodeUnlockedBg = Color(0xFFFFF3D6), nodeUnlockedFg = Color(0xFF8A5B00),
    nodeCompletedBg = Color(0xFFD9F0EA), nodeCompletedFg = Color(0xFF0B6B57),
    successBg = Color(0xFFCDF2DD), successFg = Color(0xFF04371F),
    warningBg = Color(0xFFFFE9BE), warningFg = Color(0xFF2B1C00),
    infoBg = Color(0xFFD8E8FB), infoFg = Color(0xFF062B4C),
)

val DarkExtendedColors = FinMazeExtendedColors(
    riskHighBg = Color(0xFF4A1113), riskHighFg = Color(0xFFFFDAD9),
    riskMediumBg = Color(0xFF402D06), riskMediumFg = Color(0xFFFFE1A6),
    riskSafeBg = Color(0xFF0B3D28), riskSafeFg = Color(0xFFB7F0D6),
    nodeLockedBg = Color(0xFF2A3532), nodeLockedFg = Color(0xFF9FB0AC),
    nodeUnlockedBg = Color(0xFF3D2E08), nodeUnlockedFg = Color(0xFFFFD37A),
    nodeCompletedBg = Color(0xFF0E332B), nodeCompletedFg = Color(0xFF7BE0C4),
    successBg = Color(0xFF0B3D26), successFg = Color(0xFF9BE7B9),
    warningBg = Color(0xFF402D06), warningFg = Color(0xFFFFCE7A),
    infoBg = Color(0xFF06355E), infoFg = Color(0xFFA8CFFF),
)

val LocalFinMazeExtendedColors = staticCompositionLocalOf { LightExtendedColors }
```

- [ ] **Step 3: Replace `Type.kt` with the Manrope + system-CJK typography**

```kotlin
package com.example.finmaze.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.finmaze.R

// Latin/数字/品牌用字重——中文一律吃 FontFamily.Default 系統字型(見 Waypoint 設計系統 §03 說明)
val Manrope = FontFamily(
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_bold, FontWeight.Bold),
    Font(R.font.manrope_extrabold, FontWeight.ExtraBold),
)

val Typography = Typography(
    displayLarge = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 48.sp, lineHeight = 52.sp, letterSpacing = (-0.02).sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 26.sp, letterSpacing = 0.2.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = Manrope, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp),
)
```

- [ ] **Step 4: Replace `Theme.kt`**

```kotlin
package com.example.finmaze.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary, onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer, onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary, onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer, onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary, onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer, onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBackground, onBackground = LightOnBackground,
    surface = LightSurface, onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant, onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline, outlineVariant = LightOutlineVariant,
    error = LightError, onError = LightOnError,
    errorContainer = LightErrorContainer, onErrorContainer = LightOnErrorContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary, onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer, onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary, onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer, onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary, onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer, onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground, onBackground = DarkOnBackground,
    surface = DarkSurface, onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant, onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline, outlineVariant = DarkOutlineVariant,
    error = DarkError, onError = DarkOnError,
    errorContainer = DarkErrorContainer, onErrorContainer = DarkOnErrorContainer,
)

@Composable
fun FinMazeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalFinMazeExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

object FinMazeExtendedTheme {
    val colors: FinMazeExtendedColors
        @Composable get() = LocalFinMazeExtendedColors.current
}
```

- [ ] **Step 5: Verify it compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/finmaze/ui/theme
git commit -m "feat: apply Waypoint design tokens (color, type, extended colors)"
```

---

### Task 3: Domain models

**Files:**
- Create: `app/src/main/java/com/example/finmaze/domain/model/UserProfile.kt`
- Create: `app/src/main/java/com/example/finmaze/domain/model/RiskLevel.kt`
- Create: `app/src/main/java/com/example/finmaze/domain/model/NodeStatus.kt`
- Create: `app/src/main/java/com/example/finmaze/domain/model/MissionNode.kt`
- Create: `app/src/main/java/com/example/finmaze/domain/model/RiskExplanation.kt`
- Test: `app/src/test/java/com/example/finmaze/domain/model/DomainModelsTest.kt`

**Interfaces:**
- Produces: `AgeGroup`, `FinanceLevel`, `UserProfile(ageGroup, financeLevel)`, `RiskLevel` (`HIGH`/`MEDIUM`/`SAFE`, each with a `label: String`), `NodeStatus` (`LOCKED`/`UNLOCKED`/`COMPLETED`), `MissionNode(id, title, latitude, longitude, order, scenarioId)`, `RiskExplanation(scenarioId, riskLevel, explanation, advice)`. All consumed by every later task.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.example.finmaze.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DomainModelsTest {

    @Test
    fun `AgeGroup has exactly the four SPEC options`() {
        assertEquals(
            listOf(AgeGroup.HIGH_SCHOOL, AgeGroup.UNDERGRADUATE, AgeGroup.GRADUATE, AgeGroup.OTHER),
            AgeGroup.entries
        )
    }

    @Test
    fun `FinanceLevel has exactly the three SPEC options`() {
        assertEquals(
            listOf(FinanceLevel.BEGINNER, FinanceLevel.INTERMEDIATE, FinanceLevel.ADVANCED),
            FinanceLevel.entries
        )
    }

    @Test
    fun `RiskLevel exposes a display label for each of the three levels`() {
        assertEquals("高風險", RiskLevel.HIGH.label)
        assertEquals("中風險", RiskLevel.MEDIUM.label)
        assertEquals("正確示範", RiskLevel.SAFE.label)
    }

    @Test
    fun `MissionNode is a plain data holder`() {
        val node = MissionNode(
            id = "node_night_market",
            title = "逢甲夜市・打工陷阱",
            latitude = 24.1804,
            longitude = 120.6459,
            order = 1,
            scenarioId = "scenario_night_market_job_scam",
        )
        assertEquals(1, node.order)
        assertEquals(NodeStatus.LOCKED, NodeStatus.entries.first())
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.example.finmaze.domain.model.DomainModelsTest"`
Expected: FAIL — compilation error, none of the types exist yet.

- [ ] **Step 3: Create the model files**

`UserProfile.kt`:

```kotlin
package com.example.finmaze.domain.model

enum class AgeGroup(val label: String) {
    HIGH_SCHOOL("高中生"),
    UNDERGRADUATE("大學生"),
    GRADUATE("研究生"),
    OTHER("其他"),
}

enum class FinanceLevel(val label: String) {
    BEGINNER("初級"),
    INTERMEDIATE("中級"),
    ADVANCED("進階"),
}

data class UserProfile(
    val ageGroup: AgeGroup,
    val financeLevel: FinanceLevel,
)
```

`RiskLevel.kt`:

```kotlin
package com.example.finmaze.domain.model

enum class RiskLevel(val label: String) {
    HIGH("高風險"),
    MEDIUM("中風險"),
    SAFE("正確示範"),
}
```

`NodeStatus.kt`:

```kotlin
package com.example.finmaze.domain.model

enum class NodeStatus {
    LOCKED,
    UNLOCKED,
    COMPLETED,
}
```

`MissionNode.kt`:

```kotlin
package com.example.finmaze.domain.model

data class MissionNode(
    val id: String,
    val title: String,
    val latitude: Double,
    val longitude: Double,
    val order: Int,
    val scenarioId: String,
)
```

`RiskExplanation.kt`:

```kotlin
package com.example.finmaze.domain.model

data class RiskExplanation(
    val scenarioId: String,
    val riskLevel: RiskLevel,
    val explanation: String,
    val advice: String,
)
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :app:testDebugUnitTest --tests "com.example.finmaze.domain.model.DomainModelsTest"`
Expected: PASS (4 tests).

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/finmaze/domain/model app/src/test/java/com/example/finmaze/domain/model
git commit -m "feat: add FinMaze domain models"
```

---

### Task 4: ScenarioContent (fixed story content) + MissionNodeRepository

**Files:**
- Create: `app/src/main/java/com/example/finmaze/domain/ScenarioContent.kt`
- Create: `app/src/main/java/com/example/finmaze/domain/MissionNodeRepository.kt`
- Test: `app/src/test/java/com/example/finmaze/domain/ScenarioContentTest.kt`

**Interfaces:**
- Consumes: `RiskLevel`, `MissionNode` (Task 3).
- Produces: `ScenarioContent.byId: Map<String, ScenarioNode>`, `ScenarioNode(scenarioId, storyText, options: List<ScenarioOption>, fallback: Map<String, FallbackExplanation>)`, `ScenarioOption(id, text, riskLevel)`, `FallbackExplanation(explanation, advice)`, `MissionNodeRepository.defaultNodes(): List<MissionNode>` — all consumed by Task 5 (SessionState), Task 9 (RiskExplanationService), Task 11 (ScenarioScreen), Task 12 (KnowledgeCardScreen).

- [ ] **Step 1: Write the failing test**

```kotlin
package com.example.finmaze.domain

import com.example.finmaze.domain.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenarioContentTest {

    @Test
    fun `every scenario has exactly one HIGH, one MEDIUM and one SAFE option`() {
        ScenarioContent.byId.values.forEach { scenario ->
            val levels = scenario.options.map { it.riskLevel }.toSet()
            assertEquals(
                "scenario ${scenario.scenarioId} must expose all three risk levels",
                setOf(RiskLevel.HIGH, RiskLevel.MEDIUM, RiskLevel.SAFE),
                levels
            )
            assertEquals(3, scenario.options.size)
        }
    }

    @Test
    fun `every option has a fallback explanation for AI failure`() {
        ScenarioContent.byId.values.forEach { scenario ->
            scenario.options.forEach { option ->
                assertTrue(
                    "missing fallback for ${scenario.scenarioId}/${option.id}",
                    scenario.fallback.containsKey(option.id)
                )
            }
        }
    }

    @Test
    fun `MissionNodeRepository returns 3 nodes ordered 1 to 3 linked to real scenarios`() {
        val nodes = MissionNodeRepository.defaultNodes()
        assertEquals(3, nodes.size)
        assertEquals(listOf(1, 2, 3), nodes.map { it.order })
        nodes.forEach { node ->
            assertTrue(
                "node ${node.id} references an unknown scenarioId",
                ScenarioContent.byId.containsKey(node.scenarioId)
            )
        }
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.example.finmaze.domain.ScenarioContentTest"`
Expected: FAIL — `ScenarioContent` and `MissionNodeRepository` don't exist yet.

- [ ] **Step 3: Create `ScenarioContent.kt`**

```kotlin
package com.example.finmaze.domain

import com.example.finmaze.domain.model.RiskLevel

data class ScenarioOption(
    val id: String,
    val text: String,
    val riskLevel: RiskLevel,
)

data class FallbackExplanation(
    val explanation: String,
    val advice: String,
)

data class ScenarioNode(
    val scenarioId: String,
    val storyText: String,
    val options: List<ScenarioOption>,
    val fallback: Map<String, FallbackExplanation>,
)

/**
 * 3 個固定情境的完整內容(SPEC §6)。劇情本身不由 AI 生成,只有選項對應的
 * explanation/advice 由 BlueLM 產生;fallback 用於 AI 呼叫失敗時仍能走完流程。
 */
object ScenarioContent {

    private val nightMarket = ScenarioNode(
        scenarioId = "scenario_night_market_job_scam",
        storyText = "【逢甲夜市急聘兼職】同学你好,本店急聘兼职人员,日结现金,时薪 280 元,工作轻松!" +
            "因名额有限,请先加店长 LINE 帮你安排排班,并缴纳 200 元「工作服与培训保证金」,做满 7 天全额退还。" +
            "名额剩 3 位,尽快联系哦!",
        options = listOf(
            ScenarioOption("opt_pay_deposit", "加对方 LINE,转账缴纳 200 元保证金,尽快抢到名额", RiskLevel.HIGH),
            ScenarioOption("opt_ignore", "直接忽略,不加好友也不查证", RiskLevel.MEDIUM),
            ScenarioOption("opt_verify_official", "透过学校就业辅导组或正式征才网站核实该商家与职缺是否存在", RiskLevel.SAFE),
        ),
        fallback = mapOf(
            "opt_pay_deposit" to FallbackExplanation(
                explanation = "此选择风险极高。正规雇主不会要求员工预先支付保证金或培训费才能上工,这是「预收费诈骗」的典型话术。",
                advice = "任何要求「先付款才能开始工作」的兼职邀约,一律先透过学校就业辅导资源查证。",
            ),
            "opt_ignore" to FallbackExplanation(
                explanation = "忽略虽然避免了直接受害,但无法确认商家真伪,也错失了向学校反映、提醒同学的机会。",
                advice = "遇到可疑兼职讯息,主动查证比单纯忽略更能保护自己与他人。",
            ),
            "opt_verify_official" to FallbackExplanation(
                explanation = "做得好。透过学校官方就业辅导管道查证是面对此类邀约最正确的反诈行为。",
                advice = "保持「不预付、先查证」的求职习惯。",
            ),
        ),
    )

    private val dormInvestment = ScenarioNode(
        scenarioId = "scenario_dating_investment_scam",
        storyText = "你透过交友软件认识的「学长」聊了一个月,感情升温后他说:" +
            "「我最近在玩一个虚拟货币平台,每天都稳赚不赔,我带你一起做,你先存 1000 元试试看," +
            "我把出入金截图发给你看」,并附上一个 App 下载连结与一个私人收款账户。",
        options = listOf(
            ScenarioOption("opt_transfer_invest", "相信对方,下载连结并转账 1000 元试单", RiskLevel.HIGH),
            ScenarioOption("opt_ignore", "直接已读不回,不理会也不查证", RiskLevel.MEDIUM),
            ScenarioOption("opt_verify_official", "拒绝转账,并透过 165 反诈骗咨询专线或金融监理机关查询该平台是否合法", RiskLevel.SAFE),
        ),
        fallback = mapOf(
            "opt_transfer_invest" to FallbackExplanation(
                explanation = "此选择风险极高。交友软件认识不久就推荐「稳赚不赔」的投资、要求下载不明 App 或转账到私人账户,是「杀猪盘」的典型套路。",
                advice = "感情与投资应分开判断,任何「稳赚保证」的投资邀约都值得高度怀疑。",
            ),
            "opt_ignore" to FallbackExplanation(
                explanation = "忽略避免了直接受害,但没有进一步查证或举报,可能让其他同学持续受骗。",
                advice = "遇到可疑投资邀约,可透过 165 反诈骗专线查证并协助提醒身边的人。",
            ),
            "opt_verify_official" to FallbackExplanation(
                explanation = "做得好。透过官方反诈骗专线或金融监理机关查证是识别投资诈骗最正确的做法。",
                advice = "保持「天下没有稳赚不赔的投资」的警觉心。",
            ),
        ),
    )

    private val installmentTrap = ScenarioNode(
        scenarioId = "scenario_installment_cash_card_trap",
        storyText = "店员对你说:「同学,这支手机很适合你,现在办我们配合的现金卡,不用负担利息,先享受后付款," +
            "现金卡还能直接刷卡、预借现金应急,手续很快,只要学生证跟身份证就能办理。」",
        options = listOf(
            ScenarioOption("opt_apply_cash_card", "当场办理现金卡分期,觉得反正先享受后付款不用负担利息", RiskLevel.HIGH),
            ScenarioOption("opt_ignore", "直接拒绝离开,不进一步了解利率与合约内容", RiskLevel.MEDIUM),
            ScenarioOption("opt_verify_official", "要求店员提供书面费率与循环利息说明,回去查证合法利率上限后再决定", RiskLevel.SAFE),
        ),
        fallback = mapOf(
            "opt_apply_cash_card" to FallbackExplanation(
                explanation = "此选择风险较高。「先享受后付款、不用负担利息」的说法通常隐藏循环利息、违约金或其他手续费,现场仓促决定容易造成过度消费。",
                advice = "任何分期/信用产品都应索取书面条款,理解实际年化利率后再决定。",
            ),
            "opt_ignore" to FallbackExplanation(
                explanation = "拒绝离开虽然避免了当下风险,但没有完整理解产品条款,下次遇到类似推销仍可能难以判断。",
                advice = "养成主动索取书面费率说明的习惯,即使当下不办理也能学习判断依据。",
            ),
            "opt_verify_official" to FallbackExplanation(
                explanation = "做得好。要求书面条款并回去查证,是理性消费与避免过度负债最正确的做法。",
                advice = "签署任何分期/信贷合约前,务必理解完整费率与还款条件。",
            ),
        ),
    )

    val byId: Map<String, ScenarioNode> = listOf(nightMarket, dormInvestment, installmentTrap)
        .associateBy { it.scenarioId }
}
```

- [ ] **Step 4: Create `MissionNodeRepository.kt`**

```kotlin
package com.example.finmaze.domain

import com.example.finmaze.domain.model.MissionNode

/**
 * 逢甲大學 3 個節點的座標為概略值(SPEC §4.2),非實測 GPS 數據。
 */
object MissionNodeRepository {
    fun defaultNodes(): List<MissionNode> = listOf(
        MissionNode(
            id = "node_night_market",
            title = "逢甲夜市・打工陷阱",
            latitude = 24.1804,
            longitude = 120.6459,
            order = 1,
            scenarioId = "scenario_night_market_job_scam",
        ),
        MissionNode(
            id = "node_library",
            title = "圖書館・投資陷阱",
            latitude = 24.1793,
            longitude = 120.6465,
            order = 2,
            scenarioId = "scenario_dating_investment_scam",
        ),
        MissionNode(
            id = "node_dorm",
            title = "學生宿舍・分期陷阱",
            latitude = 24.1774,
            longitude = 120.6494,
            order = 3,
            scenarioId = "scenario_installment_cash_card_trap",
        ),
    )
}
```

- [ ] **Step 5: Run test to verify it passes**

Run: `./gradlew :app:testDebugUnitTest --tests "com.example.finmaze.domain.ScenarioContentTest"`
Expected: PASS (3 tests).

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/finmaze/domain app/src/test/java/com/example/finmaze/domain/ScenarioContentTest.kt
git commit -m "feat: add fixed scenario content and mission node repository"
```

---

### Task 5: SessionState (in-memory shared state)

**Files:**
- Create: `app/src/main/java/com/example/finmaze/state/SessionState.kt`
- Create: `app/src/main/java/com/example/finmaze/state/SessionViewModel.kt`
- Test: `app/src/test/java/com/example/finmaze/state/SessionViewModelTest.kt`

**Interfaces:**
- Consumes: `MissionNode`, `NodeStatus`, `UserProfile`, `RiskExplanation` (Task 3), `MissionNodeRepository.defaultNodes()` (Task 4).
- Produces: `SessionState(profile, nodes: List<MissionNodeState>, decisions: Map<String,String>, explanations: Map<String,RiskExplanation>, currentNodeId: String?)`, `MissionNodeState(node, status)`, and `SessionViewModel : ViewModel()` with `state: StateFlow<SessionState>` plus functions `setProfile(profile: UserProfile)`, `selectOption(nodeId: String, optionId: String)`, `completeNode(nodeId: String, explanation: RiskExplanation)`, `reset()` — consumed by Task 6 (Navigation), Task 7 (Home), Task 10 (Map), Task 11 (Scenario), Task 12 (Card), Task 13 (Backpack), Task 14 (Report).

- [ ] **Step 1: Write the failing test**

```kotlin
package com.example.finmaze.state

import com.example.finmaze.domain.model.AgeGroup
import com.example.finmaze.domain.model.FinanceLevel
import com.example.finmaze.domain.model.NodeStatus
import com.example.finmaze.domain.model.RiskExplanation
import com.example.finmaze.domain.model.RiskLevel
import com.example.finmaze.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionViewModelTest {

    @Test
    fun `initial state has node 1 unlocked and the rest locked`() {
        val vm = SessionViewModel()
        val nodes = vm.state.value.nodes
        assertEquals(NodeStatus.UNLOCKED, nodes[0].status)
        assertEquals(NodeStatus.LOCKED, nodes[1].status)
        assertEquals(NodeStatus.LOCKED, nodes[2].status)
    }

    @Test
    fun `setProfile stores the profile`() {
        val vm = SessionViewModel()
        val profile = UserProfile(AgeGroup.UNDERGRADUATE, FinanceLevel.BEGINNER)
        vm.setProfile(profile)
        assertEquals(profile, vm.state.value.profile)
    }

    @Test
    fun `selectOption records the decision for a node`() {
        val vm = SessionViewModel()
        val firstNodeId = vm.state.value.nodes[0].node.id
        vm.selectOption(firstNodeId, "opt_verify_official")
        assertEquals("opt_verify_official", vm.state.value.decisions[firstNodeId])
    }

    @Test
    fun `completeNode marks the node completed, unlocks the next one and fills the backpack`() {
        val vm = SessionViewModel()
        val nodeId = vm.state.value.nodes[0].node.id
        val explanation = RiskExplanation(
            scenarioId = "scenario_night_market_job_scam",
            riskLevel = RiskLevel.SAFE,
            explanation = "做得好",
            advice = "保持警觉",
        )

        vm.completeNode(nodeId, explanation)

        val state = vm.state.value
        assertEquals(NodeStatus.COMPLETED, state.nodes[0].status)
        assertEquals(NodeStatus.UNLOCKED, state.nodes[1].status)
        assertEquals(explanation, state.explanations[nodeId])
    }

    @Test
    fun `reset restores the initial state`() {
        val vm = SessionViewModel()
        val nodeId = vm.state.value.nodes[0].node.id
        vm.setProfile(UserProfile(AgeGroup.GRADUATE, FinanceLevel.ADVANCED))
        vm.selectOption(nodeId, "opt_ignore")
        vm.completeNode(
            nodeId,
            RiskExplanation("scenario_night_market_job_scam", RiskLevel.MEDIUM, "e", "a")
        )

        vm.reset()

        val state = vm.state.value
        assertNull(state.profile)
        assertEquals(NodeStatus.UNLOCKED, state.nodes[0].status)
        assertEquals(NodeStatus.LOCKED, state.nodes[1].status)
        assertEquals(emptyMap<String, String>(), state.decisions)
        assertEquals(emptyMap<String, RiskExplanation>(), state.explanations)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.example.finmaze.state.SessionViewModelTest"`
Expected: FAIL — `SessionViewModel` doesn't exist yet.

- [ ] **Step 3: Create `SessionState.kt`**

```kotlin
package com.example.finmaze.state

import com.example.finmaze.domain.MissionNodeRepository
import com.example.finmaze.domain.model.MissionNode
import com.example.finmaze.domain.model.NodeStatus
import com.example.finmaze.domain.model.RiskExplanation
import com.example.finmaze.domain.model.UserProfile

data class MissionNodeState(
    val node: MissionNode,
    val status: NodeStatus,
)

data class SessionState(
    val profile: UserProfile? = null,
    val nodes: List<MissionNodeState> = defaultNodeStates(),
    val decisions: Map<String, String> = emptyMap(),
    val explanations: Map<String, RiskExplanation> = emptyMap(),
    val currentNodeId: String? = null,
)

fun defaultNodeStates(): List<MissionNodeState> =
    MissionNodeRepository.defaultNodes().mapIndexed { index, node ->
        MissionNodeState(node = node, status = if (index == 0) NodeStatus.UNLOCKED else NodeStatus.LOCKED)
    }
```

- [ ] **Step 4: Create `SessionViewModel.kt`**

```kotlin
package com.example.finmaze.state

import androidx.lifecycle.ViewModel
import com.example.finmaze.domain.model.NodeStatus
import com.example.finmaze.domain.model.RiskExplanation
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

    fun selectOption(nodeId: String, optionId: String) {
        _state.update { current ->
            current.copy(
                decisions = current.decisions + (nodeId to optionId),
                currentNodeId = nodeId,
            )
        }
    }

    fun completeNode(nodeId: String, explanation: RiskExplanation) {
        _state.update { current ->
            val completedIndex = current.nodes.indexOfFirst { it.node.id == nodeId }
            val updatedNodes = current.nodes.mapIndexed { index, nodeState ->
                when {
                    index == completedIndex -> nodeState.copy(status = NodeStatus.COMPLETED)
                    index == completedIndex + 1 && nodeState.status == NodeStatus.LOCKED ->
                        nodeState.copy(status = NodeStatus.UNLOCKED)
                    else -> nodeState
                }
            }
            current.copy(
                nodes = updatedNodes,
                explanations = current.explanations + (nodeId to explanation),
            )
        }
    }

    fun reset() {
        _state.value = SessionState()
    }
}
```

- [ ] **Step 5: Run test to verify it passes**

Run: `./gradlew :app:testDebugUnitTest --tests "com.example.finmaze.state.SessionViewModelTest"`
Expected: PASS (5 tests).

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/finmaze/state app/src/test/java/com/example/finmaze/state
git commit -m "feat: add in-memory SessionViewModel driving node unlock progression"
```

---

### Task 6: Navigation skeleton (placeholder screens wired end-to-end)

**Files:**
- Create: `app/src/main/java/com/example/finmaze/navigation/FinMazeDestinations.kt`
- Create: `app/src/main/java/com/example/finmaze/FinMazeApp.kt`
- Modify: `app/src/main/java/com/example/finmaze/MainActivity.kt`
- Test: `app/src/test/java/com/example/finmaze/navigation/FinMazeDestinationsTest.kt`

**Interfaces:**
- Consumes: `SessionViewModel` (Task 5).
- Produces: `FinMazeDestinations` route constants/builders, `FinMazeApp()` composable (the app-wide `NavHost`) — every later screen task replaces exactly one placeholder composable inside `FinMazeApp.kt`, the route wiring itself does not change again.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.example.finmaze.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class FinMazeDestinationsTest {

    @Test
    fun `scenarioRoute builds the SPEC scenario slash nodeId path`() {
        assertEquals("scenario/node_library", FinMazeDestinations.scenarioRoute("node_library"))
    }

    @Test
    fun `cardRoute builds the SPEC card slash nodeId path`() {
        assertEquals("card/node_dorm", FinMazeDestinations.cardRoute("node_dorm"))
    }

    @Test
    fun `static routes match SPEC section 3_2`() {
        assertEquals("home", FinMazeDestinations.HOME)
        assertEquals("map", FinMazeDestinations.MAP)
        assertEquals("report", FinMazeDestinations.REPORT)
        assertEquals("backpack", FinMazeDestinations.BACKPACK)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.example.finmaze.navigation.FinMazeDestinationsTest"`
Expected: FAIL — `FinMazeDestinations` doesn't exist yet.

- [ ] **Step 3: Create `FinMazeDestinations.kt`**

```kotlin
package com.example.finmaze.navigation

object FinMazeDestinations {
    const val HOME = "home"
    const val MAP = "map"
    const val SCENARIO = "scenario/{nodeId}"
    const val CARD = "card/{nodeId}"
    const val REPORT = "report"
    const val BACKPACK = "backpack"

    fun scenarioRoute(nodeId: String) = "scenario/$nodeId"
    fun cardRoute(nodeId: String) = "card/$nodeId"
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :app:testDebugUnitTest --tests "com.example.finmaze.navigation.FinMazeDestinationsTest"`
Expected: PASS (3 tests).

- [ ] **Step 5: Create `FinMazeApp.kt` with the full route graph and throwaway placeholder screens**

```kotlin
package com.example.finmaze

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.finmaze.navigation.FinMazeDestinations
import com.example.finmaze.state.SessionViewModel

@Composable
fun FinMazeApp(sessionViewModel: SessionViewModel = viewModel()) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = FinMazeDestinations.HOME) {
        composable(FinMazeDestinations.HOME) {
            PlaceholderScreen(title = "首頁 Home") {
                Button(onClick = { navController.navigate(FinMazeDestinations.MAP) }) {
                    Text("開始挑戰")
                }
            }
        }
        composable(FinMazeDestinations.MAP) {
            PlaceholderScreen(title = "地圖 Map") {
                Button(onClick = { navController.navigate(FinMazeDestinations.scenarioRoute("node_night_market")) }) {
                    Text("進入節點 1")
                }
                Button(onClick = { navController.navigate(FinMazeDestinations.BACKPACK) }) {
                    Text("背包")
                }
                Button(onClick = { navController.navigate(FinMazeDestinations.REPORT) }) {
                    Text("素養報告")
                }
            }
        }
        composable(FinMazeDestinations.SCENARIO) { backStackEntry ->
            val nodeId = backStackEntry.arguments?.getString("nodeId").orEmpty()
            PlaceholderScreen(title = "劇情 Scenario($nodeId)") {
                Button(onClick = { navController.navigate(FinMazeDestinations.cardRoute(nodeId)) }) {
                    Text("選擇選項")
                }
            }
        }
        composable(FinMazeDestinations.CARD) { backStackEntry ->
            val nodeId = backStackEntry.arguments?.getString("nodeId").orEmpty()
            PlaceholderScreen(title = "知識卡 Card($nodeId)") {
                Button(onClick = { navController.popBackStack(FinMazeDestinations.MAP, inclusive = false) }) {
                    Text("返回地圖")
                }
                Button(onClick = { navController.navigate(FinMazeDestinations.REPORT) }) {
                    Text("查看素養報告")
                }
            }
        }
        composable(FinMazeDestinations.REPORT) {
            PlaceholderScreen(title = "素養報告 Report") {
                Button(onClick = { navController.navigate(FinMazeDestinations.BACKPACK) }) {
                    Text("查看背包")
                }
                Button(
                    onClick = {
                        sessionViewModel.reset()
                        navController.navigate(FinMazeDestinations.HOME) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                ) {
                    Text("重新開始")
                }
            }
        }
        composable(FinMazeDestinations.BACKPACK) {
            PlaceholderScreen(title = "背包 Backpack") {
                Button(onClick = { navController.popBackStack() }) {
                    Text("返回")
                }
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String, actions: @Composable () -> Unit) {
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            actions()
        }
    }
}
```

- [ ] **Step 6: Wire it into `MainActivity.kt`**

Replace the full file with:

```kotlin
package com.example.finmaze

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.finmaze.ui.theme.FinMazeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FinMazeTheme {
                FinMazeApp()
            }
        }
    }
}
```

- [ ] **Step 7: Manual verification**

Run: `./gradlew :app:installDebug` on a connected device/emulator, then launch FinMaze and tap through: 首頁「開始挑戰」→ 地圖「進入節點 1」→ 劇情「選擇選項」→ 知識卡「返回地圖」→ 地圖「素養報告」→「重新開始」→ back at 首頁.
Expected: every tap navigates to the titled placeholder screen described above with no crash, and「重新開始」clears the back stack back to 首頁 (pressing system back from 首頁 exits the app, confirming the stack was really cleared).

- [ ] **Step 8: Commit**

```bash
git add app/src/main/java/com/example/finmaze/navigation app/src/main/java/com/example/finmaze/FinMazeApp.kt app/src/main/java/com/example/finmaze/MainActivity.kt app/src/test/java/com/example/finmaze/navigation
git commit -m "feat: wire full navigation graph with placeholder screens"
```

---

### Task 7: HomeScreen

**Files:**
- Create: `app/src/main/java/com/example/finmaze/ui/home/HomeScreen.kt`
- Modify: `app/src/main/java/com/example/finmaze/FinMazeApp.kt:` replace the `FinMazeDestinations.HOME` `composable` block's `PlaceholderScreen` call.

**Interfaces:**
- Consumes: `AgeGroup`, `FinanceLevel`, `UserProfile` (Task 3), `SessionViewModel.setProfile` (Task 5).
- Produces: `HomeScreen(onStart: (UserProfile) -> Unit, modifier: Modifier = Modifier)` composable.

- [ ] **Step 1: Create `HomeScreen.kt`**

```kotlin
package com.example.finmaze.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.finmaze.domain.model.AgeGroup
import com.example.finmaze.domain.model.FinanceLevel
import com.example.finmaze.domain.model.UserProfile

@Composable
fun HomeScreen(onStart: (UserProfile) -> Unit, modifier: Modifier = Modifier) {
    var ageGroup by remember { mutableStateOf<AgeGroup?>(null) }
    var financeLevel by remember { mutableStateOf<FinanceLevel?>(null) }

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

            OptionGroup(
                title = "你的年齡段",
                options = AgeGroup.entries,
                selected = ageGroup,
                labelOf = { it.label },
                onSelect = { ageGroup = it },
            )

            OptionGroup(
                title = "你的金融知識水平",
                options = FinanceLevel.entries,
                selected = financeLevel,
                labelOf = { it.label },
                onSelect = { financeLevel = it },
            )

            Button(
                onClick = {
                    val age = ageGroup
                    val level = financeLevel
                    if (age != null && level != null) {
                        onStart(UserProfile(age, level))
                    }
                },
                enabled = ageGroup != null && financeLevel != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("開始挑戰")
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
                Column(
                    Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = option == selected,
                            onClick = { onSelect(option) },
                            role = Role.RadioButton,
                        )
                ) {
                    androidx.compose.foundation.layout.Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == selected, onClick = { onSelect(option) })
                        Text(labelOf(option), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
```

- [ ] **Step 2: Wire `HomeScreen` into `FinMazeApp.kt`**

In `FinMazeApp.kt`, replace the `composable(FinMazeDestinations.HOME) { ... }` block with:

```kotlin
        composable(FinMazeDestinations.HOME) {
            com.example.finmaze.ui.home.HomeScreen(
                onStart = { profile ->
                    sessionViewModel.setProfile(profile)
                    navController.navigate(FinMazeDestinations.MAP)
                }
            )
        }
```

(Keep every other `composable(...)` block in `FinMazeApp.kt` untouched — they still point at `PlaceholderScreen`.)

- [ ] **Step 3: Verify it compiles and confirm no personal-data fields exist**

Run: `./gradlew :app:compileDebugKotlin`
Expected: `BUILD SUCCESSFUL`.
Manually re-read `HomeScreen.kt`: confirm the only inputs are `AgeGroup` and `FinanceLevel` radio selections — no `TextField`/`OutlinedTextField` anywhere (SPEC §8 personal-data red line).

- [ ] **Step 4: Manual verification**

Run: `./gradlew :app:installDebug`, launch the app.
Expected: 首頁顯示 4 個年齡段選項與 3 個金融知識水平選項;兩者都未選時「開始挑戰」按鈕為 disabled;都選了之後按鈕變為可點擊,點擊後導向地圖頁(placeholder)。

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/finmaze/ui/home app/src/main/java/com/example/finmaze/FinMazeApp.kt
git commit -m "feat: implement HomeScreen with age group and finance level pickers"
```

---

### Task 8: BlueLM network layer (DTOs, API, interceptor, error mapping)

**Files:**
- Create: `app/src/main/java/com/example/finmaze/data/remote/dto/ChatDtos.kt`
- Create: `app/src/main/java/com/example/finmaze/data/remote/BlueLmApi.kt`
- Create: `app/src/main/java/com/example/finmaze/data/remote/AuthInterceptor.kt`
- Create: `app/src/main/java/com/example/finmaze/data/remote/NetworkModule.kt`
- Create: `app/src/main/java/com/example/finmaze/domain/BlueLmException.kt`
- Create: `app/src/main/java/com/example/finmaze/domain/BlueLmErrorMapper.kt`
- Test: `app/src/test/java/com/example/finmaze/domain/BlueLmErrorMapperTest.kt`

**Interfaces:**
- Produces: `ChatMessageDto`, `ChatRequestDto`, `ChatResponseDto`, `BlueLmApi.chatCompletions(params: Map<String,String>, body: ChatRequestDto): retrofit2.Response<ChatResponseDto>`, `NetworkModule.api: BlueLmApi`, `BlueLmException` sealed class (`Network`, `RateLimited`, `QuotaExceeded`, `NoPermission`, `ContentBlocked`, `ParamError`, `Unknown`), `BlueLmErrorMapper.mapCode(code: Int?, msg: String?, httpCode: Int): BlueLmException?` — all consumed by Task 9's `BlueLmRiskExplanationService`.

- [ ] **Step 1: Write the failing test for error mapping**

```kotlin
package com.example.finmaze.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BlueLmErrorMapperTest {

    @Test
    fun `code 1001 maps to ParamError`() {
        assertEquals(BlueLmException.ParamError, BlueLmErrorMapper.mapCode(1001, "param can't be empty", 200))
    }

    @Test
    fun `code 1007 maps to ContentBlocked`() {
        assertEquals(BlueLmException.ContentBlocked, BlueLmErrorMapper.mapCode(1007, null, 200))
    }

    @Test
    fun `code 30001 with rate limit message maps to RateLimited`() {
        assertEquals(
            BlueLmException.RateLimited,
            BlueLmErrorMapper.mapCode(30001, "hit model rate limit", 200)
        )
    }

    @Test
    fun `code 30001 with permission message maps to NoPermission`() {
        assertEquals(
            BlueLmException.NoPermission,
            BlueLmErrorMapper.mapCode(30001, "no model access permission", 200)
        )
    }

    @Test
    fun `code 2003 maps to QuotaExceeded`() {
        assertEquals(BlueLmException.QuotaExceeded, BlueLmErrorMapper.mapCode(2003, null, 200))
    }

    @Test
    fun `http 429 with no body code maps to RateLimited`() {
        assertEquals(BlueLmException.RateLimited, BlueLmErrorMapper.mapCode(null, null, 429))
    }

    @Test
    fun `no code and http 200 means no error`() {
        assertNull(BlueLmErrorMapper.mapCode(null, null, 200))
    }

    @Test
    fun `unrecognized code maps to Unknown`() {
        assertEquals(BlueLmException.Unknown, BlueLmErrorMapper.mapCode(9999, "??", 200))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.example.finmaze.domain.BlueLmErrorMapperTest"`
Expected: FAIL — `BlueLmException`/`BlueLmErrorMapper` don't exist yet.

- [ ] **Step 3: Create `BlueLmException.kt`**

```kotlin
package com.example.finmaze.domain

sealed class BlueLmException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class Network(cause: Throwable) : BlueLmException("網路連線不穩,請檢查網路後重試。", cause)
    data object RateLimited : BlueLmException("請求太頻繁,請稍候再試。")
    data object QuotaExceeded : BlueLmException("今日 AI 用量已達上限,請明日再試,或查看基本說明。")
    data object NoPermission : BlueLmException("AI 服務暫時無法使用(權限問題)。")
    data object ContentBlocked : BlueLmException("內容暫時無法生成,請重試或直接查看基本說明。")
    data object ParamError : BlueLmException("發生未知錯誤,請重試。")
    data object Unknown : BlueLmException("發生未知錯誤,請重試。")
}
```

- [ ] **Step 4: Create `BlueLmErrorMapper.kt`**

```kotlin
package com.example.finmaze.domain

/**
 * 依 BlueLM_API_Reference.md 錯誤碼表(§7.5)把 (code, msg, httpCode) 轉成 BlueLmException。
 * 回傳 null 代表這不是一次錯誤回應。
 */
object BlueLmErrorMapper {
    fun mapCode(code: Int?, msg: String?, httpCode: Int): BlueLmException? = when {
        code == 1001 -> BlueLmException.ParamError
        code == 1007 -> BlueLmException.ContentBlocked
        code == 30001 && msg?.contains("rate limit", ignoreCase = true) == true -> BlueLmException.RateLimited
        code == 30001 -> BlueLmException.NoPermission
        code == 2003 -> BlueLmException.QuotaExceeded
        httpCode == 429 -> BlueLmException.RateLimited
        code != null -> BlueLmException.Unknown
        else -> null
    }
}
```

- [ ] **Step 5: Run test to verify it passes**

Run: `./gradlew :app:testDebugUnitTest --tests "com.example.finmaze.domain.BlueLmErrorMapperTest"`
Expected: PASS (8 tests).

- [ ] **Step 6: Create the DTOs — `ChatDtos.kt`**

```kotlin
package com.example.finmaze.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChatMessageDto(
    val role: String,
    val content: String,
)

@Serializable
data class ChatRequestDto(
    val model: String,
    val messages: List<ChatMessageDto>,
    val temperature: Double = 0.7,
    @SerialName("max_tokens") val maxTokens: Int = 1024,
    val stream: Boolean = false,
)

@Serializable
data class ChatChoiceDto(
    val index: Int? = null,
    @SerialName("finish_reason") val finishReason: String? = null,
    val message: ChatMessageDto? = null,
)

@Serializable
data class ChatResponseDto(
    val choices: List<ChatChoiceDto>? = null,
    val code: Int? = null,
    val msg: String? = null,
)
```

- [ ] **Step 7: Create `BlueLmApi.kt`**

```kotlin
package com.example.finmaze.data.remote

import com.example.finmaze.data.remote.dto.ChatRequestDto
import com.example.finmaze.data.remote.dto.ChatResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.QueryMap

interface BlueLmApi {
    @POST("chat/completions")
    suspend fun chatCompletions(
        @QueryMap params: Map<String, String>,
        @Body body: ChatRequestDto,
    ): Response<ChatResponseDto>
}
```

- [ ] **Step 8: Create `AuthInterceptor.kt`**

```kotlin
package com.example.finmaze.data.remote

import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(private val appKey: String) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .addHeader("Content-Type", "application/json; charset=utf-8")
            .addHeader("Authorization", "Bearer $appKey")
            .build()
        return chain.proceed(request)
    }
}
```

- [ ] **Step 9: Create `NetworkModule.kt`**

```kotlin
package com.example.finmaze.data.remote

import com.example.finmaze.BuildConfig
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

object NetworkModule {
    private const val BASE_URL = "https://api-ai.vivo.com.cn/v1/"

    private val json = Json { ignoreUnknownKeys = true }

    val api: BlueLmApi by lazy {
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(BuildConfig.BLUELM_APP_KEY))
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = if (BuildConfig.DEBUG) {
                        HttpLoggingInterceptor.Level.BODY
                    } else {
                        HttpLoggingInterceptor.Level.NONE
                    }
                }
            )
            .build()

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json; charset=utf-8".toMediaType()))
            .build()
            .create(BlueLmApi::class.java)
    }
}
```

- [ ] **Step 10: Verify it compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 11: Commit**

```bash
git add app/src/main/java/com/example/finmaze/data/remote app/src/main/java/com/example/finmaze/domain/BlueLmException.kt app/src/main/java/com/example/finmaze/domain/BlueLmErrorMapper.kt app/src/test/java/com/example/finmaze/domain/BlueLmErrorMapperTest.kt
git commit -m "feat: add BlueLM Retrofit client, DTOs and error mapping"
```

---

### Task 9: RiskExplanationService (prompt building, response parsing, retry)

**Files:**
- Create: `app/src/main/java/com/example/finmaze/domain/RiskExplanationService.kt`
- Create: `app/src/main/java/com/example/finmaze/domain/RiskExplanationPromptBuilder.kt`
- Create: `app/src/main/java/com/example/finmaze/domain/RiskExplanationResponseParser.kt`
- Create: `app/src/main/java/com/example/finmaze/data/BlueLmRiskExplanationService.kt`
- Test: `app/src/test/java/com/example/finmaze/domain/RiskExplanationPromptBuilderTest.kt`
- Test: `app/src/test/java/com/example/finmaze/domain/RiskExplanationResponseParserTest.kt`

**Interfaces:**
- Consumes: `ScenarioContent`, `RiskLevel`, `UserProfile`, `RiskExplanation` (Tasks 3–4), `BlueLmApi`, `BlueLmException`, `BlueLmErrorMapper`, `ChatRequestDto`/`ChatMessageDto` (Task 8).
- Produces: `RiskExplanationService.explain(scenarioId, optionId, profile): Result<RiskExplanation>`, consumed by Task 12's `KnowledgeCardViewModel`. Prompt building and response parsing are pure and unit-tested; the retry/network wiring in `BlueLmRiskExplanationService` is verified manually (Global Constraints test-scope note) since it needs a live or mocked HTTP server outside this plan's scope.

- [ ] **Step 1: Write the failing prompt-builder test**

```kotlin
package com.example.finmaze.domain

import com.example.finmaze.domain.model.AgeGroup
import com.example.finmaze.domain.model.FinanceLevel
import com.example.finmaze.domain.model.UserProfile
import org.junit.Assert.assertTrue
import org.junit.Test

class RiskExplanationPromptBuilderTest {

    @Test
    fun `system prompt forbids investment advice`() {
        assertTrue(RiskExplanationPromptBuilder.SYSTEM_PROMPT.contains("绝不提供任何投资建议"))
    }

    @Test
    fun `user prompt embeds profile, scenario label, option text and the advice marker instruction`() {
        val profile = UserProfile(AgeGroup.UNDERGRADUATE, FinanceLevel.BEGINNER)
        val prompt = RiskExplanationPromptBuilder.buildUserPrompt(
            scenarioId = "scenario_night_market_job_scam",
            optionText = "加对方 LINE,转账缴纳 200 元保证金,尽快抢到名额",
            profile = profile,
        )

        assertTrue(prompt.contains("大學生"))
        assertTrue(prompt.contains("初級"))
        assertTrue(prompt.contains("逢甲夜市打工邀约"))
        assertTrue(prompt.contains("加对方 LINE,转账缴纳 200 元保证金,尽快抢到名额"))
        assertTrue(prompt.contains("学习建议:"))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.example.finmaze.domain.RiskExplanationPromptBuilderTest"`
Expected: FAIL — `RiskExplanationPromptBuilder` doesn't exist yet.

- [ ] **Step 3: Create `RiskExplanationPromptBuilder.kt`**

```kotlin
package com.example.finmaze.domain

import com.example.finmaze.domain.model.UserProfile

object RiskExplanationPromptBuilder {

    const val SYSTEM_PROMPT = "你是一位金融反诈教育助理,只负责针对使用者在诈骗/金融风险情境中的判断做「风险解说」。" +
        "语气亲切、明确、精简。绝不提供任何投资建议、理财推荐或金融产品推荐。" +
        "请用两三句话说明风险与正确做法,并在最后独立给出一句「学习建议」。"

    private val scenarioLabels = mapOf(
        "scenario_night_market_job_scam" to "逢甲夜市打工邀约",
        "scenario_dating_investment_scam" to "校园交友软件投资邀约",
        "scenario_installment_cash_card_trap" to "手机门市分期消费邀约",
    )

    fun buildUserPrompt(scenarioId: String, optionText: String, profile: UserProfile): String {
        val scenarioLabel = scenarioLabels.getValue(scenarioId)
        return "使用者是「${profile.ageGroup.label}」、金融知识为「${profile.financeLevel.label}」。" +
            "在「$scenarioLabel」情境中,他选择了:「$optionText」。" +
            "请用两三句话解释此选择的风险与正确做法,并在最后用「学习建议:」开头给出一句学习建议。"
    }
}
```

- [ ] **Step 4: Run prompt-builder test to verify it passes**

Run: `./gradlew :app:testDebugUnitTest --tests "com.example.finmaze.domain.RiskExplanationPromptBuilderTest"`
Expected: PASS (2 tests).

- [ ] **Step 5: Write the failing response-parser test**

```kotlin
package com.example.finmaze.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RiskExplanationResponseParserTest {

    @Test
    fun `splits explanation and advice on the simplified halfwidth marker`() {
        val (explanation, advice) = RiskExplanationResponseParser.parse(
            "这个选择风险很高,容易造成财物损失。学习建议:先查证再行动。",
            defaultAdvice = "fallback advice",
        )
        assertEquals("这个选择风险很高,容易造成财物损失。", explanation)
        assertEquals("先查证再行动。", advice)
    }

    @Test
    fun `splits on the fullwidth colon variant`() {
        val (explanation, advice) = RiskExplanationResponseParser.parse(
            "做得很好。学习建议：保持警觉心。",
            defaultAdvice = "fallback advice",
        )
        assertEquals("做得很好。", explanation)
        assertEquals("保持警觉心。", advice)
    }

    @Test
    fun `falls back to the provided default advice when no marker is found`() {
        val (explanation, advice) = RiskExplanationResponseParser.parse(
            "这是一段完全没有标记的说明文字。",
            defaultAdvice = "预设学习建议",
        )
        assertEquals("这是一段完全没有标记的说明文字。", explanation)
        assertEquals("预设学习建议", advice)
    }
}
```

- [ ] **Step 6: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.example.finmaze.domain.RiskExplanationResponseParserTest"`
Expected: FAIL — `RiskExplanationResponseParser` doesn't exist yet.

- [ ] **Step 7: Create `RiskExplanationResponseParser.kt`**

```kotlin
package com.example.finmaze.domain

/**
 * 依 SPEC §7.4:以「學習建議:」(實際 prompt 要求 AI 用簡體「学习建议:」開頭)為界,
 * 前段是 explanation,後段是 advice;找不到標記則整段是 explanation,advice 用呼叫端傳入的
 * 該節點/該選項固定預設句(ScenarioContent.fallback[optionId].advice)。
 */
object RiskExplanationResponseParser {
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

- [ ] **Step 8: Run test to verify it passes**

Run: `./gradlew :app:testDebugUnitTest --tests "com.example.finmaze.domain.RiskExplanationResponseParserTest"`
Expected: PASS (3 tests).

- [ ] **Step 9: Create the service interface — `RiskExplanationService.kt`**

```kotlin
package com.example.finmaze.domain

import com.example.finmaze.domain.model.RiskExplanation
import com.example.finmaze.domain.model.UserProfile

interface RiskExplanationService {
    suspend fun explain(scenarioId: String, optionId: String, profile: UserProfile): Result<RiskExplanation>
}
```

- [ ] **Step 10: Create the Retrofit-backed implementation — `BlueLmRiskExplanationService.kt`**

```kotlin
package com.example.finmaze.data

import com.example.finmaze.data.remote.BlueLmApi
import com.example.finmaze.data.remote.dto.ChatMessageDto
import com.example.finmaze.data.remote.dto.ChatRequestDto
import com.example.finmaze.domain.BlueLmErrorMapper
import com.example.finmaze.domain.BlueLmException
import com.example.finmaze.domain.RiskExplanationPromptBuilder
import com.example.finmaze.domain.RiskExplanationResponseParser
import com.example.finmaze.domain.RiskExplanationService
import com.example.finmaze.domain.ScenarioContent
import com.example.finmaze.domain.model.RiskExplanation
import com.example.finmaze.domain.model.RiskLevel
import com.example.finmaze.domain.model.UserProfile
import kotlinx.coroutines.delay
import java.io.IOException
import java.util.UUID

class BlueLmRiskExplanationService(private val api: BlueLmApi) : RiskExplanationService {

    override suspend fun explain(
        scenarioId: String,
        optionId: String,
        profile: UserProfile,
    ): Result<RiskExplanation> {
        val scenario = ScenarioContent.byId[scenarioId] ?: return Result.failure(BlueLmException.Unknown)
        val option = scenario.options.find { it.id == optionId } ?: return Result.failure(BlueLmException.Unknown)
        val fallbackAdvice = scenario.fallback[optionId]?.advice.orEmpty()

        val request = ChatRequestDto(
            model = "Doubao-Seed-2.0-pro",
            messages = listOf(
                ChatMessageDto(role = "system", content = RiskExplanationPromptBuilder.SYSTEM_PROMPT),
                ChatMessageDto(
                    role = "user",
                    content = RiskExplanationPromptBuilder.buildUserPrompt(scenarioId, option.text, profile),
                ),
            ),
        )

        return callWithRetry(
            request = request,
            scenarioId = scenarioId,
            riskLevel = option.riskLevel,
            fallbackAdvice = fallbackAdvice,
        )
    }

    private suspend fun callWithRetry(
        request: ChatRequestDto,
        scenarioId: String,
        riskLevel: RiskLevel,
        fallbackAdvice: String,
        rateLimitAttempt: Int = 0,
        useCamelCaseRequestId: Boolean = false,
    ): Result<RiskExplanation> {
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
            return callWithRetry(request, scenarioId, riskLevel, fallbackAdvice, rateLimitAttempt, useCamelCaseRequestId = true)
        }
        if (error == BlueLmException.RateLimited && rateLimitAttempt < RATE_LIMIT_BACKOFF_MS.size) {
            delay(RATE_LIMIT_BACKOFF_MS[rateLimitAttempt])
            return callWithRetry(request, scenarioId, riskLevel, fallbackAdvice, rateLimitAttempt + 1, useCamelCaseRequestId)
        }
        if (error != null) {
            return Result.failure(error)
        }

        val content = body?.choices?.firstOrNull()?.message?.content
            ?: return Result.failure(BlueLmException.Unknown)

        val (explanation, advice) = RiskExplanationResponseParser.parse(content, fallbackAdvice)
        return Result.success(RiskExplanation(scenarioId, riskLevel, explanation, advice))
    }

    companion object {
        private val RATE_LIMIT_BACKOFF_MS = listOf(1_000L, 2_000L)
    }
}
```

- [ ] **Step 11: Verify it compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 12: Commit**

```bash
git add app/src/main/java/com/example/finmaze/domain/RiskExplanationService.kt app/src/main/java/com/example/finmaze/domain/RiskExplanationPromptBuilder.kt app/src/main/java/com/example/finmaze/domain/RiskExplanationResponseParser.kt app/src/main/java/com/example/finmaze/data/BlueLmRiskExplanationService.kt app/src/test/java/com/example/finmaze/domain/RiskExplanationPromptBuilderTest.kt app/src/test/java/com/example/finmaze/domain/RiskExplanationResponseParserTest.kt
git commit -m "feat: implement BlueLM risk explanation service with retry and fallback wiring"
```

---

### Task 10: MapScreen (osmdroid) + player location + node markers

**Files:**
- Create: `app/src/main/java/com/example/finmaze/data/location/PlayerLocationProvider.kt`
- Create: `app/src/main/java/com/example/finmaze/ui/map/NodeMarkerRenderer.kt`
- Create: `app/src/main/java/com/example/finmaze/ui/map/MapScreen.kt`
- Modify: `app/src/main/java/com/example/finmaze/MainActivity.kt` (osmdroid one-time config)
- Modify: `app/src/main/java/com/example/finmaze/FinMazeApp.kt` (replace the `MAP` placeholder)

**Interfaces:**
- Consumes: `SessionViewModel.state` (Task 5), `MissionNodeState`, `NodeStatus` (Tasks 3/5).
- Produces: `MapScreen(sessionViewModel, onOpenScenario: (String) -> Unit, onOpenBackpack: () -> Unit, onOpenReport: () -> Unit)`.
- **Design simplification vs. SPEC §9's suggested file tree:** SPEC lists a separate `MapViewModel.kt`, but all node/progress state already lives in `SessionViewModel` (Task 5) and the only screen-local state here is the one-shot player location + a locked-node dialog message — both trivial `remember`/`LaunchedEffect` state. Adding a second `ViewModel` (and the factory wiring it would need) would duplicate `SessionViewModel` for no behavioral gain, so this task folds that state directly into `MapScreen`. SPEC §9 itself permits this ("若不引入 DI 框架...以簡單 factory/lazy 提供實例即可").
- Node icons use stock `android.R` drawables (lock / star / checkbox) tinted implicitly by Android's system theme, not bespoke Waypoint SVGs — acceptable for the MVP bar SPEC §1 sets ("地圖...做到『能表現核心概念』即可"); swapping in custom vector icons later is a drop-in change inside `NodeMarkerRenderer.kt` only.

- [ ] **Step 1: Create `PlayerLocationProvider.kt`**

```kotlin
package com.example.finmaze.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * SPEC §2.1 / §8:僅單次讀取玩家目前位置,不做背景定位、不追蹤、不持久化、不上傳。
 */
class PlayerLocationProvider(private val context: Context) {

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun getLastKnownLocation(): Location? {
        if (!hasLocationPermission()) return null
        val client = LocationServices.getFusedLocationProviderClient(context)
        return suspendCancellableCoroutine { continuation ->
            client.lastLocation
                .addOnSuccessListener { location -> continuation.resume(location) }
                .addOnFailureListener { continuation.resume(null) }
        }
    }
}
```

- [ ] **Step 2: Create `NodeMarkerRenderer.kt`**

```kotlin
package com.example.finmaze.ui.map

import androidx.core.content.ContextCompat
import com.example.finmaze.domain.model.NodeStatus
import com.example.finmaze.state.MissionNodeState
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

object NodeMarkerRenderer {
    fun buildMarker(mapView: MapView, nodeState: MissionNodeState, onClick: () -> Unit): Marker =
        Marker(mapView).apply {
            position = GeoPoint(nodeState.node.latitude, nodeState.node.longitude)
            title = nodeState.node.title
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            icon = ContextCompat.getDrawable(
                mapView.context,
                when (nodeState.status) {
                    NodeStatus.LOCKED -> android.R.drawable.ic_lock_lock
                    NodeStatus.UNLOCKED -> android.R.drawable.star_big_on
                    NodeStatus.COMPLETED -> android.R.drawable.checkbox_on_background
                },
            )
            setOnMarkerClickListener { _, _ ->
                onClick()
                true
            }
        }
}
```

- [ ] **Step 3: Create `MapScreen.kt`**

```kotlin
package com.example.finmaze.ui.map

import android.Manifest
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.finmaze.data.location.PlayerLocationProvider
import com.example.finmaze.domain.model.NodeStatus
import com.example.finmaze.state.SessionViewModel
import kotlinx.coroutines.launch
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@Composable
fun MapScreen(
    sessionViewModel: SessionViewModel,
    onOpenScenario: (String) -> Unit,
    onOpenBackpack: () -> Unit,
    onOpenReport: () -> Unit,
) {
    val state by sessionViewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val locationProvider = remember { PlayerLocationProvider(context) }

    var playerLocation by remember { mutableStateOf<Location?>(null) }
    var lockedNodeMessage by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        // 使用者同意或拒絕都不阻斷主流程(SPEC §4.4);同意才嘗試讀取一次位置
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

    val completedCount = state.nodes.count { it.status == NodeStatus.COMPLETED }
    val allCompleted = completedCount == state.nodes.size

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("冒險者小隊 · 已完成 $completedCount/${state.nodes.size}") }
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
                        controller.setZoom(16.5)
                        controller.setCenter(GeoPoint(24.1793, 120.6472))
                    }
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
                    state.nodes.forEach { nodeState ->
                        mapView.overlays.add(
                            NodeMarkerRenderer.buildMarker(mapView, nodeState) {
                                when (nodeState.status) {
                                    NodeStatus.LOCKED -> lockedNodeMessage = "請先完成前一個任務"
                                    NodeStatus.UNLOCKED, NodeStatus.COMPLETED -> onOpenScenario(nodeState.node.id)
                                }
                            }
                        )
                    }
                    mapView.invalidate()
                },
            )

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            ) {
                FilledTonalButton(onClick = onOpenBackpack) { Text("背包") }
                Button(onClick = onOpenReport, enabled = allCompleted) { Text("素養報告") }
            }
        }
    }

    lockedNodeMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { lockedNodeMessage = null },
            confirmButton = {
                TextButton(onClick = { lockedNodeMessage = null }) { Text("知道了") }
            },
            text = { Text(message, style = MaterialTheme.typography.bodyLarge) },
        )
    }
}
```

- [ ] **Step 4: Configure osmdroid's user agent once at app start — modify `MainActivity.kt`**

Replace the full file with:

```kotlin
package com.example.finmaze

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.finmaze.ui.theme.FinMazeTheme
import org.osmdroid.config.Configuration

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().userAgentValue = applicationContext.packageName
        enableEdgeToEdge()
        setContent {
            FinMazeTheme {
                FinMazeApp()
            }
        }
    }
}
```

(Without this, osmdroid's default user agent gets some tile requests rejected by the OSM tile server with HTTP 403.)

- [ ] **Step 5: Wire `MapScreen` into `FinMazeApp.kt`**

Replace the `composable(FinMazeDestinations.MAP) { ... }` block with:

```kotlin
        composable(FinMazeDestinations.MAP) {
            com.example.finmaze.ui.map.MapScreen(
                sessionViewModel = sessionViewModel,
                onOpenScenario = { nodeId -> navController.navigate(FinMazeDestinations.scenarioRoute(nodeId)) },
                onOpenBackpack = { navController.navigate(FinMazeDestinations.BACKPACK) },
                onOpenReport = { navController.navigate(FinMazeDestinations.REPORT) },
            )
        }
```

- [ ] **Step 6: Verify it compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 7: Manual verification on a device/emulator with internet access**

Run: `./gradlew :app:installDebug`, launch the app, click through 首頁 into 地圖頁.
Expected:
- OSM tiles load and are centered on the 逢甲大學 campus area (no blank/grey map, no 403 in Logcat).
- A system permission dialog appears for location; tapping **Deny** must not crash and must leave the map fully usable (no blue dot, everything else works) — verifies SPEC §8's "拒絕不阻斷主流程".
- Re-run and tap **Allow** this time: a "你的位置" marker appears if the device/emulator has a mock location set (`adb emu geo fix <lon> <lat>` on an emulator).
- Node 1 marker (star icon) is tappable and navigates to the scenario placeholder; node 2/3 markers (lock icon) show the "請先完成前一個任務" dialog and do not navigate.
- 「素養報告」button is disabled until all 3 nodes are `COMPLETED` (not observable yet until Task 12 wires `completeNode`, but confirm it renders disabled now).

- [ ] **Step 8: Commit**

```bash
git add app/src/main/java/com/example/finmaze/data/location app/src/main/java/com/example/finmaze/ui/map app/src/main/java/com/example/finmaze/MainActivity.kt app/src/main/java/com/example/finmaze/FinMazeApp.kt
git commit -m "feat: implement MapScreen with osmdroid, node markers and single-shot location"
```

---

### Task 11: ScenarioScreen

**Files:**
- Create: `app/src/main/java/com/example/finmaze/ui/scenario/ScenarioScreen.kt`
- Modify: `app/src/main/java/com/example/finmaze/FinMazeApp.kt` (replace the `SCENARIO` placeholder)

**Interfaces:**
- Consumes: `SessionViewModel.state`/`selectOption` (Task 5), `ScenarioContent` (Task 4).
- Produces: `ScenarioScreen(nodeId: String, sessionViewModel: SessionViewModel, onOptionSelected: (nodeId: String) -> Unit)`.
- **Compliance-critical:** all three option buttons must render with identical size, spacing, style and default state — no branch on `option.riskLevel` anywhere in this file. This is Waypoint anti-pattern C-08 / SPEC §5.3 ("不顯示風險等級,避免劇透"): the moment one option's button looks different, the risk level is spoiled before the user chooses. Do not "improve" this file later by color-coding the options.

- [ ] **Step 1: Create `ScenarioScreen.kt`**

```kotlin
package com.example.finmaze.ui.scenario

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.finmaze.domain.ScenarioContent
import com.example.finmaze.state.SessionViewModel

@Composable
fun ScenarioScreen(
    nodeId: String,
    sessionViewModel: SessionViewModel,
    onOptionSelected: (nodeId: String) -> Unit,
) {
    val state by sessionViewModel.state.collectAsStateWithLifecycle()
    val nodeState = state.nodes.find { it.node.id == nodeId } ?: return
    val scenario = ScenarioContent.byId[nodeState.node.scenarioId] ?: return

    Scaffold(
        topBar = { TopAppBar(title = { Text(nodeState.node.title) }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Card {
                Text(
                    text = scenario.storyText,
                    modifier = Modifier.padding(20.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            Text("你會怎麼做?", style = MaterialTheme.typography.titleMedium)

            // 三個選項一律用同一個 OutlinedButton 樣式,不得依 option.riskLevel 改變外觀(見本檔最上方說明)。
            scenario.options.forEach { option ->
                OutlinedButton(
                    onClick = {
                        sessionViewModel.selectOption(nodeId, option.id)
                        onOptionSelected(nodeId)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = option.text,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Start,
                    )
                }
            }
        }
    }
}
```

- [ ] **Step 2: Wire it into `FinMazeApp.kt`**

Replace the `composable(FinMazeDestinations.SCENARIO) { ... }` block with:

```kotlin
        composable(FinMazeDestinations.SCENARIO) { backStackEntry ->
            val nodeId = backStackEntry.arguments?.getString("nodeId").orEmpty()
            com.example.finmaze.ui.scenario.ScenarioScreen(
                nodeId = nodeId,
                sessionViewModel = sessionViewModel,
                onOptionSelected = { navController.navigate(FinMazeDestinations.cardRoute(nodeId)) },
            )
        }
```

- [ ] **Step 3: Verify it compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 4: Manual verification**

Run: `./gradlew :app:installDebug`, navigate 首頁 → 地圖 → 節點 1。
Expected: 情境卡片顯示夜市打工邀約的完整文字;下方 3 個選項按鈕大小、間距、樣式完全相同(用尺量或肉眼比對三顆按鈕的邊框粗細與底色都一致);點擊任一選項後導向知識卡 placeholder,且 Logcat/`state.value.decisions` 能看到該節點記到了對應的 optionId(可在下一個任務接上 UI 顯示前,先用 `Log.d` 暫時印一次確認,不要留在最終程式碼裡)。

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/finmaze/ui/scenario app/src/main/java/com/example/finmaze/FinMazeApp.kt
git commit -m "feat: implement ScenarioScreen with uniform, non-spoiling option buttons"
```

---

### Task 12: KnowledgeCardViewModel + KnowledgeCardScreen

**Files:**
- Create: `app/src/main/java/com/example/finmaze/ui/components/DisclaimerBlock.kt`
- Create: `app/src/main/java/com/example/finmaze/ui/card/KnowledgeCardViewModel.kt`
- Create: `app/src/main/java/com/example/finmaze/ui/card/KnowledgeCardScreen.kt`
- Modify: `app/src/main/java/com/example/finmaze/FinMazeApp.kt` (replace the `CARD` placeholder)
- Test: `app/src/test/java/com/example/finmaze/ui/card/KnowledgeCardViewModelTest.kt`

**Interfaces:**
- Consumes: `RiskExplanationService` (Task 9), `ScenarioContent` (Task 4), `SessionViewModel.state`/`completeNode` (Task 5), `FinMazeExtendedTheme.colors` (Task 2).
- Produces: `DisclaimerBlock()` shared composable (also consumed by Task 14's `ReportScreen` — SPEC §8 requires the exact same disclaimer text on both screens, so it lives in one place, not copy-pasted), `CardUiState` (`Loading`/`Success(explanation)`/`Error(message)`), `KnowledgeCardViewModel(scenarioId, optionId, profile, service): ViewModel()` with `uiState: StateFlow<CardUiState>`, `retry()`, `useFallback()`; `KnowledgeCardScreen(nodeId, sessionViewModel, onBackToMap, onViewReport)`.
- Unlike Map/Scenario, this ViewModel's state machine (Loading → Success/Error, retry, fallback) is pure enough to unit test against a fake `RiskExplanationService` — no Android framework or real network involved — so it gets full TDD coverage per Global Constraints.

- [ ] **Step 0: Create the shared `DisclaimerBlock.kt`**

```kotlin
package com.example.finmaze.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.finmaze.ui.theme.FinMazeExtendedTheme

/**
 * SPEC §8 強制免責聲明,知識卡頁與報告頁都要用同一段文字與同樣清楚的視覺層級
 * (Waypoint 反模式 D-12:不可弱化成頁尾灰階小字)。
 */
@Composable
fun DisclaimerBlock(modifier: Modifier = Modifier) {
    val colors = FinMazeExtendedTheme.colors
    Surface(modifier = modifier, color = colors.infoBg, contentColor = colors.infoFg, shape = MaterialTheme.shapes.medium) {
        Text(
            text = "本內容為 AI 生成,僅供金融素養學習與反詐教育使用,不構成投資建議或金融服務推薦。",
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
```

- [ ] **Step 1: Write the failing test**

```kotlin
package com.example.finmaze.ui.card

import com.example.finmaze.domain.BlueLmException
import com.example.finmaze.domain.RiskExplanationService
import com.example.finmaze.domain.model.AgeGroup
import com.example.finmaze.domain.model.FinanceLevel
import com.example.finmaze.domain.model.RiskExplanation
import com.example.finmaze.domain.model.RiskLevel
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

private class FakeRiskExplanationService(
    private val result: Result<RiskExplanation>,
) : RiskExplanationService {
    var callCount = 0
        private set

    override suspend fun explain(scenarioId: String, optionId: String, profile: UserProfile): Result<RiskExplanation> {
        callCount++
        return result
    }
}

class KnowledgeCardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val profile = UserProfile(AgeGroup.UNDERGRADUATE, FinanceLevel.BEGINNER)

    @Test
    fun `starts loading then becomes Success when the service succeeds`() = runTest {
        val explanation = RiskExplanation(
            scenarioId = "scenario_night_market_job_scam",
            riskLevel = RiskLevel.SAFE,
            explanation = "做得好",
            advice = "保持警觉",
        )
        val service = FakeRiskExplanationService(Result.success(explanation))

        val vm = KnowledgeCardViewModel(
            scenarioId = "scenario_night_market_job_scam",
            optionId = "opt_verify_official",
            profile = profile,
            service = service,
        )

        assertEquals(CardUiState.Success(explanation), vm.uiState.value)
        assertEquals(1, service.callCount)
    }

    @Test
    fun `becomes Error with the BlueLmException message when the service fails`() = runTest {
        val service = FakeRiskExplanationService(Result.failure(BlueLmException.RateLimited))

        val vm = KnowledgeCardViewModel(
            scenarioId = "scenario_night_market_job_scam",
            optionId = "opt_pay_deposit",
            profile = profile,
            service = service,
        )

        val state = vm.uiState.value
        assertTrue(state is CardUiState.Error)
        assertEquals("請求太頻繁,請稍候再試。", (state as CardUiState.Error).message)
    }

    @Test
    fun `retry calls the service again`() = runTest {
        val service = FakeRiskExplanationService(Result.failure(BlueLmException.Unknown))
        val vm = KnowledgeCardViewModel("scenario_night_market_job_scam", "opt_ignore", profile, service)

        vm.retry()

        assertEquals(2, service.callCount)
    }

    @Test
    fun `useFallback produces Success from ScenarioContent fallback copy without calling the service again`() = runTest {
        val service = FakeRiskExplanationService(Result.failure(BlueLmException.QuotaExceeded))
        val vm = KnowledgeCardViewModel("scenario_night_market_job_scam", "opt_pay_deposit", profile, service)

        vm.useFallback()

        val state = vm.uiState.value
        assertTrue(state is CardUiState.Success)
        val explanation = (state as CardUiState.Success).explanation
        assertEquals(RiskLevel.HIGH, explanation.riskLevel)
        assertTrue(explanation.explanation.contains("预收费诈骗"))
        assertEquals(1, service.callCount)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:testDebugUnitTest --tests "com.example.finmaze.ui.card.KnowledgeCardViewModelTest"`
Expected: FAIL — `KnowledgeCardViewModel`/`CardUiState` don't exist yet.

- [ ] **Step 3: Create `KnowledgeCardViewModel.kt`**

```kotlin
package com.example.finmaze.ui.card

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finmaze.domain.BlueLmException
import com.example.finmaze.domain.RiskExplanationService
import com.example.finmaze.domain.ScenarioContent
import com.example.finmaze.domain.model.RiskExplanation
import com.example.finmaze.domain.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CardUiState {
    data object Loading : CardUiState
    data class Success(val explanation: RiskExplanation) : CardUiState
    data class Error(val message: String) : CardUiState
}

class KnowledgeCardViewModel(
    private val scenarioId: String,
    private val optionId: String,
    private val profile: UserProfile,
    private val service: RiskExplanationService,
) : ViewModel() {

    private val _uiState = MutableStateFlow<CardUiState>(CardUiState.Loading)
    val uiState: StateFlow<CardUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun retry() = load()

    fun useFallback() {
        val scenario = ScenarioContent.byId.getValue(scenarioId)
        val option = scenario.options.first { it.id == optionId }
        val fallback = scenario.fallback.getValue(optionId)
        _uiState.value = CardUiState.Success(
            RiskExplanation(scenarioId, option.riskLevel, fallback.explanation, fallback.advice)
        )
    }

    private fun load() {
        _uiState.value = CardUiState.Loading
        viewModelScope.launch {
            val result = service.explain(scenarioId, optionId, profile)
            _uiState.value = result.fold(
                onSuccess = { CardUiState.Success(it) },
                onFailure = { throwable ->
                    val message = (throwable as? BlueLmException)?.message ?: "發生未知錯誤,請重試。"
                    CardUiState.Error(message)
                },
            )
        }
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :app:testDebugUnitTest --tests "com.example.finmaze.ui.card.KnowledgeCardViewModelTest"`
Expected: PASS (4 tests).

- [ ] **Step 5: Create `KnowledgeCardScreen.kt`**

```kotlin
package com.example.finmaze.ui.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.finmaze.data.BlueLmRiskExplanationService
import com.example.finmaze.data.remote.NetworkModule
import com.example.finmaze.domain.model.RiskLevel
import com.example.finmaze.state.SessionViewModel
import com.example.finmaze.ui.components.DisclaimerBlock
import com.example.finmaze.ui.theme.FinMazeExtendedTheme

@Composable
fun KnowledgeCardScreen(
    nodeId: String,
    sessionViewModel: SessionViewModel,
    onBackToMap: () -> Unit,
    onViewReport: () -> Unit,
) {
    val sessionState by sessionViewModel.state.collectAsStateWithLifecycle()
    val nodeState = sessionState.nodes.find { it.node.id == nodeId } ?: return
    val optionId = sessionState.decisions[nodeId] ?: return
    val profile = sessionState.profile ?: return

    val service = androidx.compose.runtime.remember { BlueLmRiskExplanationService(NetworkModule.api) }
    val cardViewModel = viewModel<KnowledgeCardViewModel>(
        factory = viewModelFactory {
            initializer {
                KnowledgeCardViewModel(nodeState.node.scenarioId, optionId, profile, service)
            }
        }
    )
    val uiState by cardViewModel.uiState.collectAsStateWithLifecycle()
    val isLastNode = sessionState.nodes.indexOf(nodeState) == sessionState.nodes.lastIndex

    LaunchedEffect(uiState) {
        val success = uiState as? CardUiState.Success ?: return@LaunchedEffect
        sessionViewModel.completeNode(nodeId, success.explanation)
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(nodeState.node.title) }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            when (val state = uiState) {
                is CardUiState.Loading -> {
                    CircularProgressIndicator()
                    Text("AI 正在生成風險解說...", style = MaterialTheme.typography.bodyLarge)
                }

                is CardUiState.Error -> {
                    Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = cardViewModel::retry) { Text("重試") }
                        OutlinedButton(onClick = cardViewModel::useFallback) { Text("仍要繼續(查看基本說明)") }
                    }
                }

                is CardUiState.Success -> {
                    RiskBadge(state.explanation.riskLevel)
                    Text(state.explanation.explanation, style = MaterialTheme.typography.bodyLarge)
                    Text("學習建議:${state.explanation.advice}", style = MaterialTheme.typography.bodyLarge)
                    DisclaimerBlock()
                    Text(
                        "已收錄至背包",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = onBackToMap) { Text("返回地圖") }
                        if (isLastNode) {
                            Button(onClick = onViewReport) { Text("查看素養報告") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RiskBadge(riskLevel: RiskLevel) {
    val colors = FinMazeExtendedTheme.colors
    val (background, foreground, icon) = when (riskLevel) {
        RiskLevel.HIGH -> Triple(colors.riskHighBg, colors.riskHighFg, "⚠")
        RiskLevel.MEDIUM -> Triple(colors.riskMediumBg, colors.riskMediumFg, "◐")
        RiskLevel.SAFE -> Triple(colors.riskSafeBg, colors.riskSafeFg, "✓")
    }
    Surface(color = background, contentColor = foreground, shape = MaterialTheme.shapes.small) {
        Text(
            text = "$icon ${riskLevel.label}",
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
```

- [ ] **Step 6: Wire it into `FinMazeApp.kt`**

Replace the `composable(FinMazeDestinations.CARD) { ... }` block with:

```kotlin
        composable(FinMazeDestinations.CARD) { backStackEntry ->
            val nodeId = backStackEntry.arguments?.getString("nodeId").orEmpty()
            com.example.finmaze.ui.card.KnowledgeCardScreen(
                nodeId = nodeId,
                sessionViewModel = sessionViewModel,
                onBackToMap = { navController.popBackStack(FinMazeDestinations.MAP, inclusive = false) },
                onViewReport = { navController.navigate(FinMazeDestinations.REPORT) },
            )
        }
```

- [ ] **Step 7: Verify it compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 8: Manual verification (requires a real or placeholder `BLUELM_APP_KEY`)**

Run: `./gradlew :app:installDebug`, walk 首頁 → 地圖 → 節點 1 → 選一個選項 → 知識卡頁。
Expected:
- Loading 態短暫顯示 spinner + 文字。
- Success 態:風險徽章同時有顏色、圖示與文字(例如紅底 + ⚠ + 「高風險」),下方顯示 AI 解說與「學習建議:」開頭的建議,再下方是不小的、對比清楚的免責聲明區塊,再下方「已收錄至背包」提示。
- 因為這是節點 1(非最後一個),「查看素養報告」按鈕不出現,只有「返回地圖」。
- 手動測試 Error 態:暫時把 `local.properties` 的 `BLUELM_APP_KEY` 改成錯的值重新安裝,應看到錯誤訊息 + 「重試」+ 「仍要繼續(查看基本說明)」兩個按鈕;點「仍要繼續」應立即顯示 §6 的兜底文案並一樣寫入背包,不會卡住流程。測完後把 AppKey 改回正確值。
- 返回地圖後節點 1 應變成 ✅ COMPLETED、節點 2 變成 🔓 UNLOCKED(呼應 Task 10 的地圖驗證)。

- [ ] **Step 9: Commit**

```bash
git add app/src/main/java/com/example/finmaze/ui/card app/src/main/java/com/example/finmaze/ui/components app/src/main/java/com/example/finmaze/FinMazeApp.kt app/src/test/java/com/example/finmaze/ui/card
git commit -m "feat: implement KnowledgeCardScreen with 3-state UI, risk badge and fallback copy"
```

---

### Task 13: BackpackScreen

**Files:**
- Create: `app/src/main/java/com/example/finmaze/ui/backpack/BackpackScreen.kt`
- Modify: `app/src/main/java/com/example/finmaze/FinMazeApp.kt` (replace the `BACKPACK` placeholder)

**Interfaces:**
- Consumes: `SessionViewModel.state` (Task 5), `FinMazeExtendedTheme.colors` (Task 2).
- Produces: `BackpackScreen(sessionViewModel, onBack: () -> Unit)`.

- [ ] **Step 1: Create `BackpackScreen.kt`**

```kotlin
package com.example.finmaze.ui.backpack

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.finmaze.domain.model.RiskExplanation
import com.example.finmaze.domain.model.RiskLevel
import com.example.finmaze.state.SessionViewModel
import com.example.finmaze.ui.theme.FinMazeExtendedTheme

@Composable
fun BackpackScreen(sessionViewModel: SessionViewModel, onBack: () -> Unit) {
    val state by sessionViewModel.state.collectAsStateWithLifecycle()
    var expanded by remember { mutableStateOf<RiskExplanation?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("背包") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Text("←", style = MaterialTheme.typography.titleLarge) }
                },
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(state.nodes, key = { it.node.id }) { nodeState ->
                val explanation = state.explanations[nodeState.node.id]
                if (explanation != null) {
                    CollectedCard(nodeState.node.title, explanation, onClick = { expanded = explanation })
                } else {
                    PlaceholderCard(nodeState.node.title)
                }
            }
        }
    }

    expanded?.let { explanation ->
        AlertDialog(
            onDismissRequest = { expanded = null },
            confirmButton = { TextButton(onClick = { expanded = null }) { Text("關閉") } },
            title = { Text(explanation.riskLevel.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(explanation.explanation)
                    Text("學習建議:${explanation.advice}")
                }
            },
        )
    }
}

@Composable
private fun CollectedCard(title: String, explanation: RiskExplanation, onClick: () -> Unit) {
    val colors = FinMazeExtendedTheme.colors
    val (background, foreground) = when (explanation.riskLevel) {
        RiskLevel.HIGH -> colors.riskHighBg to colors.riskHighFg
        RiskLevel.MEDIUM -> colors.riskMediumBg to colors.riskMediumFg
        RiskLevel.SAFE -> colors.riskSafeBg to colors.riskSafeFg
    }
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = background, contentColor = foreground),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(explanation.riskLevel.label, style = MaterialTheme.typography.labelLarge)
            Text(
                explanation.explanation,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun PlaceholderCard(title: String) {
    val colors = FinMazeExtendedTheme.colors
    Card(colors = CardDefaults.cardColors(containerColor = colors.nodeLockedBg, contentColor = colors.nodeLockedFg)) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("🔒", style = MaterialTheme.typography.headlineMedium)
            Text(title, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            Text("未收集", style = MaterialTheme.typography.labelSmall)
        }
    }
}
```

- [ ] **Step 2: Wire it into `FinMazeApp.kt`**

Replace the `composable(FinMazeDestinations.BACKPACK) { ... }` block with:

```kotlin
        composable(FinMazeDestinations.BACKPACK) {
            com.example.finmaze.ui.backpack.BackpackScreen(
                sessionViewModel = sessionViewModel,
                onBack = { navController.popBackStack() },
            )
        }
```

- [ ] **Step 3: Verify it compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 4: Manual verification**

Run: `./gradlew :app:installDebug`, complete node 1 then open 背包 from the map.
Expected: node 1 顯示為彩色卡片(依風險等級底色)且可點擊展開完整解說;節點 2、3 顯示灰階「未收集」佔位卡片,無法展開任何內容(沒有 `onClick`)。

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/finmaze/ui/backpack app/src/main/java/com/example/finmaze/FinMazeApp.kt
git commit -m "feat: implement BackpackScreen with collected and placeholder cards"
```

---

### Task 14: ReportScreen

**Files:**
- Create: `app/src/main/java/com/example/finmaze/ui/report/ReportScreen.kt`
- Modify: `app/src/main/java/com/example/finmaze/FinMazeApp.kt` (replace the `REPORT` placeholder)

**Interfaces:**
- Consumes: `SessionViewModel.state` (Task 5), `ScenarioContent` (Task 4), `DisclaimerBlock` (Task 12), `FinMazeExtendedTheme.colors` (Task 2). `sessionViewModel.reset()` and the navigate-with-`popUpTo(0)` restart logic were already wired in Task 6 — this task does not touch that.
- Produces: `ReportScreen(sessionViewModel, onViewBackpack: () -> Unit, onRestart: () -> Unit)`.

- [ ] **Step 1: Create `ReportScreen.kt`**

```kotlin
package com.example.finmaze.ui.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.finmaze.domain.ScenarioContent
import com.example.finmaze.domain.model.RiskLevel
import com.example.finmaze.state.SessionViewModel
import com.example.finmaze.ui.components.DisclaimerBlock
import com.example.finmaze.ui.theme.FinMazeExtendedTheme

@Composable
fun ReportScreen(
    sessionViewModel: SessionViewModel,
    onViewBackpack: () -> Unit,
    onRestart: () -> Unit,
) {
    val state by sessionViewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("你的反詐素養小結") }) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            state.profile?.let { profile ->
                Text(
                    "${profile.ageGroup.label} · 金融知識水平:${profile.financeLevel.label}",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            state.nodes.forEachIndexed { index, nodeState ->
                val optionId = state.decisions[nodeState.node.id]
                val optionText = ScenarioContent.byId[nodeState.node.scenarioId]
                    ?.options
                    ?.find { it.id == optionId }
                    ?.text
                val riskLevel = state.explanations[nodeState.node.id]?.riskLevel
                ReportRow(order = index + 1, title = nodeState.node.title, optionText = optionText, riskLevel = riskLevel)
            }

            DisclaimerBlock()

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onViewBackpack) { Text("查看背包") }
                Button(onClick = onRestart) { Text("重新開始") }
            }
        }
    }
}

@Composable
private fun ReportRow(order: Int, title: String, optionText: String?, riskLevel: RiskLevel?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("$order. $title", style = MaterialTheme.typography.titleMedium)
        if (optionText != null) {
            Text("你的選擇:「$optionText」", style = MaterialTheme.typography.bodyMedium)
        }
        riskLevel?.let { level ->
            val colors = FinMazeExtendedTheme.colors
            val (background, foreground) = when (level) {
                RiskLevel.HIGH -> colors.riskHighBg to colors.riskHighFg
                RiskLevel.MEDIUM -> colors.riskMediumBg to colors.riskMediumFg
                RiskLevel.SAFE -> colors.riskSafeBg to colors.riskSafeFg
            }
            Surface(color = background, contentColor = foreground, shape = MaterialTheme.shapes.small) {
                Text(
                    "風險等級:${level.label}",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
```

- [ ] **Step 2: Wire it into `FinMazeApp.kt`**

Replace the `composable(FinMazeDestinations.REPORT) { ... }` block with:

```kotlin
        composable(FinMazeDestinations.REPORT) {
            com.example.finmaze.ui.report.ReportScreen(
                sessionViewModel = sessionViewModel,
                onViewBackpack = { navController.navigate(FinMazeDestinations.BACKPACK) },
                onRestart = {
                    sessionViewModel.reset()
                    navController.navigate(FinMazeDestinations.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }
```

- [ ] **Step 3: Delete the now-unused `PlaceholderScreen` helper from `FinMazeApp.kt`**

Every one of the six routes now points at a real screen (Home: Task 7, Map: Task 10, Scenario: Task 11, Card: Task 12, Backpack: Task 13, Report: this task), so the `PlaceholderScreen` private composable added in Task 6 has no callers left. Delete this whole function from `FinMazeApp.kt`:

```kotlin
@Composable
private fun PlaceholderScreen(title: String, actions: @Composable () -> Unit) {
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            actions()
        }
    }
}
```

Also remove any now-unused imports this deletion leaves behind in `FinMazeApp.kt` (`Arrangement`, `Column`, `Scaffold`, `Text`, `Alignment`, `dp`, `MaterialTheme` may still be needed elsewhere in the file — check before removing each one; Android Studio's "Optimize Imports" is the fastest way to do this safely).

- [ ] **Step 4: Verify it compiles**

Run: `./gradlew :app:compileDebugKotlin`
Expected: `BUILD SUCCESSFUL`, no unused-symbol warnings for `PlaceholderScreen`.

- [ ] **Step 5: Manual verification**

Run: `./gradlew :app:installDebug`, complete all 3 nodes, then open 素養報告 from the map.
Expected: 顯示畫像摘要、3 筆「節點名稱→你的選擇→風險等級」條列(風險等級徽章顏色與知識卡頁一致)、免責聲明區塊(視覺層級與知識卡頁相同,不是灰階小字)、「查看背包」與「重新開始」按鈕。點「重新開始」應回到首頁且首頁的選項都恢復未選狀態,再次進地圖確認 3 個節點都重新回到 🔒/🔓 初始狀態(節點1 UNLOCKED、其餘 LOCKED)。

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/finmaze/ui/report app/src/main/java/com/example/finmaze/FinMazeApp.kt
git commit -m "feat: implement ReportScreen with per-node results and disclaimer"
```

---

### Task 15: Full test suite + SPEC §11 Definition-of-Done walkthrough

**Files:** none (verification-only task; fix forward into the relevant task's files if something fails).

**Interfaces:** none produced — this is the plan's exit gate.

- [ ] **Step 1: Run the full unit test suite**

Run: `./gradlew :app:testDebugUnitTest`
Expected: `BUILD SUCCESSFUL`, all suites green — `DomainModelsTest`, `ScenarioContentTest`, `SessionViewModelTest`, `FinMazeDestinationsTest`, `BlueLmErrorMapperTest`, `RiskExplanationPromptBuilderTest`, `RiskExplanationResponseParserTest`, `KnowledgeCardViewModelTest`.

- [ ] **Step 2: Full release-shaped build**

Run: `./gradlew :app:assembleDebug`
Expected: `BUILD SUCCESSFUL`, produces `app/build/outputs/apk/debug/app-debug.apk`.

- [ ] **Step 3: Install on a real vivo (or any API 26+) device and walk the full loop end-to-end**

Run: `./gradlew :app:installDebug`, then manually complete: 首頁 → 地圖 → 節點1→情境→知識卡 → 地圖 → 節點2→情境→知識卡 → 地圖 → 節點3→情境→知識卡(出現「查看素養報告」)→ 報告 → 背包 → 重新開始 → 回到首頁。

- [ ] **Step 4: Walk every SPEC §11 Definition-of-Done line item and confirm each one**

| # | DoD item (SPEC §11) | Confirmed by |
|---|---|---|
| 1 | 可在 minSdk 26 真機安裝並啟動,單一 Activity + Compose Navigation | Step 3 |
| 2 | 首頁 → 地圖 → 3 節點 → 報告 → 重新開始完整走通 | Step 3 |
| 3 | 地圖用 osmdroid 正確顯示逢甲校園底圖與 3 節點圖標,狀態視覺區分正確 | Task 10 manual check |
| 4 | 定位權限流程正確(同意顯示藍點;拒絕不阻斷) | Task 10 manual check |
| 5 | 3 節點皆能成功呼叫 BlueLM(`Doubao-Seed-2.0-pro`),顯示解說+學習建議 | Task 12 manual check with a real `BLUELM_APP_KEY` |
| 6 | 風險等級由選項固定映射正確顯示 | `ScenarioContentTest` (Task 4) + Task 12 manual check |
| 7 | 網路失敗/限流/當日用量/內容攔截皆有明確提示與重試,不 crash,可用兜底文案完成流程 | `BlueLmErrorMapperTest` (Task 8) + Task 12 manual Error-state check |
| 8 | 背包頁正確顯示已收錄卡片與未收集佔位卡片 | Task 13 manual check |
| 9 | 報告頁簡易條列 3 筆結果,免責聲明出現在知識卡頁與報告頁 | Task 14 manual check |
| 10 | 首頁無任何個資欄位,只有年齡段與金融知識水平 | Task 7 Step 3 manual re-read |
| 11 | AppKey 僅存於 `local.properties`,版控中無明文金鑰 | Run `git log -p -- local.properties app/build.gradle.kts \| grep -i BLUELM_APP_KEY` and confirm only the placeholder line from Task 1 Step 4 ever appears, never a real key |
| 12 | 定位資料僅單次讀取,不記錄軌跡、不持久化、不上傳 | Re-read `PlayerLocationProvider.kt` (Task 10) — confirm it has no loop, no storage write, no upload call |
| 13 | 未實作任何 §12 Non-Goals 清單中的功能 | Re-read §12 in `SPEC.md` line by line against the shipped code — confirm no distance-gating, no voice entry, no extra scenarios, no AI-generated story, no real multiplayer, no token economy, no login, no backend sync, no background location, no monetization |

- [ ] **Step 5: If any row fails, fix forward**

Do not patch around a failing DoD row with a workaround — go back to the task that owns that file, fix it there, re-run that task's own verification, then re-run this task's Step 1–4.

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "chore: verify FinMaze MVP v2 against SPEC Definition of Done"
```
