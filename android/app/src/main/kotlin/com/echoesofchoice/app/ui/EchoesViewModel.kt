package com.echoesofchoice.app.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings
import java.security.MessageDigest
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.echoesofchoice.app.ai.AuthResult
import com.echoesofchoice.app.ai.AuthSession
import com.echoesofchoice.app.ai.DevDashboardData
import com.echoesofchoice.app.ai.InkwellStatus
import com.echoesofchoice.app.ai.ReaderPreferencesPayload
import com.echoesofchoice.app.ai.ServerTurnEvent
import com.echoesofchoice.app.ai.SnapshotUpdateResult
import com.echoesofchoice.app.ai.StoryStartResult
import com.echoesofchoice.app.ai.SupabaseAiClient
import com.echoesofchoice.app.ai.SupabaseAuthManager
import com.echoesofchoice.app.data.CloudSyncRepository
import com.echoesofchoice.app.data.CrashReporter
import com.echoesofchoice.app.data.EchoesDatabaseHelper
import com.echoesofchoice.app.data.ExportAndUpdateHelper
import com.echoesofchoice.app.data.ExportFormat
import com.echoesofchoice.app.data.FeaturedBookCatalog
import com.echoesofchoice.app.data.FeaturedBookSummary
import com.echoesofchoice.app.data.OrimAdvanceResult
import com.echoesofchoice.app.data.ReaderStats
import com.echoesofchoice.app.data.ReaderStatsCalculator
import com.echoesofchoice.app.data.SavedPdfResult
import com.echoesofchoice.app.data.SettingsStore
import com.echoesofchoice.app.data.StoryTurnCoordinator
import com.echoesofchoice.app.engine.HubEngine
import com.echoesofchoice.app.engine.HubOutcome
import com.echoesofchoice.app.domain.CharacterState
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.PacingModel
import com.echoesofchoice.app.domain.PocketItem
import com.echoesofchoice.app.domain.RunLifecycleState
import com.echoesofchoice.app.domain.StakesMode
import com.echoesofchoice.app.domain.StartMode
import com.echoesofchoice.app.domain.StoryIntensity
import com.echoesofchoice.app.domain.StoryLength
import com.echoesofchoice.app.domain.StoryRun
import com.echoesofchoice.app.domain.TurnRecord
import com.echoesofchoice.app.notifications.ReadingReminderScheduler
import com.echoesofchoice.app.ui.theme.ReadingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UpdateCheckState {
  data object Idle : UpdateCheckState
  data object Checking : UpdateCheckState
  data class UpToDate(val version: String) : UpdateCheckState
  data class UpdateAvailable(val latestVersion: String, val releaseUrl: String) : UpdateCheckState
  data class Error(val message: String) : UpdateCheckState
}

data class ChapterTransitionInfo(
  val completedLabel: String,
  val nextLabel: String,
  val recap: String,
)

enum class AppScreen {
  AUTH, INTRO, HOME, FEATURED_CATALOG, READER_PROFILE, FINISHED_SHELF, BOOK_READER, STORY_COVER, IDENTITY_SETUP, SKILL_BUILD,
  CUSTOM_TALE, CUSTOM_PROLOGUE, STORY, PROFILE, SETTINGS, EPILOGUE, DEV_DASHBOARD,
}

enum class NumberVisibility(val label: String) {
  STORY_DEFAULT("Story Default"),
  ALWAYS_SHOW("Always Show"),
  KEEP_HIDDEN("Keep Hidden"),
}

data class AppSettings(
  val theme: ReadingTheme = ReadingTheme.MIDNIGHT,
  val proseSizeSp: Float = 17f,
  val streamLive: Boolean = true,
  val intensity: StoryIntensity = StoryIntensity.STANDARD,
  val numberVisibility: NumberVisibility = NumberVisibility.STORY_DEFAULT,
  val hapticsEnabled: Boolean = true,
  val readingRemindersEnabled: Boolean = false,
  val bookReaderPagedMode: Boolean = false,
)

class EchoesViewModel(application: Application) : AndroidViewModel(application) {
  private val db = EchoesDatabaseHelper(application)
  private val deviceIdHash: String = computeDeviceIdHash(application)
  private val aiClient = SupabaseAiClient(deviceIdHash)
  private val authManager = SupabaseAuthManager(application)
  private val cloudRepo = CloudSyncRepository(db, aiClient)
  private val coordinator = StoryTurnCoordinator(aiClient)
  private val settingsStore = SettingsStore(application)

  companion object {
    const val MAX_ACTIVE_RUNS = 3
    const val MAX_CUSTOM_ACTION_CHARS = 150

    private fun computeDeviceIdHash(context: Context): String = runCatching {
      val raw = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        ?.trim()
        .orEmpty()
      if (raw.isBlank()) return@runCatching ""
      val digest = MessageDigest.getInstance("SHA-256").digest("echoes:$raw".toByteArray(Charsets.UTF_8))
      digest.joinToString("") { "%02x".format(it) }
    }.getOrDefault("")
  }

  fun activeBookCount(): Int = savedRuns.count {
    it.run.id != "orim_guide" &&
      it.run.id != previewCustomRunId &&
      it.run.lifecycleState != RunLifecycleState.COMPLETED
  }

  fun canStartNewBook(): Boolean = activeBookCount() < MAX_ACTIVE_RUNS

  var featuredBooks by mutableStateOf(FeaturedBookCatalog.loadCachedBooks(application))
    private set

  var featuredBooksLoading by mutableStateOf(false)
    private set

  var authSession by mutableStateOf<AuthSession?>(authManager.getSavedSession())
    private set

  var authLoading by mutableStateOf(false)
    private set

  var authError by mutableStateOf<String?>(null)
    private set

  var authInfo by mutableStateOf<String?>(null)
    private set

  var currentScreen by mutableStateOf(AppScreen.AUTH)
    private set

  private val backStack = mutableListOf<AppScreen>()

  var updateCheckState by mutableStateOf<UpdateCheckState>(UpdateCheckState.Idle)
    private set

