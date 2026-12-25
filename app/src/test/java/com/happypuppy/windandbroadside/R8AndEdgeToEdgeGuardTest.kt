package com.happypuppy.windandbroadside

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class R8AndEdgeToEdgeGuardTest {
    private fun resolveAppDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "proguard-rules.pro").exists()) cwd else File(cwd, "app")
    }

    @Test
    fun proguardRulesAvoidBlanketLibgdxKeepWildcards() {
        val proguardRules = File(resolveAppDir(), "proguard-rules.pro").readText()
        val activeLines = proguardRules.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .joinToString("\n")

        assertTrue(
            "proguard-rules.pro must not keep com.badlogic.gdx.backends.android.**",
            !activeLines.contains("com.badlogic.gdx.backends.android.**"),
        )
        assertTrue(
            "proguard-rules.pro must not keep com.badlogic.gdx.graphics.**",
            !activeLines.contains("com.badlogic.gdx.graphics.**"),
        )
        assertTrue(
            "proguard-rules.pro must not keep com.badlogic.gdx.utils.**",
            !activeLines.contains("com.badlogic.gdx.utils.**"),
        )
        assertTrue(
            "proguard-rules.pro must not suppress all libGDX warnings with -dontwarn com.badlogic.gdx.**",
            !activeLines.contains("-dontwarn com.badlogic.gdx.**"),
        )
        assertTrue(
            "proguard-rules.pro must preserve JNI native methods and descriptors",
            activeLines.contains("-keepclasseswithmembernames,includedescriptorclasses") &&
                activeLines.contains("native <methods>;"),
        )
    }

    @Test
    fun api35StylesOmitDeprecatedBarColorsAndUseAlwaysCutout() {
        val stylesV35File = File(resolveAppDir(), "src/main/res/values-v35/styles.xml")
        assertTrue("values-v35/styles.xml must exist", stylesV35File.exists())
        val stylesV35Xml = stylesV35File.readText()

        assertTrue(
            "values-v35/styles.xml must override WindBroadsideTheme.Base",
            stylesV35Xml.contains("WindBroadsideTheme.Base"),
        )
        assertTrue(
            "values-v35/styles.xml must set windowBackground",
            stylesV35Xml.contains("android:windowBackground"),
        )
        assertTrue(
            "values-v35/styles.xml must set always cutout mode",
            stylesV35Xml.contains("always"),
        )
        assertTrue(
            "values-v35/styles.xml must omit deprecated statusBarColor",
            !stylesV35Xml.contains("android:statusBarColor"),
        )
        assertTrue(
            "values-v35/styles.xml must omit deprecated navigationBarColor",
            !stylesV35Xml.contains("android:navigationBarColor"),
        )
    }

    @Test
    fun privacyPolicyUrlMatchesStoreListingAndAvoidsDeadLowercaseSlug() {
        val appDir = resolveAppDir()
        val repoDir = appDir.parentFile ?: appDir
        val launcherSrc = File(appDir, "src/main/java/com/happypuppy/windandbroadside/AndroidLauncher.kt").readText()
        val storeListing = File(repoDir, "docs/store-assets/store_listing.md").readText()
        val urlRegex = Regex("""https://guyguy2\.github\.io/[A-Za-z0-9_-]+/privacy\.html""")
        val expectedUrl = urlRegex.find(storeListing)?.value
            ?: error("Privacy Policy URL missing from docs/store-assets/store_listing.md")

        assertTrue(
            "AndroidLauncher.kt must contain exact Privacy Policy URL $expectedUrl",
            launcherSrc.contains(expectedUrl),
        )
        assertTrue(
            "AndroidLauncher.kt must not contain dead lowercase wind-and-broadside privacy URL",
            !launcherSrc.contains("https://guyguy2.github.io/wind-and-broadside/privacy.html"),
        )
    }

    @Test
    fun backupAndDataExtractionRulesMatchGameRepositoryPrefsName() {
        val appDir = resolveAppDir()
        val repoSrc = File(appDir, "src/main/java/com/happypuppy/windandbroadside/data/GameRepository.kt").readText()
        val prefsMatch = Regex("""PREFS_NAME\s*=\s*"([^"]+)"""").find(repoSrc)
            ?: error("PREFS_NAME not found in GameRepository.kt")
        val expectedXmlPath = "${prefsMatch.groupValues[1]}.xml"

        val backupXml = File(appDir, "src/main/res/xml/backup_rules.xml").readText()
        val extractXml = File(appDir, "src/main/res/xml/data_extraction_rules.xml").readText()

        assertTrue("backup_rules.xml must include $expectedXmlPath", backupXml.contains(expectedXmlPath))
        assertTrue("backup_rules.xml must not reference another app's prefs", !backupXml.contains("chopper_and_buggy"))
        assertTrue("data_extraction_rules.xml must include $expectedXmlPath", extractXml.contains(expectedXmlPath))
        assertTrue("data_extraction_rules.xml must not reference another app's prefs", !extractXml.contains("chopper_and_buggy"))
    }

    @Test
    fun androidLauncherCachesSystemReducedMotionInsteadOfPerFrameSettingsIpc() {
        val appDir = resolveAppDir()
        val launcherSrc = File(appDir, "src/main/java/com/happypuppy/windandbroadside/AndroidLauncher.kt").readText()

        assertTrue(
            "AndroidLauncher.kt must not pass ::readSystemReducedMotion directly to per-frame provider",
            !launcherSrc.contains("systemReducedMotionProvider = ::readSystemReducedMotion"),
        )
        assertTrue(
            "AndroidLauncher.kt must cache system reduced motion in a @Volatile field",
            launcherSrc.contains("cachedSystemReducedMotion"),
        )
    }

    @Test
    fun manifestDeclaresGameAppCategoryAndLargeScreenConfigChanges() {
        val appDir = resolveAppDir()
        val manifest = File(appDir, "src/main/AndroidManifest.xml").readText()

        assertTrue(
            "AndroidManifest.xml must declare android:appCategory=\"game\"",
            manifest.contains("""android:appCategory="game""""),
        )
        assertTrue(
            "AndroidManifest.xml configChanges must include smallestScreenSize",
            manifest.contains("smallestScreenSize"),
        )
        assertTrue(
            "AndroidManifest.xml configChanges must include density",
            manifest.contains("density"),
        )
        assertTrue(
            "AndroidManifest.xml configChanges must include uiMode",
            manifest.contains("uiMode"),
        )
    }
}
