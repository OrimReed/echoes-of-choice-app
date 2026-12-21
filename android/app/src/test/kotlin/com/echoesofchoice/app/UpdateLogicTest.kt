package com.echoesofchoice.app

import com.echoesofchoice.app.data.AppConfigUpdateInfo
import com.echoesofchoice.app.data.ExportAndUpdateHelper
import com.echoesofchoice.app.ui.components.isValidHttpsCoverUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLogicTest {

  private val baseConfig = AppConfigUpdateInfo(
    latestVersion = "9.0.0",
    latestVersionCode = 44,
    apkUrl = "https://github.com/OrimReed/echoes-of-choice-app/releases/download/v9.0.0/Echoes-of-Choice.apk",
    latestBetaTag = "v9.1.0-beta.1",
    latestBetaCode = 45,
    latestBetaUrl = "https://github.com/OrimReed/echoes-of-choice-app/releases/download/v9.1.0-beta.1/Echoes-of-Choice.apk",
    minVersionCode = 1,
  )

  @Test
  fun stableUserIgnoresBetaRelease() {
    val eval = ExportAndUpdateHelper.evaluateUpdate(baseConfig, installedVersionCode = 44, betaEnabled = false)
    assertFalse(eval.hasUpdate)
    assertFalse(eval.isBeta)
  }

  @Test
  fun betaUserSeesNewerBetaWithExactTagUrl() {
    val eval = ExportAndUpdateHelper.evaluateUpdate(baseConfig, installedVersionCode = 44, betaEnabled = true)
    assertTrue(eval.hasUpdate)
    assertTrue(eval.isBeta)
    assertEquals(45, eval.targetVersionCode)
    assertEquals("v9.1.0-beta.1", eval.targetVersionLabel)
    assertTrue(eval.downloadUrl.contains("/releases/download/v9.1.0-beta.1/"))
  }

  @Test
  fun togglingBetaOffNeverDowngrades() {
    val eval = ExportAndUpdateHelper.evaluateUpdate(baseConfig, installedVersionCode = 45, betaEnabled = false)
    assertFalse(eval.hasUpdate)
  }

  @Test
  fun betaUserGraduatesCleanlyToNewerStable() {
    val promoted = baseConfig.copy(
      latestVersion = "9.1.0",
      latestVersionCode = 46,
      apkUrl = "https://github.com/OrimReed/echoes-of-choice-app/releases/download/v9.1.0/Echoes-of-Choice.apk",
    )
    val eval = ExportAndUpdateHelper.evaluateUpdate(promoted, installedVersionCode = 45, betaEnabled = true)
    assertTrue(eval.hasUpdate)
    assertFalse(eval.isBeta)
    assertEquals(46, eval.targetVersionCode)
    assertEquals("v9.1.0", eval.targetVersionLabel)
  }

  @Test
  fun minVersionCodeFlagsRequiredUpdate() {
    val gated = baseConfig.copy(minVersionCode = 44)
    val eval = ExportAndUpdateHelper.evaluateUpdate(gated, installedVersionCode = 43, betaEnabled = false)
    assertTrue(eval.hasUpdate)
    assertTrue(eval.isRequired)
  }

  @Test
  fun semverFallbackOrdersPrereleaseBeforeStable() {
    assertTrue(ExportAndUpdateHelper.isVersionNameNewer("9.1.0", "9.1.0-beta.1"))
    assertTrue(ExportAndUpdateHelper.isVersionNameNewer("9.1.0-beta.2", "9.1.0-beta.1"))
    assertFalse(ExportAndUpdateHelper.isVersionNameNewer("9.1.0-beta.1", "9.1.0"))
    assertFalse(ExportAndUpdateHelper.isVersionNameNewer("weird-tag", "9.0.0"))
  }

  @Test
  fun urlValidatorsRejectUnsafeSchemes() {
    assertTrue(ExportAndUpdateHelper.isAllowedReleaseUrl("https://github.com/OrimReed/echoes-of-choice-app/releases/download/v9.1.0-beta.1/Echoes-of-Choice.apk"))
    assertFalse(ExportAndUpdateHelper.isAllowedReleaseUrl("http://github.com/OrimReed/echoes-of-choice-app/releases/download/v9.1.0/Echoes-of-Choice.apk"))
    assertFalse(ExportAndUpdateHelper.isAllowedReleaseUrl("https://evil.example.com/app.apk"))

    assertTrue(isValidHttpsCoverUrl("https://example.supabase.co/storage/v1/object/public/book-covers/a.webp"))
    assertFalse(isValidHttpsCoverUrl("http://example.com/a.webp"))
    assertFalse(isValidHttpsCoverUrl("file:///sdcard/a.jpg"))
    assertFalse(isValidHttpsCoverUrl("content://media/123"))
  }
}