  val appVersionLabel: String by lazy {
    runCatching {
      val pm = application.packageManager
      val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(application.packageName, PackageManager.PackageInfoFlags.of(0))
      } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(application.packageName, 0)
      }
      val name = pkgInfo.versionName ?: "7.1.0"
      val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode else {
        @Suppress("DEPRECATION")
        pkgInfo.versionCode.toLong()
      }
      "v$name (Build $code)"
    }.getOrDefault("v7.1.0")
  }

  var settings by mutableStateOf(settingsStore.loadSettings())
    private set

  var lastPlayerName by mutableStateOf(settingsStore.getLastPlayerName())
    private set

  var lastPronouns by mutableStateOf(settingsStore.getLastPronouns())
    private set

  var ageTier by mutableStateOf(settingsStore.getAgeTier())
    private set

  var preferredGenres by mutableStateOf(settingsStore.getPreferredGenres())
    private set

  var onboardingCompleted by mutableStateOf(settingsStore.isOnboardingCompleted())
    private set

  var customPrologueCta by mutableStateOf("Step Inside")
    private set

  var customPrologueGenre by mutableStateOf("Original")
    private set

  var pendingChapterTransition by mutableStateOf<ChapterTransitionInfo?>(null)
    private set

  private var lastFailedAction: Pair<String, Boolean>? = null

  var savedRuns by mutableStateOf<List<FullSaveSnapshot>>(emptyList())
    private set

  var selectedCoverBook by mutableStateOf<FeaturedBookSummary?>(null)
    private set

  var pendingStoryName by mutableStateOf("")
    private set
  var pendingStoryPronouns by mutableStateOf("They/Them")
    private set
  var pendingStoryStakes by mutableStateOf(StakesMode.STANDARD)
    private set
  var pendingStoryLength by mutableStateOf(StoryLength.FULL)
    private set
  var pendingStoryLoveInterest by mutableStateOf("WOMAN")
    private set
  var pendingSkillSourceScreen by mutableStateOf(AppScreen.IDENTITY_SETUP)
    private set

  private var previewCustomRunId: String? = null
    private set

  var readerStats by mutableStateOf(ReaderStats(0, 0, 0, emptyList()))
    private set

  var customSetupError by mutableStateOf<String?>(null)
    private set
  private var lastCustomParams: CustomLaunchParams? = null

  private data class CustomLaunchParams(
    val playerName: String,
    val pronouns: String,
    val pitch: String,
    val genres: List<String>,
    val storyLength: StoryLength,
    val stakesMode: StakesMode,
    val isWildcard: Boolean,
  )

  var activeSnapshot by mutableStateOf<FullSaveSnapshot?>(null)
    private set

  var activeTurns by mutableStateOf<List<TurnRecord>>(emptyList())
    private set

  var bookReaderTurns by mutableStateOf<List<TurnRecord>>(emptyList())
    private set

  var bookReaderLoading by mutableStateOf(false)
    private set

  var exportBusy by mutableStateOf(false)
    private set

  var streamingText by mutableStateOf("")
    private set

  var isGenerating by mutableStateOf(false)
    private set

  var skillBuildError by mutableStateOf<String?>(null)
    private set

  var pendingActionEcho by mutableStateOf<String?>(null)
    private set

  var offlineErrorBanner by mutableStateOf<String?>(null)
    private set

  var offlineBannerRetryable by mutableStateOf(true)
    private set

  var inkwellStatus by mutableStateOf(
    authSession?.userId?.let { uid ->
      val cachedBadge = settingsStore.getInkwellBadge(uid)
      if (cachedBadge.isNotBlank()) InkwellStatus(badgeLabel = cachedBadge) else InkwellStatus()
    } ?: InkwellStatus(),
  )
    private set

  val isDevUser: Boolean
    get() = inkwellStatus.badgeLabel.equals("Dev", ignoreCase = true)

  val isBetaOrDevUser: Boolean
    get() = isDevUser || inkwellStatus.badgeLabel.equals("Beta Tester", ignoreCase = true)

  var devDashboardData by mutableStateOf<DevDashboardData?>(null)
    private set

  var devDashboardLoading by mutableStateOf(false)
    private set

  var devDashboardError by mutableStateOf<String?>(null)
    private set

  var globalNotice by mutableStateOf<String?>(null)
    private set

  var personalNotice by mutableStateOf<String?>(null)
    private set

  var customInputDraft by mutableStateOf("")
  var pendingUsedItem by mutableStateOf<PocketItem?>(null)
    private set
  var hubFeedbackBanner by mutableStateOf<String?>(null)
    private set

  init {
    refreshLibrary()
    refreshFeaturedBooks()
    maybeAutoCheckUpdates()
    val guideDone = settingsStore.isOrimGuideDone()
    if (authSession != null) {
      routeAfterLogin()
      viewModelScope.launch {
        val refreshed = authManager.refreshSession()
        if (refreshed is AuthResult.Success) {
          authSession = refreshed.session
          refreshInkwellStatus()
        }
      }
    } else {
      currentScreen = if (savedRuns.isEmpty() && !guideDone) AppScreen.INTRO else AppScreen.HOME
    }
  }

  fun refreshFeaturedBooks() {
    if (featuredBooksLoading) return
    viewModelScope.launch {
      featuredBooksLoading = true
      val fetched = aiClient.fetchFeaturedBooks()
      if (fetched.isNotEmpty()) {
        featuredBooks = fetched
        FeaturedBookCatalog.saveCachedBooks(getApplication(), fetched)
      }
      featuredBooksLoading = false
    }
  }

  private fun routeAfterLogin() {
    val newUid = authSession?.userId?.trim().orEmpty()
    val prevUid = settingsStore.getLastUserId()
    if (newUid.isNotBlank() && prevUid.isNotBlank() && newUid != prevUid) {
      db.clearAllUserData()
      settingsStore.clearUserScopedData()
    }
    if (newUid.isNotBlank()) {
      settingsStore.setLastUserId(newUid)
    }
    ageTier = settingsStore.getAgeTier()
    preferredGenres = settingsStore.getPreferredGenres()
    onboardingCompleted = settingsStore.isOnboardingCompleted()
    lastPlayerName = settingsStore.getLastPlayerName()
    lastPronouns = settingsStore.getLastPronouns()
    refreshLibrary()
    refreshInkwellStatus()
    flushPendingCrashes()
    val onboardingDone = onboardingCompleted || settingsStore.isOrimGuideDone()
    currentScreen = if (savedRuns.isEmpty() && !onboardingDone) AppScreen.INTRO else AppScreen.HOME
    val session = authSession ?: return
    viewModelScope.launch {
      val remotePrefs = aiClient.fetchReaderPreferences(session.accessToken, ::refreshJwtForClient)
      if (remotePrefs != null) {
        if (remotePrefs.pendingNotice.isNotBlank()) {
          personalNotice = remotePrefs.pendingNotice
        }
        val dismissedGlobal = settingsStore.getDismissedGlobalNotice()
        globalNotice = remotePrefs.globalNotice.takeIf { it.isNotBlank() && it != dismissedGlobal }
        if (!remotePrefs.onboardingCompleted && (onboardingCompleted || ageTier.isNotBlank() || preferredGenres.isNotEmpty())) {
          // Guest already completed onboarding locally before signing in: preserve & upload their picks
          val localPayload = ReaderPreferencesPayload(
            ageTier = ageTier,
            preferredGenres = preferredGenres,
            defaultPlayerName = lastPlayerName,
            defaultPronouns = lastPronouns,
            onboardingCompleted = true,
          )
          onboardingCompleted = true
          settingsStore.saveReaderPreferences(
            ageTier = ageTier,
            preferredGenres = preferredGenres,
            defaultPlayerName = lastPlayerName,
            defaultPronouns = lastPronouns,
            onboardingCompleted = true,
          )
          aiClient.saveReaderPreferences(session.accessToken, localPayload, ::refreshJwtForClient)
          if (currentScreen == AppScreen.INTRO) currentScreen = AppScreen.HOME
        } else {
          val effCompleted = remotePrefs.onboardingCompleted || settingsStore.isOrimGuideDone()
          settingsStore.saveReaderPreferences(
            ageTier = remotePrefs.ageTier,
            preferredGenres = remotePrefs.preferredGenres,
            defaultPlayerName = remotePrefs.defaultPlayerName,
            defaultPronouns = remotePrefs.defaultPronouns,
            onboardingCompleted = effCompleted,
          )
          ageTier = remotePrefs.ageTier
          preferredGenres = remotePrefs.preferredGenres
          onboardingCompleted = effCompleted
          if (remotePrefs.defaultPlayerName.isNotBlank()) lastPlayerName = remotePrefs.defaultPlayerName
          if (remotePrefs.defaultPronouns.isNotBlank()) lastPronouns = remotePrefs.defaultPronouns
          clampSettingsIntensityForAgeTier(remotePrefs.ageTier)
          if (effCompleted && currentScreen == AppScreen.INTRO) {
            currentScreen = AppScreen.HOME
          }
        }
      }
      val mergedAny = cloudRepo.mergeFromCloud(session, MAX_ACTIVE_RUNS, ::refreshJwtForClient)
      if (mergedAny) {
        refreshLibrary()
      }
    }
  }

  fun refreshInkwellStatus() {
    val session = authSession ?: return
    val jwt = session.accessToken
    if (jwt.isBlank()) return
    viewModelScope.launch {
      var status = aiClient.fetchInkwellStatus(jwt, ::refreshJwtForClient)
      if (status == null) {
        kotlinx.coroutines.delay(600L)
        val latestJwt = authSession?.accessToken ?: jwt
        status = aiClient.fetchInkwellStatus(latestJwt, ::refreshJwtForClient)
      }
      status?.let { fresh ->
        inkwellStatus = fresh
        settingsStore.saveInkwellBadge(session.userId, fresh.badgeLabel)
      }
    }
  }

  fun dismissOfflineBanner() {
    offlineErrorBanner = null
    lastFailedAction = null
  }

  fun flushPendingCrashes() {
    val jwt = authSession?.accessToken ?: return
    if (!isNetworkAvailable()) return
    val pending = CrashReporter.peekAll(getApplication())
    if (pending.isEmpty()) return
    viewModelScope.launch {
      var allSent = true
      for (report in pending) {
        val ok = aiClient.submitCrashReport(jwt, report, ::refreshJwtForClient)
        if (!ok) {
          allSent = false
          break
        }
      }
      if (allSent) {
        CrashReporter.clearAll(getApplication())
      }
    }
  }

  fun submitFeedback(
    message: String,
    category: String = "FEEDBACK",
    onResult: (Boolean, String?) -> Unit,
  ) {
    val jwt = authSession?.accessToken
    if (jwt.isNullOrBlank()) {
      onResult(false, "Sign in to send feedback.")
      return
    }
    if (!isNetworkAvailable()) {
      onResult(false, "You're offline — reconnect to send.")
      return
    }
    val version = appVersionLabel.removePrefix("v").substringBefore(" ").trim()
    val snap = activeSnapshot
    val lastTurn = activeTurns.lastOrNull()
    viewModelScope.launch {
      val (ok, err) = aiClient.submitFeedback(
        userJwt = jwt,
        category = category,
        message = message,
        appVersion = version,
        runId = if (category == "PAGE_FLAG") snap?.run?.id.orEmpty() else "",
        bookTitle = if (category == "PAGE_FLAG") snap?.run?.title.orEmpty() else "",
        chapterNum = if (category == "PAGE_FLAG") snap?.run?.currentAct else null,
        turnId = if (category == "PAGE_FLAG") lastTurn?.id.orEmpty() else "",
        onRefreshToken = ::refreshJwtForClient,
      )
      onResult(ok, err)
    }
  }

  fun openDevDashboard() {
    if (!isDevUser) return
    navigateTo(AppScreen.DEV_DASHBOARD)
    loadDevDashboard()
  }

  fun loadDevDashboard() {
    val jwt = authSession?.accessToken ?: return
    if (!isDevUser || devDashboardLoading) return
    if (!isNetworkAvailable()) {
      devDashboardError = "You're offline — reconnect to refresh."
      return
    }
    devDashboardLoading = true
    devDashboardError = null
    viewModelScope.launch {
      val (data, err) = aiClient.fetchDevDashboard(jwt, ::refreshJwtForClient)
      devDashboardLoading = false
      if (data != null) {
        devDashboardData = data
      } else {
        devDashboardError = err ?: "Could not load dashboard."
      }
    }
  }

  fun resolveDevCrash(crashId: Long?, resolveAll: Boolean = false) {
    val jwt = authSession?.accessToken ?: return
    if (!isDevUser) return
    viewModelScope.launch {
      if (aiClient.resolveCrash(jwt, crashId, resolveAll, ::refreshJwtForClient)) {
        loadDevDashboard()
      }
    }
  }

  fun resolveDevFeedback(feedbackId: Long) {
    val jwt = authSession?.accessToken ?: return
    if (!isDevUser) return
    viewModelScope.launch {
      if (aiClient.resolveFeedback(jwt, feedbackId, ::refreshJwtForClient)) {
        loadDevDashboard()
      }
    }
  }

  fun resetDevKeyCooldowns(onDone: (Boolean) -> Unit = {}) {
    val jwt = authSession?.accessToken ?: return
    if (!isDevUser) return
    viewModelScope.launch {
      val ok = aiClient.resetKeyCooldowns(jwt, ::refreshJwtForClient)
      if (ok) loadDevDashboard()
      onDone(ok)
    }
  }

  fun manageDevTester(email: String, role: String, onResult: (Boolean, String?) -> Unit) {
    val jwt = authSession?.accessToken ?: return
    if (!isDevUser) return
    viewModelScope.launch {
      val (ok, err) = aiClient.manageTester(jwt, email, role, ::refreshJwtForClient)
      if (ok) loadDevDashboard()
      onResult(ok, err)
    }
  }

  fun updateDevAppConfig(
    latestVersion: String,
    apkUrl: String,
    noticeMessage: String,
    onDone: (Boolean) -> Unit,
  ) {
    val jwt = authSession?.accessToken ?: return
    if (!isDevUser) return
    viewModelScope.launch {
      val ok = aiClient.updateAppConfig(jwt, latestVersion, apkUrl, noticeMessage, ::refreshJwtForClient)
      if (ok) {
        val clean = noticeMessage.trim()
        val dismissedGlobal = settingsStore.getDismissedGlobalNotice()
        globalNotice = clean.takeIf { it.isNotBlank() && it != dismissedGlobal }
        loadDevDashboard()
      }
      onDone(ok)
    }
  }

  fun dismissGlobalNotice() {
    val cur = globalNotice?.trim().orEmpty()
    if (cur.isNotBlank()) {
      settingsStore.setDismissedGlobalNotice(cur)
    }
    globalNotice = null
  }

  fun dismissPersonalNotice() {
    personalNotice = null
    val jwt = authSession?.accessToken ?: return
    viewModelScope.launch {
      aiClient.dismissPersonalNotice(jwt, ::refreshJwtForClient)
    }
  }

  fun resetDevPlayerQuota(userId: String, onResult: (Boolean, String?) -> Unit) {
    val jwt = authSession?.accessToken ?: return
    if (!isDevUser) return
    viewModelScope.launch {
      val (ok, err) = aiClient.resetPlayerQuota(jwt, userId, ::refreshJwtForClient)
      if (ok) loadDevDashboard()
      onResult(ok, err)
    }
  }

  fun setDevPlayerQuota(userId: String, dailyCap: Int?, onResult: (Boolean, String?) -> Unit) {
    val jwt = authSession?.accessToken ?: return
    if (!isDevUser) return
    viewModelScope.launch {
      val (ok, err) = aiClient.setPlayerQuota(jwt, userId, dailyCap, ::refreshJwtForClient)
      if (ok) loadDevDashboard()
      onResult(ok, err)
    }
  }

  fun sendDevPlayerNotice(userId: String, message: String, onResult: (Boolean, String?) -> Unit) {
    val jwt = authSession?.accessToken ?: return
    if (!isDevUser) return
    viewModelScope.launch {
      val (ok, err) = aiClient.sendPlayerNotice(jwt, userId, message, ::refreshJwtForClient)
      if (ok) loadDevDashboard()
      onResult(ok, err)
    }
  }

  fun googleOAuthUrl(): String = authManager.googleOAuthUrl()

  fun handleAuthRedirect(uri: Uri) {
    if (uri.scheme != "com.echoesofchoice.app" || uri.host != "login-callback") return
    authLoading = true
    authError = null
    authInfo = null
    viewModelScope.launch {
      when (val res = authManager.completeOAuthCallback(uri)) {
        is AuthResult.Success -> {
          authSession = res.session
          authLoading = false
          routeAfterLogin()
        }
        is AuthResult.Message -> {
          authInfo = res.text
          authLoading = false
        }
        is AuthResult.Error -> {
          authError = res.message
          authLoading = false
        }
      }
    }
  }

  fun clearAuthMessages() {
    authError = null
    authInfo = null
  }

  fun goBackFromAuth() {
    authError = null
    authInfo = null
    currentScreen = AppScreen.HOME
  }

  fun signIn(email: String, password: String) {
    if (authLoading) return
    val cleanEmail = email.trim()
    if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
      authError = "Enter a valid email address."
      return
    }
    if (!isNetworkAvailable()) {
      authError = "You're offline — Reconnect to sign in."
      return
    }
    authLoading = true
    authError = null
    authInfo = null
    viewModelScope.launch {
      when (val res = authManager.signIn(cleanEmail, password)) {
        is AuthResult.Success -> {
          authSession = res.session
          authLoading = false
          routeAfterLogin()
        }
        is AuthResult.Message -> {
          authInfo = res.text
          authLoading = false
        }
        is AuthResult.Error -> {
          authError = res.message
          authLoading = false
        }
      }
    }
  }

  fun signUp(email: String, password: String) {
    if (authLoading) return
    val cleanEmail = email.trim()
    if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
      authError = "Enter a valid email address."
      return
    }
    if (!isNetworkAvailable()) {
      authError = "You're offline — Reconnect to create an account."
      return
    }
    authLoading = true
    authError = null
    authInfo = null
    viewModelScope.launch {
      when (val res = authManager.signUp(cleanEmail, password)) {
        is AuthResult.Success -> {
          authSession = res.session
          authLoading = false
          routeAfterLogin()
        }
        is AuthResult.Message -> {
          authInfo = res.text
          authLoading = false
        }
        is AuthResult.Error -> {
          authError = res.message
          authLoading = false
        }
      }
    }
  }

  fun sendPasswordReset(email: String) {
    if (authLoading) return
    val cleanEmail = email.trim()
    if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
      authError = "Enter your email address first so we know where to send the reset link."
      return
    }
    if (!isNetworkAvailable()) {
      authError = "You're offline — Reconnect to send a reset email."
      return
    }
    authLoading = true
    authError = null
    authInfo = null
    viewModelScope.launch {
      when (val res = authManager.sendPasswordReset(cleanEmail)) {
        is AuthResult.Success -> authLoading = false
        is AuthResult.Message -> {
          authInfo = res.text
          authLoading = false
        }
        is AuthResult.Error -> {
          authError = res.message
          authLoading = false
        }
      }
    }
  }

  fun reportAuthError(message: String) {
    authError = message
  }

  fun signOut() {
    authManager.signOut()
    db.clearAllUserData()
    settingsStore.clearUserScopedData()
    authSession = null
    inkwellStatus = InkwellStatus()
    activeSnapshot = null
    activeTurns = emptyList()
    savedRuns = emptyList()
    readerStats = ReaderStatsCalculator.compute(emptyList(), emptyMap())
    pendingChapterTransition = null
    pendingActionEcho = null
    lastFailedAction = null
    skillBuildError = null
    devDashboardData = null
    devDashboardError = null
    authError = null
    authInfo = null
    ageTier = ""
    preferredGenres = emptyList()
    onboardingCompleted = false
    lastPlayerName = ""
    lastPronouns = ""
    currentScreen = AppScreen.AUTH
  }

  fun refreshLibrary() {
    val runs = db.listRuns()
    savedRuns = runs
    viewModelScope.launch(Dispatchers.IO) {
      val turnsMap = runs.associate { snap -> snap.run.id to db.getAllTurnsForRun(snap.run.id) }
      val computed = ReaderStatsCalculator.compute(runs, turnsMap)
      withContext(Dispatchers.Main) {
        readerStats = computed
      }
    }
  }

  private fun maybeAutoCheckUpdates() {
    if (!isNetworkAvailable()) return
    val now = System.currentTimeMillis()
    val twelveHoursMs = 12L * 60L * 60L * 1000L
    if (now - settingsStore.getLastUpdateCheckMs() < twelveHoursMs) return
    settingsStore.setLastUpdateCheckMs(now)
    val currentName = appVersionLabel.removePrefix("v").substringBefore(" ").trim()
    viewModelScope.launch {
      runCatching { ExportAndUpdateHelper.checkLatestGithubRelease(currentName) }
        .onSuccess { res ->
          if (res.isNewer) {
            updateCheckState = UpdateCheckState.UpdateAvailable(
              latestVersion = "v${res.latestVersion}",
              releaseUrl = res.releaseUrl,
            )
          }
        }
    }
  }

  fun navigateTo(screen: AppScreen) {
    offlineErrorBanner = null
    if (screen == AppScreen.AUTH) {
      authError = null
      authInfo = null
    }
    if (screen == AppScreen.HOME || screen == AppScreen.AUTH) {
      backStack.clear()
    } else if (screen != currentScreen && currentScreen != AppScreen.AUTH && currentScreen != AppScreen.INTRO) {
      if (backStack.lastOrNull() != currentScreen) {
        backStack.add(currentScreen)
      }
    }
    currentScreen = screen
    if (screen == AppScreen.PROFILE || screen == AppScreen.EPILOGUE) {
      refreshActiveRunFromCloud()
    } else if (screen == AppScreen.READER_PROFILE) {
      refreshLibrary()
      refreshInkwellStatus()
    }
  }

  fun navigateBack(fallback: AppScreen = AppScreen.HOME) {
    offlineErrorBanner = null
    while (backStack.isNotEmpty()) {
      val prev = backStack.removeAt(backStack.lastIndex)
      if (prev == AppScreen.STORY && activeSnapshot == null) continue
      if (prev == AppScreen.PROFILE && activeSnapshot == null) continue
      if (prev == AppScreen.EPILOGUE && activeSnapshot == null) continue
      if (prev == AppScreen.BOOK_READER && activeSnapshot == null) continue
      if (prev == AppScreen.STORY_COVER && selectedCoverBook == null) continue
      if (prev == AppScreen.DEV_DASHBOARD && !isDevUser) continue
      if (prev == currentScreen) continue
      currentScreen = prev
      return
    }
    currentScreen = fallback
  }

  private fun refreshActiveRunFromCloud() {
    val session = authSession ?: return
    val runId = activeSnapshot?.run?.id ?: return
    if (runId == "orim_guide" || !isNetworkAvailable()) return
    viewModelScope.launch {
      val fresh = cloudRepo.refreshRunFromCloud(session, runId, ::refreshJwtForClient) ?: return@launch
      if (activeSnapshot?.run?.id == fresh.run.id) {
        activeSnapshot = fresh
      }
      refreshLibrary()
    }
  }

  fun goBackFromSettings() = navigateBack()

  fun goBackFromPrologue() {
    val previewId = previewCustomRunId
    if (previewId != null && activeSnapshot?.run?.id == previewId) {
      previewCustomRunId = null
      deleteRun(previewId)
    }
    navigateBack()
  }

  fun checkForUpdates() {
    if (updateCheckState is UpdateCheckState.Checking) return
    if (!isNetworkAvailable()) {
      updateCheckState = UpdateCheckState.Error("Offline — connect to check")
      return
    }
    val currentName = appVersionLabel.removePrefix("v").substringBefore(" ").trim()
    updateCheckState = UpdateCheckState.Checking
    viewModelScope.launch {
      runCatching { ExportAndUpdateHelper.checkLatestGithubRelease(currentName) }
        .onSuccess { res ->
          updateCheckState = if (res.isNewer) {
            UpdateCheckState.UpdateAvailable(latestVersion = "v${res.latestVersion}", releaseUrl = res.releaseUrl)
          } else {
            UpdateCheckState.UpToDate(version = "v$currentName")
          }
        }
        .onFailure {
          updateCheckState = UpdateCheckState.Error("Could not check updates")
        }
    }
  }

  var updateBannerDismissed by mutableStateOf(false)
    private set

  fun dismissUpdateBanner() {
    updateBannerDismissed = true
  }

  fun openReleaseUrl(url: String) {
    if (!url.startsWith("https://github.com/")) return
    val directUrl = if (url.endsWith(".apk", ignoreCase = true)) {
      url
    } else {
      "https://github.com/OrimReed/echoes-of-choice-app/releases/latest/download/Echoes-of-Choice.apk"
    }
    val app = getApplication<Application>()
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(directUrl)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { app.startActivity(intent) }
  }

  fun openStoryCover(book: FeaturedBookSummary) {
    selectedCoverBook = book
    pendingStoryName = lastPlayerName
    pendingStoryPronouns = lastPronouns.ifBlank { "They/Them" }
    pendingStoryStakes = StakesMode.STANDARD
    pendingStoryLength = book.defaultStoryLength
    pendingStoryLoveInterest = "WOMAN"
    currentScreen = AppScreen.STORY_COVER
  }

  fun proceedToSkillBuildFromIdentity(
    playerName: String,
    pronouns: String,
    stakes: StakesMode,
    storyLength: StoryLength,
    loveInterest: String = "WOMAN",
  ) {
    pendingStoryName = playerName
    pendingStoryPronouns = pronouns
    pendingStoryStakes = stakes
    pendingStoryLength = storyLength
    pendingStoryLoveInterest = loveInterest
    pendingSkillSourceScreen = AppScreen.IDENTITY_SETUP
    currentScreen = AppScreen.SKILL_BUILD
  }

  fun finalizeCuratedStory(skillAllocation: Map<String, Int>) {
    val book = selectedCoverBook ?: return
    startCuratedStory(
      book = book,
      playerName = pendingStoryName,
      pronouns = pendingStoryPronouns,
      stakes = pendingStoryStakes,
      storyLength = pendingStoryLength,
      skillOverrides = skillAllocation,
      loveInterest = if (book.id == "the_second_invitation") pendingStoryLoveInterest else null,
    )
  }

  fun goBackFromSkillBuild() {
    currentScreen = if (pendingSkillSourceScreen == AppScreen.CUSTOM_PROLOGUE) {
      AppScreen.CUSTOM_PROLOGUE
    } else {
      AppScreen.IDENTITY_SETUP
    }
  }

  fun startFreshTimeline(completedSnap: FullSaveSnapshot) {
    val matchedBook = featuredBooks.firstOrNull { it.title == completedSnap.run.title }
    if (matchedBook != null) {
      openStoryCover(matchedBook)
    } else {
      currentScreen = AppScreen.CUSTOM_TALE
    }
  }

  private suspend fun refreshJwtForClient(): String? {
    return when (val res = authManager.refreshSession()) {
      is AuthResult.Success -> {
        authSession = res.session
        res.session.accessToken
      }
      else -> null
    }
  }

  fun deleteRun(runId: String) {
    db.deleteRun(runId)
    if (activeSnapshot?.run?.id == runId) {
      activeSnapshot = null
      activeTurns = emptyList()
      pendingActionEcho = null
    }
    refreshLibrary()
    val jwt = authSession?.accessToken
    if (!jwt.isNullOrBlank()) {
      viewModelScope.launch { aiClient.deleteCloudSave(jwt, runId, onRefreshToken = ::refreshJwtForClient) }
    }
  }

  fun updateSettings(transform: (AppSettings) -> AppSettings) {
    val updated = transform(settings)
    settings = updated
    settingsStore.saveSettings(updated)
  }

  private fun rememberIdentity(name: String, pronouns: String? = null) {
    val trimmed = name.trim()
    if (trimmed.isNotBlank()) lastPlayerName = trimmed
    if (!pronouns.isNullOrBlank()) lastPronouns = pronouns
    settingsStore.saveIdentity(name, pronouns)
  }

  fun startCuratedStory(
    book: FeaturedBookSummary,
    playerName: String,
    pronouns: String,
    stakes: StakesMode,
    storyLength: StoryLength = StoryLength.FULL,
    skillOverrides: Map<String, Int> = emptyMap(),
    loveInterest: String? = null,
  ) {
    if (!canStartNewBook()) {
      currentScreen = AppScreen.HOME
      return
    }
    val jwt = authSession?.accessToken
    if (jwt.isNullOrBlank()) {
      authError = null
      authInfo = "Sign in to begin \"${book.title}\"."
      currentScreen = AppScreen.AUTH
      return
    }
    if (!isNetworkAvailable()) {
      offlineErrorBanner = "You're offline — Reconnect to start."
      return
    }

    pendingChapterTransition = null
    lastFailedAction = null
    offlineErrorBanner = null
    customInputDraft = ""
    rememberIdentity(playerName, pronouns)
    skillBuildError = null
    isGenerating = true
    streamingText = ""

    viewModelScope.launch {
      val startedAtMs = System.currentTimeMillis()
      when (
        val res = coordinator.startFeatured(
          userJwt = jwt,
          bookId = book.id,
          playerName = playerName,
          pronouns = pronouns,
          stakesMode = stakes.name,
          storyLength = storyLength.name,
          intensity = settings.intensity.name,
          skillOverrides = skillOverrides,
          loveInterest = loveInterest,
          onRefreshToken = ::refreshJwtForClient,
        )
      ) {
        is StoryStartResult.Success -> {
          val remainingMs = 1200L - (System.currentTimeMillis() - startedAtMs)
          if (remainingMs > 0L) delay(remainingMs)
          cloudRepo.cacheRunLocally(res.snapshot, res.openingTurn)
          activeSnapshot = res.snapshot
          activeTurns = listOf(res.openingTurn)
          isGenerating = false
          refreshLibrary()
          currentScreen = AppScreen.STORY
        }
        is StoryStartResult.Error -> {
          isGenerating = false
          if (res.isAuthExpired) {
            signOutWithMessage(res.message)
          } else {
            skillBuildError = res.message
            offlineErrorBanner = res.message
            currentScreen = AppScreen.SKILL_BUILD
          }
        }
      }
    }
  }

  fun maxAllowedIntensity(): StoryIntensity = when (ageTier) {
    "UNDER_13" -> StoryIntensity.MILD
    "TEEN_13_17" -> StoryIntensity.STANDARD
    else -> StoryIntensity.MATURE
  }

  private fun clampSettingsIntensityForAgeTier(tier: String) {
    val capped = when {
      tier == "UNDER_13" && settings.intensity != StoryIntensity.MILD -> StoryIntensity.MILD
      tier == "TEEN_13_17" && settings.intensity == StoryIntensity.MATURE -> StoryIntensity.STANDARD
      else -> settings.intensity
    }
    if (capped != settings.intensity) {
      val next = settings.copy(intensity = capped)
      settings = next
      settingsStore.saveSettings(next)
    }
  }

  fun isBookAllowedForAgeTier(book: FeaturedBookSummary): Boolean = when (ageTier) {
    "UNDER_13" -> book.ageRating.equals("ALL_AGES", ignoreCase = true)
    "TEEN_13_17" -> !book.ageRating.equals("MATURE", ignoreCase = true)
    else -> true
  }

  fun isBookPreferredMatch(book: FeaturedBookSummary): Boolean {
    if (preferredGenres.isEmpty()) return false
    val label = book.genreLabel.lowercase()
    return preferredGenres.any { g ->
      val tok = g.trim().lowercase()
      tok.isNotBlank() && (
        label.contains(tok) ||
          (tok == "action" && label.contains("mercenary")) ||
          (tok == "historical" && (label.contains("medieval") || label.contains("history"))) ||
          (tok == "slice-of-life" && label.contains("school"))
        )
    }
  }

  fun filteredAndSortedFeaturedBooks(): List<FeaturedBookSummary> {
    val eligible = featuredBooks.filter(::isBookAllowedForAgeTier)
    if (preferredGenres.isEmpty()) return eligible
    val (matched, rest) = eligible.partition(::isBookPreferredMatch)
    return matched + rest
  }

  fun saveReaderPreferences(
    newAgeTier: String,
    newGenres: List<String>,
    defaultName: String,
    defaultPronouns: String,
    completedOnboarding: Boolean = true,
  ) {
    val cleanTier = newAgeTier.trim().uppercase()
    val cleanGenres = newGenres.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(6)
    val cleanName = defaultName.trim().take(40)
    val cleanPronouns = defaultPronouns.trim().take(30)

    settingsStore.saveReaderPreferences(
      ageTier = cleanTier,
      preferredGenres = cleanGenres,
      defaultPlayerName = cleanName,
      defaultPronouns = cleanPronouns,
      onboardingCompleted = completedOnboarding,
    )
    ageTier = cleanTier
    preferredGenres = cleanGenres
    onboardingCompleted = completedOnboarding
    if (cleanName.isNotBlank()) lastPlayerName = cleanName
    if (cleanPronouns.isNotBlank()) lastPronouns = cleanPronouns
    clampSettingsIntensityForAgeTier(cleanTier)

    val jwt = authSession?.accessToken ?: return
    viewModelScope.launch {
      aiClient.saveReaderPreferences(
        userJwt = jwt,
        prefs = ReaderPreferencesPayload(
          ageTier = cleanTier,
          preferredGenres = cleanGenres,
          defaultPlayerName = cleanName,
          defaultPronouns = cleanPronouns,
          onboardingCompleted = completedOnboarding,
        ),
        onRefreshToken = ::refreshJwtForClient,
      )
    }
  }

  fun completeOnboarding(
    newAgeTier: String,
    newGenres: List<String>,
    defaultName: String,
    defaultPronouns: String,
    launchGuide: Boolean,
  ) {
    saveReaderPreferences(
      newAgeTier = newAgeTier,
      newGenres = newGenres,
      defaultName = defaultName,
      defaultPronouns = defaultPronouns,
      completedOnboarding = true,
    )
    if (launchGuide) {
      startOrimGuide(defaultName.trim().ifBlank { lastPlayerName.ifBlank { "Traveler" } })
    } else {
      settingsStore.markOrimGuideDone()
      currentScreen = AppScreen.HOME
    }
  }

  fun startOrimGuide(playerName: String = lastPlayerName.ifBlank { "Traveler" }) {
    pendingChapterTransition = null
    lastFailedAction = null
    val (snap, opening) = FeaturedBookCatalog.createOrimGuideRun(playerName)
    cloudRepo.cacheRunLocally(snap, opening)
    activeSnapshot = snap
    activeTurns = listOf(opening)
    customInputDraft = ""
    customPrologueGenre = "Welcome"
    customPrologueCta = "Enter"
    pendingSkillSourceScreen = AppScreen.HOME
    refreshLibrary()
    navigateTo(AppScreen.CUSTOM_PROLOGUE)
  }

  fun startCustomTale(
    playerName: String,
    pitch: String,
    genres: List<String>,
    storyLength: StoryLength,
    isWildcard: Boolean,
    pronouns: String = lastPronouns.ifBlank { "They/Them" },
    stakesMode: StakesMode = StakesMode.STANDARD,
    replaceRunId: String? = null,
  ) {
    if (!canStartNewBook()) {
      currentScreen = AppScreen.HOME
      return
    }
    val discardId = replaceRunId ?: previewCustomRunId
    if (!discardId.isNullOrBlank()) {
      db.deleteRun(discardId)
      if (previewCustomRunId == discardId) previewCustomRunId = null
      refreshLibrary()
    }
    pendingChapterTransition = null
    lastFailedAction = null
    lastCustomParams = CustomLaunchParams(playerName, pronouns, pitch, genres, storyLength, stakesMode, isWildcard)
    customSetupError = null
    rememberIdentity(playerName, pronouns)

    val placeholderSnap = FullSaveSnapshot(
      run = StoryRun(
        id = "pending_custom_${System.currentTimeMillis()}",
        title = if (isWildcard) "Unwritten Fate" else "Custom Tale",
        premise = pitch.ifBlank { "An unexpected turn in a place where choices linger." },
        startMode = if (isWildcard) StartMode.WILDCARD else StartMode.CUSTOM_TALE,
        pacingModel = PacingModel.PLAYER_PACED,
        stakesMode = stakesMode,
        storyLength = storyLength,
        intensity = settings.intensity,
      ),
      character = CharacterState(name = playerName.ifBlank { "Traveler" }, pronouns = pronouns),
      npcs = emptyList(),
      pocket = emptyList(),
      openThreads = emptyList(),
      actSummaries = emptyList(),
      notebook = emptyList(),
    )
    customPrologueGenre = genres.firstOrNull()?.takeIf { it.isNotBlank() } ?: if (isWildcard) "Wildcard" else "Original"
    customPrologueCta = "Step Inside"

    val jwt = authSession?.accessToken
    if (jwt.isNullOrBlank() || !isNetworkAvailable()) {
      customSetupError = if (jwt.isNullOrBlank()) {
        "Please sign in to create a custom story."
      } else {
        "You're offline — reconnect to start a custom story."
      }
      activeSnapshot = placeholderSnap
      activeTurns = emptyList()
      customInputDraft = ""
      navigateTo(AppScreen.CUSTOM_PROLOGUE)
      return
    }

    activeSnapshot = placeholderSnap
    activeTurns = emptyList()
    customInputDraft = ""
    offlineErrorBanner = null
    isGenerating = true
    pendingActionEcho = null
    streamingText = ""
    navigateTo(AppScreen.CUSTOM_PROLOGUE)

    val lengthLabel = when (storyLength) {
      StoryLength.SHORT -> "Short"
      StoryLength.FULL -> "Full"
      StoryLength.EPIC -> "Epic"
    }
    viewModelScope.launch {
      when (
        val res = coordinator.setupCustom(
          userJwt = jwt,
          playerName = playerName,
          pronouns = pronouns,
          pitch = pitch,
          genres = genres,
          length = lengthLabel,
          stakesMode = stakesMode.name,
          intensity = settings.intensity.name,
          isWildcard = isWildcard,
          replaceRunId = discardId,
          onRefreshToken = ::refreshJwtForClient,
        )
      ) {
        is StoryStartResult.Success -> {
          if (res.genreTag.isNotBlank()) customPrologueGenre = res.genreTag
          if (res.ctaLabel.isNotBlank()) customPrologueCta = res.ctaLabel
          previewCustomRunId = res.snapshot.run.id
          cloudRepo.cacheRunLocally(res.snapshot, res.openingTurn)
          activeSnapshot = res.snapshot
          activeTurns = listOf(res.openingTurn)
          isGenerating = false
          refreshLibrary()
        }
        is StoryStartResult.Error -> {
          isGenerating = false
          if (res.isAuthExpired) {
            signOutWithMessage(res.message)
          } else {
            customSetupError = res.message
          }
        }
      }
    }
  }

  fun retryCustomSetup() {
    val p = lastCustomParams ?: return
    startCustomTale(
      playerName = p.playerName,
      pitch = p.pitch,
      genres = p.genres,
      storyLength = p.storyLength,
      isWildcard = p.isWildcard,
      pronouns = p.pronouns,
      stakesMode = p.stakesMode,
      replaceRunId = previewCustomRunId ?: activeSnapshot?.run?.id,
    )
  }

  fun enterCustomPrologueStory() {
    val snap = activeSnapshot ?: return
    if (isGenerating) return
    skillBuildError = null
    if (snap.run.id == "orim_guide") {
      currentScreen = AppScreen.STORY
    } else {
      pendingSkillSourceScreen = AppScreen.CUSTOM_PROLOGUE
      currentScreen = AppScreen.SKILL_BUILD
    }
  }

  fun finalizeCustomStorySkills(skillAllocation: Map<String, Int>) {
    val snap = activeSnapshot ?: return
    if (isGenerating) return
    val jwt = authSession?.accessToken
    if (jwt.isNullOrBlank()) {
      signOutWithMessage("Sign in to continue your story.")
      return
    }
    if (!isNetworkAvailable()) {
      skillBuildError = "You're offline — Reconnect to start your story."
      return
    }
    skillBuildError = null
    isGenerating = true
    viewModelScope.launch {
      when (val res = coordinator.finalizeCustomSkills(jwt, snap.run.id, skillAllocation, ::refreshJwtForClient)) {
        is SnapshotUpdateResult.Success -> {
          isGenerating = false
          previewCustomRunId = null
          cloudRepo.cacheRunLocally(res.snapshot, res.openingTurn)
          activeSnapshot = res.snapshot
          if (res.openingTurn != null) {
            activeTurns = listOf(res.openingTurn)
          }
          refreshLibrary()
          currentScreen = AppScreen.STORY
        }
        is SnapshotUpdateResult.Error -> {
          isGenerating = false
          if (res.isAuthExpired) signOutWithMessage(res.message)
          else skillBuildError = res.message
        }
      }
    }
  }

  fun resumeRun(snapshot: FullSaveSnapshot) {
    activeSnapshot = snapshot
    activeTurns = db.getTurnsForAct(snapshot.run.id, snapshot.run.currentAct)
    offlineErrorBanner = null
    lastFailedAction = null
    pendingChapterTransition = buildTransitionIfPending(snapshot, activeTurns)
    val needsSkillSetup = snapshot.run.startMode != StartMode.STORY_SHELF &&
      snapshot.run.turnCountInScene == 0 &&
      activeTurns.size <= 1 &&
      snapshot.character.skills.filter { it.opposingSkill == null }.all { it.value == 0 } &&
      pendingChapterTransition == null
    currentScreen = when {
      snapshot.run.lifecycleState == RunLifecycleState.COMPLETED -> AppScreen.EPILOGUE
      needsSkillSetup -> {
        pendingSkillSourceScreen = AppScreen.CUSTOM_PROLOGUE
        AppScreen.SKILL_BUILD
      }
      else -> AppScreen.STORY
    }

    val session = authSession
    if (session != null && snapshot.run.id != "orim_guide" && isNetworkAvailable()) {
      viewModelScope.launch {
        if (activeTurns.isEmpty()) {
          val fetched = cloudRepo.ensureActTurnsCached(session, snapshot.run.id, snapshot.run.currentAct, ::refreshJwtForClient)
          if (activeSnapshot?.run?.id == snapshot.run.id) activeTurns = fetched
        }
        val fresh = cloudRepo.refreshRunFromCloud(session, snapshot.run.id, ::refreshJwtForClient)
        if (fresh != null && activeSnapshot?.run?.id == fresh.run.id) {
          activeSnapshot = fresh
          pendingChapterTransition = buildTransitionIfPending(fresh, activeTurns)
          refreshLibrary()
        }
      }
    }
  }

  private fun buildTransitionIfPending(snapshot: FullSaveSnapshot, turns: List<TurnRecord>): ChapterTransitionInfo? {
    val completedAct = when {
      snapshot.run.lifecycleState == RunLifecycleState.ACTIVE && snapshot.run.pendingChapterAdvance ->
        snapshot.run.currentAct
      snapshot.run.lifecycleState == RunLifecycleState.ACTIVE && snapshot.run.currentAct > 1 && turns.isEmpty() ->
        snapshot.run.currentAct - 1
      else -> return null
    }
    val completedBeat = snapshot.run.chapterSpine.firstOrNull { it.chapter == completedAct }
    val nextBeat = snapshot.run.chapterSpine.firstOrNull { it.chapter == completedAct + 1 }
    return ChapterTransitionInfo(
      completedLabel = completedBeat?.label?.takeIf { it.isNotBlank() } ?: "Chapter $completedAct",
      nextLabel = nextBeat?.label?.takeIf { it.isNotBlank() } ?: "Chapter ${completedAct + 1}",
      recap = "",
    )
  }

  fun insertItemIntoInput(item: PocketItem) {
    pendingUsedItem = item
    if (backStack.lastOrNull() == AppScreen.PROFILE) {
      backStack.removeAt(backStack.lastIndex)
    }
    currentScreen = AppScreen.STORY
  }

  fun clearPendingUsedItem() {
    pendingUsedItem = null
  }

  fun clearHubFeedback() {
    hubFeedbackBanner = null
  }

  fun triggerHubAction(actionId: String) {
    val snap = activeSnapshot ?: return
    if (isGenerating) return
    when (val res = HubEngine.triggerAction(snap, actionId)) {
      is HubOutcome.Blocked -> {
        hubFeedbackBanner = res.reason
      }
      is HubOutcome.Updated -> {
        hubFeedbackBanner = res.feedback.takeIf { it.isNotBlank() }
        cloudRepo.cacheRunLocally(res.snapshot)
        activeSnapshot = res.snapshot
        refreshLibrary()
      }
      is HubOutcome.TriggerScene -> {
        hubFeedbackBanner = res.feedback.takeIf { it.isNotBlank() }
        cloudRepo.cacheRunLocally(res.snapshot)
        activeSnapshot = res.snapshot
        refreshLibrary()
        submitTurnInternal(res.promptText, isCustomTyped = false, beginNextChapter = false)
      }
    }
  }

  fun goBackInHub() {
    val snap = activeSnapshot ?: return
    if (isGenerating) return
    when (val res = HubEngine.goBack(snap)) {
      is HubOutcome.Updated -> {
        hubFeedbackBanner = null
        cloudRepo.cacheRunLocally(res.snapshot)
        activeSnapshot = res.snapshot
        refreshLibrary()
      }
      is HubOutcome.Blocked -> {
        hubFeedbackBanner = res.reason
      }
      else -> Unit
    }
  }

  fun resumeHubAfterScene() {
    val snap = activeSnapshot ?: return
    if (isGenerating) return
    val resumed = HubEngine.resumePausedHubAfterScene(snap)
    hubFeedbackBanner = null
    cloudRepo.cacheRunLocally(resumed)
    activeSnapshot = resumed
    refreshLibrary()
  }

  fun exitHubToNextChapter() {
    val snap = activeSnapshot ?: return
    if (isGenerating) return
    val exitPrompt = HubEngine.buildExitActionText(snap)
    val cleared = HubEngine.clearHubOnExit(snap)
    hubFeedbackBanner = null
    cloudRepo.cacheRunLocally(cleared)
    activeSnapshot = cleared
    refreshLibrary()
    submitTurnInternal(exitPrompt, isCustomTyped = false, beginNextChapter = true)
  }

  fun beginNextChapter() {
    val snap = activeSnapshot ?: return
    val nextAct = if (snap.run.pendingChapterAdvance) snap.run.currentAct + 1 else snap.run.currentAct
    submitTurnInternal(
      actionText = "Begin Chapter $nextAct",
      isCustomTyped = false,
      beginNextChapter = true,
    )
  }

  fun retryLastAction() {
    val (action, isCustom) = lastFailedAction
      ?: (customInputDraft.takeIf { it.isNotBlank() }?.let { it to true })
      ?: ("Continue" to false)
    val beginNext = action.startsWith("Begin Chapter ", ignoreCase = true)
    submitTurnInternal(action, isCustomTyped = isCustom, beginNextChapter = beginNext)
  }

  fun completeActiveRunAndOpenEpilogue() {
    val snap = activeSnapshot ?: run {
      currentScreen = AppScreen.HOME
      return
    }
    if (snap.run.lifecycleState == RunLifecycleState.COMPLETED) {
      currentScreen = AppScreen.EPILOGUE
      refreshActiveRunFromCloud()
      return
    }
    val completedLocal = snap.copy(
      run = snap.run.copy(
        lifecycleState = RunLifecycleState.COMPLETED,
        lastUpdatedAtMs = System.currentTimeMillis(),
      ),
    )
    activeSnapshot = completedLocal
    db.saveSnapshot(completedLocal)
    refreshLibrary()
    currentScreen = AppScreen.EPILOGUE

    val jwt = authSession?.accessToken ?: return
    if (snap.run.id == "orim_guide") return
    viewModelScope.launch {
      when (val res = coordinator.completeRun(jwt, snap.run.id, ::refreshJwtForClient)) {
        is SnapshotUpdateResult.Success -> {
          cloudRepo.cacheRunLocally(res.snapshot)
          if (activeSnapshot?.run?.id == res.snapshot.run.id) {
            activeSnapshot = res.snapshot
          }
          refreshLibrary()
        }
        is SnapshotUpdateResult.Error -> Unit
      }
    }
  }

  fun submitAction(actionText: String, isCustomTyped: Boolean) {
    submitTurnInternal(actionText, isCustomTyped, beginNextChapter = false)
  }

  private fun submitTurnInternal(
    actionText: String,
    isCustomTyped: Boolean,
    beginNextChapter: Boolean,
  ) {
    val snap = activeSnapshot ?: return
    val baseTrimmed = actionText.trim().let { if (isCustomTyped) it.take(MAX_CUSTOM_ACTION_CHARS) else it }
    if (baseTrimmed.isEmpty() || isGenerating) return
    if (isCustomTyped && baseTrimmed.count { it.isLetterOrDigit() } < 2) {
      offlineBannerRetryable = false
      offlineErrorBanner = "Describe what your character says or does."
      return
    }
    val usedItem = pendingUsedItem
    val trimmed = if (usedItem != null && !beginNextChapter) {
      "[Using: ${usedItem.name}] $baseTrimmed"
    } else {
      baseTrimmed
    }

    if (snap.run.id == "orim_guide") {
      val wasCustomTurn = isCustomTyped && activeTurns.lastOrNull()?.id == "orim_t3"
      when (val res = coordinator.advanceOrimGuide(snap, activeTurns, trimmed)) {
        is OrimAdvanceResult.CompletedGuide -> {
          settingsStore.markOrimGuideDone()
          val completed = snap.copy(
            run = snap.run.copy(
              lifecycleState = RunLifecycleState.COMPLETED,
              lastUpdatedAtMs = System.currentTimeMillis(),
            ),
          )
          db.saveSnapshot(completed)
          activeSnapshot = null
          activeTurns = emptyList()
          refreshLibrary()
          navigateTo(AppScreen.HOME)
        }
        is OrimAdvanceResult.NextTurn -> {
          isGenerating = true
          pendingActionEcho = trimmed
          streamingText = ""
          viewModelScope.launch {
            val liveProse = if (wasCustomTurn && isNetworkAvailable() && authSession?.accessToken != null) {
              aiClient.requestOrimGuideReaction(
                userJwt = authSession!!.accessToken,
                actionText = trimmed,
                playerName = snap.character.name,
                previousProse = activeTurns.lastOrNull()?.proseText.orEmpty(),
                onRefreshToken = ::refreshJwtForClient,
              )
            } else {
              null
            }
            val finalTurn = if (!liveProse.isNullOrBlank()) {
              res.nextTurn.copy(proseText = liveProse)
            } else {
              res.nextTurn
            }
            cloudRepo.cacheRunLocally(res.updatedSnapshot, finalTurn)
            val fullText = finalTurn.proseText
            if (settings.streamLive && fullText.length > 24) {
              delay(120)
              val words = fullText.split(" ")
              val step = (words.size / 14).coerceAtLeast(2)
              var idx = 0
              while (idx < words.size) {
                idx = (idx + step).coerceAtMost(words.size)
                streamingText = words.take(idx).joinToString(" ")
                delay(38)
              }
            } else {
              delay(220)
            }
            activeSnapshot = res.updatedSnapshot
            activeTurns = activeTurns + finalTurn
            streamingText = ""
            pendingActionEcho = null
            isGenerating = false
          }
        }
      }
      return
    }

    if (!isNetworkAvailable()) {
      lastFailedAction = trimmed to isCustomTyped
      offlineBannerRetryable = true
      offlineErrorBanner = "You're offline — Reconnect to continue"
      if (isCustomTyped) customInputDraft = trimmed
      return
    }

    val jwt = authSession?.accessToken
    if (jwt.isNullOrBlank()) {
      authError = null
      authInfo = "Sign in to continue your story with live AI."
      if (isCustomTyped) customInputDraft = trimmed
      currentScreen = AppScreen.AUTH
      return
    }

    offlineErrorBanner = null
    isGenerating = true
    pendingActionEcho = if (!beginNextChapter && !baseTrimmed.equals("Continue", ignoreCase = true)) baseTrimmed else null
    streamingText = ""
    if (isCustomTyped) customInputDraft = ""
    pendingUsedItem = null

    viewModelScope.launch {
      val buffer = StringBuilder()
      coordinator.streamTurn(
        userJwt = jwt,
        runId = snap.run.id,
        actionText = trimmed,
        isCustomTyped = isCustomTyped,
        beginNextChapter = beginNextChapter,
        onRefreshToken = ::refreshJwtForClient,
      ).collect { event ->
        when (event) {
          is ServerTurnEvent.Chunk -> {
            buffer.append(event.text)
            if (settings.streamLive) {
              streamingText = SupabaseAiClient.stripStreamingMarkers(buffer.toString())
            }
          }
          is ServerTurnEvent.Completed -> {
            val prevHub = activeSnapshot?.run?.activeHub
            val isTerminal = event.snapshot.run.lifecycleState == RunLifecycleState.ENDING ||
              event.snapshot.run.lifecycleState == RunLifecycleState.FINALE_PENDING ||
              event.snapshot.run.lifecycleState == RunLifecycleState.COMPLETED
            val savedSnap = if (isTerminal) {
              event.snapshot.copy(run = event.snapshot.run.copy(activeHub = null))
            } else if (event.snapshot.run.activeHub == null && prevHub != null) {
              event.snapshot.copy(run = event.snapshot.run.copy(activeHub = prevHub))
            } else {
              event.snapshot
            }
            cloudRepo.cacheRunLocally(savedSnap, event.turn)
            activeSnapshot = savedSnap
            activeTurns = db.getTurnsForAct(savedSnap.run.id, savedSnap.run.currentAct)
            pendingChapterTransition = event.chapterTransition?.let {
              ChapterTransitionInfo(it.completedLabel, it.nextLabel, it.recap)
            }
            event.inkwell?.let {
              inkwellStatus = it
              authSession?.userId?.let { uid -> settingsStore.saveInkwellBadge(uid, it.badgeLabel) }
            }
            lastFailedAction = null
            streamingText = ""
            pendingActionEcho = null
            isGenerating = false
            refreshLibrary()
            settingsStore.setLastBookTitle(savedSnap.run.title)
            if (settings.readingRemindersEnabled) {
              ReadingReminderScheduler.sync(getApplication(), enabled = true, bookTitle = savedSnap.run.title)
            }
          }
          is ServerTurnEvent.Error -> {
            streamingText = ""
            pendingActionEcho = null
            isGenerating = false
            if (event.isAuthExpired) {
              if (isCustomTyped) customInputDraft = trimmed
              signOutWithMessage(event.message)
            } else {
              offlineBannerRetryable = !event.isQuotaExceeded && event.isOfflineOrNetwork
              lastFailedAction = if (offlineBannerRetryable) (trimmed to isCustomTyped) else null
              if (event.isQuotaExceeded) {
                val waitMins = event.retryAfterMinutes.takeIf { it > 0 } ?: 60
                inkwellStatus = inkwellStatus.copy(inkPercent = 0, retryAfterMinutes = waitMins)
                if (settings.readingRemindersEnabled) {
                  ReadingReminderScheduler.scheduleInkwellRefill(getApplication(), waitMins, snap.run.title)
                }
              }
              offlineErrorBanner = event.message
              if (isCustomTyped) customInputDraft = trimmed
            }
          }
        }
      }
    }
  }

  private fun signOutWithMessage(message: String) {
    authManager.signOut()
    authSession = null
    offlineErrorBanner = null
    streamingText = ""
    pendingActionEcho = null
    isGenerating = false
    authError = message
    currentScreen = AppScreen.AUTH
  }

  fun exportStoryPdfUri(snapshot: FullSaveSnapshot, format: ExportFormat = ExportFormat.FINISHED_BOOK): Uri =
    ExportAndUpdateHelper.exportStoryPdfUri(getApplication(), db, snapshot, format)

  private suspend fun ensureAllTurnsCachedLocally(snapshot: FullSaveSnapshot): List<TurnRecord> {
    val localTurns = withContext(Dispatchers.IO) { db.getAllTurnsForRun(snapshot.run.id) }
    val missingAnyChapter = (1..snapshot.run.currentAct.coerceAtLeast(1)).any { act ->
      localTurns.none { it.actNumber == act }
    }
    val session = authSession
    if ((localTurns.isEmpty() || missingAnyChapter) &&
      snapshot.run.id != "orim_guide" &&
      session != null &&
      isNetworkAvailable()
    ) {
      val remoteTurns = aiClient.fetchStoryTurns(session.accessToken, snapshot.run.id, ::refreshJwtForClient)
      if (remoteTurns.isNotEmpty()) {
        withContext(Dispatchers.IO) {
          remoteTurns.forEach { t -> db.appendTurn(snapshot.run.id, t) }
        }
        return withContext(Dispatchers.IO) { db.getAllTurnsForRun(snapshot.run.id) }
      }
    }
    return localTurns
  }

  fun openBookReader(snapshot: FullSaveSnapshot) {
    activeSnapshot = snapshot
    bookReaderTurns = db.getAllTurnsForRun(snapshot.run.id)
    bookReaderLoading = bookReaderTurns.isEmpty()
    navigateTo(AppScreen.BOOK_READER)
    viewModelScope.launch {
      val cached = ensureAllTurnsCachedLocally(snapshot)
      if (activeSnapshot?.run?.id == snapshot.run.id) {
        bookReaderTurns = cached
      }
      val session = authSession
      if (session != null && snapshot.run.id != "orim_guide" && isNetworkAvailable()) {
        val fresh = cloudRepo.refreshRunFromCloud(session, snapshot.run.id, ::refreshJwtForClient)
        if (fresh != null && activeSnapshot?.run?.id == fresh.run.id) {
          activeSnapshot = fresh
          refreshLibrary()
        }
      }
      bookReaderLoading = false
    }
  }

  fun goBackFromBookReader() = navigateBack()

  fun shareStoryPdf(
    snapshot: FullSaveSnapshot,
    format: ExportFormat,
    onReady: (Uri) -> Unit,
    onError: (String) -> Unit,
  ) {
    if (exportBusy) return
    exportBusy = true
    viewModelScope.launch {
      runCatching {
        ensureAllTurnsCachedLocally(snapshot)
        withContext(Dispatchers.IO) {
          ExportAndUpdateHelper.exportStoryPdfUri(getApplication(), db, snapshot, format)
        }
      }.onSuccess { uri ->
        exportBusy = false
        onReady(uri)
      }.onFailure { err ->
        exportBusy = false
        onError(err.message?.takeIf { it.isNotBlank() } ?: "Could not export PDF right now.")
      }
    }
  }

  fun saveStoryPdfToPhone(
    snapshot: FullSaveSnapshot,
    format: ExportFormat,
    onSaved: (SavedPdfResult) -> Unit,
    onError: (String) -> Unit,
  ) {
    if (exportBusy) return
    exportBusy = true
    viewModelScope.launch {
      runCatching {
        ensureAllTurnsCachedLocally(snapshot)
        withContext(Dispatchers.IO) {
          ExportAndUpdateHelper.saveStoryPdfToDownloads(getApplication(), db, snapshot, format)
        }
      }.onSuccess { saved ->
        exportBusy = false
        onSaved(saved)
      }.onFailure { err ->
        exportBusy = false
        onError(err.message?.takeIf { it.isNotBlank() } ?: "Could not save PDF to Downloads.")
      }
    }
  }

  fun continueSaga(
    snapshot: FullSaveSnapshot,
    timeSkip: String = "DAYS_LATER",
    sequelDirection: String = "",
    storyLength: StoryLength = snapshot.run.storyLength,
    onError: (String) -> Unit = {},
  ) {
    if (isGenerating) return
    if (!canStartNewBook()) {
      onError("Finish or close one of your active books before starting Book ${(snapshot.run.sagaBookNumber + 1)}.")
      currentScreen = AppScreen.HOME
      return
    }
    val jwt = authSession?.accessToken
    if (jwt.isNullOrBlank()) {
      authError = null
      authInfo = "Sign in to continue this saga."
      currentScreen = AppScreen.AUTH
      return
    }
    if (!isNetworkAvailable()) {
      onError("You're offline — Reconnect to continue the saga.")
      return
    }
    val previousScreen = currentScreen
    pendingChapterTransition = null
    lastFailedAction = null
    offlineErrorBanner = null
    customInputDraft = ""
    isGenerating = true
    streamingText = ""
    activeTurns = emptyList()
    currentScreen = AppScreen.STORY

    viewModelScope.launch {
      when (
        val res = coordinator.continueSaga(
          userJwt = jwt,
          runId = snapshot.run.id,
          timeSkip = timeSkip,
          sequelDirection = sequelDirection,
          storyLength = storyLength.name,
          onRefreshToken = ::refreshJwtForClient,
        )
      ) {
        is StoryStartResult.Success -> {
          cloudRepo.cacheRunLocally(res.snapshot, res.openingTurn)
          activeSnapshot = res.snapshot
          activeTurns = listOf(res.openingTurn)
          isGenerating = false
          refreshLibrary()
        }
        is StoryStartResult.Error -> {
          isGenerating = false
          if (res.isAuthExpired) {
            signOutWithMessage(res.message)
          } else {
            activeSnapshot = snapshot
            currentScreen = if (previousScreen == AppScreen.STORY) AppScreen.EPILOGUE else previousScreen
            onError(res.message)
          }
        }
      }
    }
  }

  private fun isNetworkAvailable(): Boolean {
    val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
      ?: return false
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  }
}
