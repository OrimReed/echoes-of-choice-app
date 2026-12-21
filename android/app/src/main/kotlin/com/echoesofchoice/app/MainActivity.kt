package com.echoesofchoice.app

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.echoesofchoice.app.data.CrashReporter
import com.echoesofchoice.app.data.FeaturedBookCatalog
import com.echoesofchoice.app.ui.UpdateCheckState
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.RunLifecycleState
import com.echoesofchoice.app.notifications.UpdateCheckWorker
import com.echoesofchoice.app.security.AppIntegrityGuard
import com.echoesofchoice.app.ui.AppScreen
import com.echoesofchoice.app.ui.EchoesViewModel
import com.echoesofchoice.app.ui.auth.AuthScreen
import com.echoesofchoice.app.ui.home.CustomPrologueScreen
import com.echoesofchoice.app.ui.home.CustomTaleScreen
import com.echoesofchoice.app.ui.home.FeaturedCatalogScreen
import com.echoesofchoice.app.ui.home.FinishedShelfScreen
import com.echoesofchoice.app.ui.story.SequelSetupSheet
import com.echoesofchoice.app.ui.home.FirstLaunchIntroScreen
import com.echoesofchoice.app.ui.home.HomeScreen
import com.echoesofchoice.app.ui.home.IdentitySetupScreen
import com.echoesofchoice.app.ui.home.OrimGuideScreen
import com.echoesofchoice.app.ui.home.ReaderProfileScreen
import com.echoesofchoice.app.ui.home.SkillBuildScreen
import com.echoesofchoice.app.ui.home.StoryCoverScreen
import com.echoesofchoice.app.ui.settings.DevDashboardScreen
import com.echoesofchoice.app.ui.settings.SettingsScreen
import com.echoesofchoice.app.ui.story.BookReaderScreen
import com.echoesofchoice.app.ui.story.EpilogueScreen
import com.echoesofchoice.app.ui.story.PdfExportBottomSheet
import com.echoesofchoice.app.ui.story.ProfileScreen
import com.echoesofchoice.app.ui.story.StoryScreen
import com.echoesofchoice.app.ui.theme.EchoesTheme

class MainActivity : ComponentActivity() {
  private var activeVm: EchoesViewModel? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    CrashReporter.install(applicationContext)
    enableEdgeToEdge()
    setContent {
      val isTrusted = remember { AppIntegrityGuard.isSignatureTrusted(this@MainActivity) }
      if (!isTrusted) {
        TamperedBuildScreen(
          onOpenOfficialReleases = {
            startActivity(
              Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://github.com/OrimReed/echoes-of-choice-app/releases/latest/download/Echoes-of-Choice.apk"),
              ),
            )
          },
        )
        return@setContent
      }

      val vm: EchoesViewModel = viewModel()
      activeVm = vm
      CrashReporter.updateScreenProvider { vm.currentScreen.name }

      LaunchedEffect(intent?.data) {
        intent?.data?.let { vm.handleAuthRedirect(it) }
      }
      LaunchedEffect(intent) {
        val updateUrl = intent?.getStringExtra(UpdateCheckWorker.EXTRA_UPDATE_APK_URL).orEmpty()
        if (updateUrl.isNotBlank()) {
          intent?.removeExtra(UpdateCheckWorker.EXTRA_UPDATE_APK_URL)
          vm.openReleaseUrl(updateUrl)
        }
      }

