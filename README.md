# Echoes of Choice

An AI-powered interactive fiction app for Android, built with **Kotlin** and **Jetpack Compose** for calm, distraction-free reading on Paper, Stone, and Midnight themes.

---

## Features

- **Curated Featured Shelf & Custom Worlds:** Jump straight into curated stories (*The Second Invitation*, *No Crown for the Bastard*, *Iron & Silver*, and more), pitch your own world in **Custom Story**, spin fate with **Surprise Me**, or start with **Orim's Guide**.
- **Adaptive Cast:** Choose your ex-partner's gender (`Claire Brooks` or `Lucas Brooks`) during character setup for *The Second Invitation*.
- **Reader Profile & Milestones (`v7.2.0`):**
  - Track your **Reading Record** (`Started`, `Finished`, `Pages Read`), account status, and **Inkwell** level in **Profile → Overview**.
  - Unlock **16 Reading Milestones** across Journey & Craft, Character & Stakes, and 4 secret **Hidden Echoes** in **Profile → Milestones**.
- **In-Story Journal (`You | World`):** Inspect Opposed Traits, Skills, Pocket items, People You've Met, Clocks, Holdings, and Known Places without cluttering the page.
- **Crafted Reading Experience:**
  - Three calibrated themes (**Paper**, **Stone**, **Midnight**) with adjustable prose text size, **Story Intensity** (`Mild`, `Standard`, `Mature`), **Skill Numbers** visibility, live streaming toggle, and tactile haptics.
  - **Write your own action** alongside curated choices at every turn.
  - Export finished or in-progress runs as formatted **PDF** books, and receive gentle **Reading Reminders** & **Inkwell Refill** notifications.
- **Account & Sync:** Google Sign-In, Email/Password authentication with password recovery, cloud save syncing, and automatic release update checks.

---

## Architecture (Android Client)

- `android/app/src/main/kotlin/com/echoesofchoice/app/`:
  - `ui/home/`: Library, Featured Story Cover, Identity & Skill Setup, Custom Story & Prologue, Finished Shelf, and **Reader Profile** (`Overview | Milestones`).
  - `ui/story/`: Live Story reader, Quick Reader Sheet, **Journal** (`ProfileScreen`), Book Reader, PDF Export bottom sheet, and Epilogue.
  - `ui/auth/`: Google-first & Email authentication with inline validation and password reset.
  - `ui/settings/`: Theme, typography, storytelling, notification, and GitHub update checks.
  - `data/`: SQLite cache (`EchoesDatabaseHelper`), Reading stats & 16 milestones (`ReaderStats`), PDF generation (`StoryPdfExporter`), and release checker (`ExportAndUpdateHelper`).
  - `notifications/`: 3-day reading reminders and Inkwell refill alerts (`ReadingReminderScheduler`).
  - `security/`: Release signing integrity check (`AppIntegrityGuard`).

---

## Recent Changelog

### v7.2.0 (`versionCode = 21`)
- **Reader Profile & 16 Milestones:** Added a dedicated `Profile` hub (`Overview | Milestones`) with Reading Record stats, Inkwell bar, `Dev` / `Beta Tester` / `Reader` badges, and 16 milestones (including 4 masked Hidden Echoes).
- **Gender-Adaptive Cast:** Added Claire / Lucas selection in `IdentitySetupScreen` for *The Second Invitation*.
- **Auth Redesign:** Put **Continue with Google** first, added **Browse Library** back navigation, password **Show/Hide**, keyboard actions, **Forgot password?**, inline validation, and clean sign-out state resets.
- **UI, Theme & Update Polish:** Renamed in-story `Profile` to `Journal`, tidied `World` scroll clipping & travel labels, compacted Featured Story cards, fixed `Stone` theme swatch & `Midnight` switch contrast, added 12-hour automatic update checks + Home banner, and added book-personalized reminders & Inkwell refill alerts.

---

## Local Build

```powershell
cd android
.\gradlew.bat testDebugUnitTest assembleRelease
```

Release builds look for signing config at `~/.echoes-signing/keystore.properties` (kept outside the repository).