      EchoesTheme(readingTheme = vm.settings.theme) {
        var exportTargetSnapshot by remember { mutableStateOf<FullSaveSnapshot?>(null) }
        var sequelTargetSnapshot by remember { mutableStateOf<FullSaveSnapshot?>(null) }

        when (vm.currentScreen) {
          AppScreen.AUTH -> AuthScreen(
            isLoading = vm.authLoading,
            errorMessage = vm.authError,
            infoMessage = vm.authInfo,
            onSignIn = vm::signIn,
            onSignUp = vm::signUp,
            onForgotPassword = vm::sendPasswordReset,
            onGoogleSignIn = {
              val url = vm.googleOAuthUrl()
              runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                .onFailure { vm.reportAuthError("No web browser found to open Google sign-in.") }
            },
            onClearMessages = vm::clearAuthMessages,
            onBack = vm::goBackFromAuth,
          )

          AppScreen.INTRO -> FirstLaunchIntroScreen(
            initialAgeTier = vm.ageTier,
            initialGenres = vm.preferredGenres,
            initialName = vm.lastPlayerName,
            initialPronouns = vm.lastPronouns,
            onComplete = { ageTier, genres, name, pronouns, launchGuide ->
              vm.completeOnboarding(ageTier, genres, name, pronouns, launchGuide)
            },
          )

          AppScreen.ORIM_GUIDE -> OrimGuideScreen(
            proseSizeSp = vm.settings.proseSizeSp,
            onSkipToLibrary = vm::completeOrimGuide,
            onFinishGuide = vm::completeOrimGuide,
          )

          AppScreen.HOME -> HomeScreen(
            savedRuns = vm.savedRuns,
            featuredBooks = vm.filteredAndSortedFeaturedBooks(),
            featuredBooksLoading = vm.featuredBooksLoading,
            onRetryFeaturedBooks = vm::refreshFeaturedBooks,
            onResumeRun = vm::resumeRun,
            onOpenBookReader = vm::openBookReader,
            onOpenFinishedShelf = { vm.navigateTo(AppScreen.FINISHED_SHELF) },
            onOpenFeaturedCatalog = { vm.navigateTo(AppScreen.FEATURED_CATALOG) },
            isPreferredMatch = vm::isBookPreferredMatch,
            defaultPlayerName = vm.lastPlayerName,
            profileLabel = vm.lastPlayerName.ifBlank { vm.authSession?.email ?: "" },
            onOpenStoryCover = vm::openStoryCover,
            onOpenCustomTale = { vm.navigateTo(AppScreen.CUSTOM_TALE) },
            onStartWildcard = { name, length ->
              vm.startCustomTale(
                playerName = name,
                pitch = "",
                genres = emptyList(),
                storyLength = length,
                isWildcard = true,
              )
            },
            onStartOrimGuide = { vm.startOrimGuide() },
            onDeleteRun = vm::deleteRun,
            onOpenProfile = { vm.navigateTo(AppScreen.READER_PROFILE) },
            onOpenSettings = { vm.navigateTo(AppScreen.SETTINGS) },
            onExportStory = { snap -> exportTargetSnapshot = snap },
            updateAvailableVersion = if (vm.updateBannerDismissed) null else (vm.updateCheckState as? UpdateCheckState.UpdateAvailable)?.latestVersion,
            onOpenUpdateRelease = {
              val url = (vm.updateCheckState as? UpdateCheckState.UpdateAvailable)?.releaseUrl
              if (!url.isNullOrBlank()) vm.openReleaseUrl(url)
            },
            onDismissUpdateBanner = vm::dismissUpdateBanner,
            globalNotice = vm.globalNotice,
            onDismissGlobalNotice = vm::dismissGlobalNotice,
            personalNotice = vm.personalNotice,
            onDismissPersonalNotice = vm::dismissPersonalNotice,
          )

          AppScreen.FEATURED_CATALOG -> FeaturedCatalogScreen(
            books = vm.filteredAndSortedFeaturedBooks(),
            savedRuns = vm.savedRuns,
            hasPreferredGenres = vm.preferredGenres.isNotEmpty(),
            isPreferredMatch = vm::isBookPreferredMatch,
            onSelectBook = vm::openStoryCover,
            onBack = { vm.navigateBack() },
          )

          AppScreen.READER_PROFILE -> ReaderProfileScreen(
            signedInEmail = vm.authSession?.email,
            inkwellStatus = vm.inkwellStatus,
            stats = vm.readerStats,
            isDevUser = vm.isDevUser,
            onOpenDevDashboard = vm::openDevDashboard,
            onSignIn = { vm.navigateTo(AppScreen.AUTH) },
            onSignOut = { vm.signOut() },
            onBack = { vm.navigateBack() },
          )

          AppScreen.FINISHED_SHELF -> {
            val finishedRuns = vm.savedRuns.filter {
              it.run.id != "orim_guide" && it.run.lifecycleState == RunLifecycleState.COMPLETED
            }
            FinishedShelfScreen(
              finishedRuns = finishedRuns,
              onOpenBookReader = vm::openBookReader,
              onExportStory = { snap -> exportTargetSnapshot = snap },
              onDeleteRun = vm::deleteRun,
              onBack = { vm.navigateBack() },
            )
          }

          AppScreen.BOOK_READER -> {
            val snap = vm.activeSnapshot
            if (snap != null) {
              BookReaderScreen(
                snapshot = snap,
                turns = vm.bookReaderTurns,
                isLoading = vm.bookReaderLoading,
                settings = vm.settings,
                onUpdateSettings = vm::updateSettings,
                onExportStory = { exportTargetSnapshot = snap },
                onContinueSaga = { sequelTargetSnapshot = snap },
                onBack = vm::goBackFromBookReader,
              )
            } else if (!vm.isGenerating) {
              vm.navigateTo(AppScreen.HOME)
            }
          }

          AppScreen.STORY_COVER -> {
            val template = vm.selectedCoverBook
            if (template != null) {
              StoryCoverScreen(
                template = template,
                onContinueToIdentity = { vm.navigateTo(AppScreen.IDENTITY_SETUP) },
                onBack = { vm.navigateBack() },
              )
            } else if (!vm.isGenerating) {
              vm.navigateTo(AppScreen.HOME)
            }
          }

          AppScreen.IDENTITY_SETUP -> {
            val template = vm.selectedCoverBook
            if (template != null) {
              IdentitySetupScreen(
                template = template,
                initialName = vm.pendingStoryName,
                initialPronouns = vm.pendingStoryPronouns,
                initialStakes = vm.pendingStoryStakes,
                initialLength = vm.pendingStoryLength,
                initialLoveInterest = vm.pendingStoryLoveInterest,
                onContinueToSkills = vm::proceedToSkillBuildFromIdentity,
                onBack = { vm.navigateBack() },
              )
            } else if (!vm.isGenerating) {
              vm.navigateTo(AppScreen.HOME)
            }
          }

          AppScreen.SKILL_BUILD -> {
            val isFromCustom = vm.pendingSkillSourceScreen == AppScreen.CUSTOM_PROLOGUE
            val snap = vm.activeSnapshot
            val template = vm.selectedCoverBook
            if (isFromCustom && snap != null) {
              SkillBuildScreen(
                storyTitle = snap.run.title,
                skillNames = snap.character.skills.map { it.name },
                recommendedPoints = emptyMap(),
                skillDescriptions = snap.run.skillDescriptions,
                isSubmitting = vm.isGenerating,
                errorMessage = vm.skillBuildError,
                onBeginStory = vm::finalizeCustomStorySkills,
                onBack = vm::goBackFromSkillBuild,
              )
            } else if (template != null) {
              SkillBuildScreen(
                storyTitle = template.title,
                skillNames = template.skills,
                recommendedPoints = template.recommendedSkillPoints,
                skillDescriptions = template.skillDescriptions.ifEmpty {
                  FeaturedBookCatalog.defaultSkillDescriptions(template.skills)
                },
                isSubmitting = vm.isGenerating,
                errorMessage = vm.skillBuildError,
                onBeginStory = vm::finalizeCuratedStory,
                onBack = vm::goBackFromSkillBuild,
              )
            } else if (!vm.isGenerating) {
              vm.navigateTo(AppScreen.HOME)
            }
          }

          AppScreen.CUSTOM_TALE -> CustomTaleScreen(
            initialName = vm.lastPlayerName,
            initialPronouns = vm.lastPronouns,
            onBack = { vm.navigateBack() },
            onStart = { name, pronouns, pitch, genres, length, stakes ->
              vm.startCustomTale(
                playerName = name,
                pitch = pitch,
                genres = genres,
                storyLength = length,
                isWildcard = false,
                pronouns = pronouns,
                stakesMode = stakes,
              )
            },
          )

          AppScreen.CUSTOM_PROLOGUE -> {
            val snap = vm.activeSnapshot
            if (snap != null) {
              CustomPrologueScreen(
                snapshot = snap,
                genreLabel = vm.customPrologueGenre,
                ctaLabel = vm.customPrologueCta,
                isGenerating = vm.isGenerating,
                setupError = vm.customSetupError,
                isSignedIn = vm.authSession != null,
                onSignIn = { vm.navigateTo(AppScreen.AUTH) },
                onRetrySetup = vm::retryCustomSetup,
                onEnterStory = vm::enterCustomPrologueStory,
                onBack = vm::goBackFromPrologue,
              )
            } else if (!vm.isGenerating) {
              vm.navigateTo(AppScreen.HOME)
            }
          }

          AppScreen.STORY -> {
            val snap = vm.activeSnapshot
            if (snap != null) {
              StoryScreen(
                snapshot = snap,
                turns = vm.activeTurns,
                streamingText = vm.streamingText,
                isGenerating = vm.isGenerating,
                pendingActionEcho = vm.pendingActionEcho,
                customInput = vm.customInputDraft,
                pendingUsedItem = vm.pendingUsedItem,
                onClearPendingUsedItem = vm::clearPendingUsedItem,
                hubFeedbackBanner = vm.hubFeedbackBanner,
                onClearHubFeedback = vm::clearHubFeedback,
                onHubAction = vm::triggerHubAction,
                onHubBack = vm::goBackInHub,
                onHubResumeAfterScene = vm::resumeHubAfterScene,
                onHubExit = vm::exitHubToNextChapter,
                offlineBanner = vm.offlineErrorBanner,
                offlineBannerRetryable = vm.offlineBannerRetryable,
                inkwellStatus = vm.inkwellStatus,
                isBetaOrDev = vm.isBetaOrDevUser,
                settings = vm.settings,
                chapterTransition = vm.pendingChapterTransition,
                onContinueChapter = vm::beginNextChapter,
                onUpdateSettings = vm::updateSettings,
                onFlagPage = { msg, cb ->
                  vm.submitFeedback(msg, category = "PAGE_FLAG") { ok, err ->
                    if (ok) Toast.makeText(this@MainActivity, "Page flagged — thank you!", Toast.LENGTH_SHORT).show()
                    cb(ok, err)
                  }
                },
                onCustomInputChange = { vm.customInputDraft = it },
                onSelectChoice = { choice -> vm.submitAction(choice, isCustomTyped = false) },
                onSubmitCustom = { text -> vm.submitAction(text, isCustomTyped = true) },
                onRetry = vm::retryLastAction,
                onDismissBanner = vm::dismissOfflineBanner,
                onBackToLibrary = { vm.navigateTo(AppScreen.HOME) },
                onOpenEpilogue = vm::completeActiveRunAndOpenEpilogue,
                onOpenProfile = { vm.navigateTo(AppScreen.PROFILE) },
                onOpenSettings = { vm.navigateTo(AppScreen.SETTINGS) },
              )
            } else if (!vm.isGenerating) {
              vm.navigateTo(AppScreen.HOME)
            }
          }

          AppScreen.EPILOGUE -> {
            val snap = vm.activeSnapshot
            if (snap != null) {
              EpilogueScreen(
                snapshot = snap,
                finalTurn = vm.activeTurns.lastOrNull(),
                turnsCount = vm.activeTurns.size,
                proseSizeSp = vm.settings.proseSizeSp,
                onReadBook = { vm.openBookReader(snap) },
                onExportStory = { exportTargetSnapshot = snap },
                onContinueSaga = { sequelTargetSnapshot = snap },
                onFreshTimeline = { vm.startFreshTimeline(snap) },
                onBackToLibrary = { vm.navigateTo(AppScreen.HOME) },
              )
            } else if (!vm.isGenerating) {
              vm.navigateTo(AppScreen.HOME)
            }
          }

          AppScreen.PROFILE -> {
            val snap = vm.activeSnapshot
            if (snap != null) {
              ProfileScreen(
                snapshot = snap,
                numberVisibility = vm.settings.numberVisibility,
                onUseItem = vm::insertItemIntoInput,
                onBack = { vm.navigateBack() },
              )
            } else if (!vm.isGenerating) {
              vm.navigateTo(AppScreen.HOME)
            }
          }

          AppScreen.SETTINGS -> SettingsScreen(
            settings = vm.settings,
            appVersionLabel = vm.appVersionLabel,
            updateCheckState = vm.updateCheckState,
            betaUpdatesEnabled = vm.betaUpdatesEnabled,
            onToggleBetaUpdates = vm::setBetaUpdates,
            maxAllowedIntensity = vm.maxAllowedIntensity(),
            ageTier = vm.ageTier,
            preferredGenres = vm.preferredGenres,
            defaultPlayerName = vm.lastPlayerName,
            defaultPronouns = vm.lastPronouns,
            onSavePreferences = { tier, genres, name, pronouns ->
              vm.saveReaderPreferences(tier, genres, name, pronouns)
              Toast.makeText(this@MainActivity, "Reading preferences saved", Toast.LENGTH_SHORT).show()
            },
            onUpdateSettings = vm::updateSettings,
            onReplayGuide = { vm.startOrimGuide() },
            onSendFeedback = { msg, cb ->
              vm.submitFeedback(msg, category = "FEEDBACK") { ok, err ->
                if (ok) Toast.makeText(this@MainActivity, "Feedback sent — thank you!", Toast.LENGTH_SHORT).show()
                cb(ok, err)
              }
            },
            onCheckForUpdates = vm::checkForUpdates,
            onOpenReleaseUrl = vm::openReleaseUrl,
            onBack = vm::goBackFromSettings,
          )

          AppScreen.DEV_DASHBOARD -> DevDashboardScreen(
            data = vm.devDashboardData,
            isLoading = vm.devDashboardLoading,
            errorMessage = vm.devDashboardError,
            onRefresh = vm::loadDevDashboard,
            onResolveCrash = vm::resolveDevCrash,
            onResolveFeedback = vm::resolveDevFeedback,
            onResetKeyCooldowns = {
              vm.resetDevKeyCooldowns { ok ->
                Toast.makeText(
                  this@MainActivity,
                  if (ok) "Key cooldowns reset." else "Failed to reset cooldowns.",
                  Toast.LENGTH_SHORT,
                ).show()
              }
            },
            onManageTester = vm::manageDevTester,
            onUpdateAppConfig = vm::updateDevAppConfig,
            onResetPlayerQuota = vm::resetDevPlayerQuota,
            onSetPlayerQuota = vm::setDevPlayerQuota,
            onSendPlayerNotice = vm::sendDevPlayerNotice,
            onBack = { vm.navigateBack() },
          )
        }

        sequelTargetSnapshot?.let { target ->
          SequelSetupSheet(
            snapshot = target,
            onDismiss = { sequelTargetSnapshot = null },
            onConfirm = { timeSkip, direction, length ->
              sequelTargetSnapshot = null
              vm.continueSaga(
                snapshot = target,
                timeSkip = timeSkip,
                sequelDirection = direction,
                storyLength = length,
              ) { err ->
                Toast.makeText(this@MainActivity, err, Toast.LENGTH_LONG).show()
              }
            },
          )
        }

        exportTargetSnapshot?.let { targetSnap ->
          PdfExportBottomSheet(
            storyTitle = targetSnap.run.title,
            isBusy = vm.exportBusy,
            onDismiss = { exportTargetSnapshot = null },
            onSaveToPhone = { format ->
              vm.saveStoryPdfToPhone(
                snapshot = targetSnap,
                format = format,
                onSaved = { res ->
                  exportTargetSnapshot = null
                  Toast.makeText(
                    this@MainActivity,
                    "Saved to ${res.displayLocation}",
                    Toast.LENGTH_LONG,
                  ).show()
                },
                onError = { msg ->
                  Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
                },
              )
            },
            onSharePdf = { format ->
              vm.shareStoryPdf(
                snapshot = targetSnap,
                format = format,
                onReady = { pdfUri ->
                  exportTargetSnapshot = null
                  val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_SUBJECT, targetSnap.run.title)
                    putExtra(Intent.EXTRA_STREAM, pdfUri)
                    clipData = ClipData.newUri(contentResolver, targetSnap.run.title, pdfUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                  }
                  val chooser = Intent.createChooser(shareIntent, "Export Story PDF").apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                  }
                  startActivity(chooser)
                },
                onError = { msg ->
                  Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
                },
              )
            },
          )
        }
        vm.requiredUpdateInfo?.let { reqUpdate ->
          androidx.compose.material3.AlertDialog(
            onDismissRequest = { /* Non-dismissible when min_version_code requires upgrade */ },
            title = { Text("Update Required") },
            text = {
              Text(
                "Echoes ${reqUpdate.latestVersion} is required to keep playing safely. Tap below to install the latest edition.",
              )
            },
            confirmButton = {
              Button(onClick = { vm.openReleaseUrl(reqUpdate.releaseUrl) }) {
                Text("Update now")
              }
            },
          )
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    intent.data?.let { activeVm?.handleAuthRedirect(it) }
    val updateUrl = intent.getStringExtra(UpdateCheckWorker.EXTRA_UPDATE_APK_URL).orEmpty()
    if (updateUrl.isNotBlank()) {
      intent.removeExtra(UpdateCheckWorker.EXTRA_UPDATE_APK_URL)
      activeVm?.openReleaseUrl(updateUrl)
    }
  }
}

@Composable
private fun TamperedBuildScreen(onOpenOfficialReleases: () -> Unit) {
  EchoesTheme {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(28.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "Modified App Blocked",
          fontSize = 22.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "This copy of Echoes of Choice does not match the official release signature and cannot run.",
          fontSize = 15.sp,
          lineHeight = 22.sp,
          color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
        )
        Button(onClick = onOpenOfficialReleases, modifier = Modifier.fillMaxWidth()) {
          Text("Get Official Release")
        }
      }
    }
  }
}
