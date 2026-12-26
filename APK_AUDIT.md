# 7anime Android + Android TV App Audit (`D:\7anime`)

**Scope:** Read-only code and build audit of `D:\7anime`. No application code was modified; the TV UI is treated as locked/final for any future mobile changes.  
**Build & Test Verification Result (Run During Audit):**
- Command: `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --console=plain` (with `JAVA_HOME` pointing to JBR 17).
- Result: **BUILD SUCCESSFUL** (`44 actionable tasks: 44 up-to-date`).
- Unit Tests: **16 tests total, 0 failures, 0 errors, 0 skipped** (`AnimeCacheManagerTest`: 4, `AnimeMapperTest`: 1, `PlaybackResolverTest`: 5, `HomeRepositoryTest`: 2, `SearchAndScheduleRepositoryTest`: 3, `ExampleUnitTest`: 1).
- Generated APK: `D:\7anime\app\build\outputs\apk\debug\app-debug.apk` (`28,478,136` bytes).
- Live runtime execution on physical Phone / Android TV hardware (`ExampleInstrumentedTest`, live video decode on device, OAuth round-trip in Chrome Custom Tabs, TCL TV D-Pad traversal): **not verified** in this terminal workspace.

---

## 1. Tech Stack

- **Language & Toolchain:** Kotlin `2.2.10`, Android Gradle Plugin `9.2.1`, Gradle `9.4.1`, Kotlin Compose Compiler plugin (`org.jetbrains.kotlin.plugin.compose`), Java `VERSION_11` source/target compatibility (`gradle/libs.versions.toml`, `app/build.gradle.kts`).
- **SDK Levels & Versioning:** `compileSdk = 37`, `minSdk = 23`, `targetSdk = 36`, `versionCode = 2`, `versionName = "2.0"` (`app/build.gradle.kts`).
- **UI System:**
  - **100% Jetpack Compose** (`compose-bom:2026.02.01`, Material 3, Material Icons Extended) with Edge-to-Edge (`enableEdgeToEdge()` in `MainActivity.kt`).
  - **Single Legacy XML View Layout:** `app/src/main/res/layout/exo_player_texture_view.xml` (`androidx.media3.ui.PlayerView` with `app:surface_type="texture_view"` and `app:use_controller="false"`) hosted inside Compose via `AndroidView` in `ui/player/PlayerScreen.kt`.
  - No `androidx.leanback` XML Fragments/Activities are used; TV 10-foot UI is implemented directly in Compose (`FloatingBottomNav.kt`, `TvFocusModifiers.kt`, `isTv` branches across screens).
- **Architecture:** Single-activity (`MainActivity`) MVVM + Repository pattern + reactive singleton state store (`SessionStore` exposing `StateFlow`s) + Jetpack Compose Navigation (`navigation-compose:2.8.8`).
- **Libraries (`gradle/libs.versions.toml`, `app/build.gradle.kts`):**
  - Core & Lifecycle: `androidx.core:core-ktx:1.19.0`, `lifecycle-runtime-ktx:2.11.0`, `lifecycle-viewmodel-compose:2.11.0`, `activity-compose:1.13.0`, `navigation-compose:2.8.8`.
  - Media & Player: Media3 `1.6.0` (`media3-exoplayer`, `media3-exoplayer-hls`, `media3-datasource-okhttp`, `media3-ui`).
  - Networking & Serialization: Retrofit `3.0.0` + `converter-gson`, OkHttp `5.1.0` + `logging-interceptor`.
  - Images & QR: Coil `coil-compose:2.7.0`, ZXing `core:3.5.3`.
  - Storage & Auth: `androidx.security:security-crypto:1.1.0-alpha06` (`EncryptedSharedPreferences`), `androidx.datastore:datastore-preferences:1.1.4`, `androidx.browser:browser:1.8.0` (Custom Tabs).
  - Testing: `junit:4.13.2`, `androidx.test.ext:junit:1.3.0`, `espresso-core:3.7.0`, `compose-ui-test-junit4`.

---

## 2. Project Structure

```text
D:\7anime\
├── build.gradle.kts, settings.gradle.kts, gradle/libs.versions.toml
├── ref-assets/                         # Reference mobile screenshots (01..08), logo source PNG, README.md
└── app/
    ├── build.gradle.kts                # App config, BuildConfig URLs/public client keys, dependencies
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml     # Permissions, LAUNCHER + LEANBACK_LAUNCHER, tv_banner, deep link sevenanime://auth/callback
        │   ├── keepRules/rules.keep
        │   ├── java/com/bhimanijay/sevenanime/
        │   │   ├── MainActivity.kt             # Initializes RetrofitClient, Coil cache, SessionStore, OAuth deep links, AppNavigation
        │   │   ├── navigation/AppNavigation.kt # NavHost, Screen routes, shared AuthDialog & WatchlistStatusPickerDialog, TV vs Mobile chrome
        │   │   ├── data/
        │   │   │   ├── api/            # Retrofit clients, REST & GraphQL interfaces, AuthInterceptor (unused)
        │   │   │   ├── cache/          # AnimeCacheManager (in-memory LRU + TTL + request deduplication)
        │   │   │   ├── local/          # SessionStore, SecureAuthStorage, PlayerPreferencesStore (DataStore)
        │   │   │   ├── mapper/         # AnimeMapper (backend & AniList DTO -> domain models + filler heuristics)
        │   │   │   ├── model/          # Domain & DTO classes (Anime, Auth, Library, Player, Profile, Progress)
        │   │   │   ├── network/        # FallbackDns (System DNS + Google DoH), NetworkDiagnostics (unused)
        │   │   │   ├── player/         # PlaybackResolver (/api/media/session normalization & stream DTO mapping)
        │   │   │   └── repository/     # Home, Anime, Search, Schedule, Library, Profile, Progress, Auth, SkipTimes, TitleLogo
        │   │   └── ui/
        │   │       ├── auth/           # AuthDialog, AuthViewModel (Email/OTP/Reset + Google/Discord Custom Tabs + TV QR)
        │   │       ├── browse/         # BrowseScreen, BrowseViewModel (multi-filter catalog grid)
        │   │       ├── components/     # AnimeCard, AnimeCardSkeleton, FloatingBottomNav (+ TvNavigationRail), TopSiteBar,
        │   │       │                   # Top10Carousel, UpcomingHeroCarousel, WatchlistStatusDialog, QrCodeImage, TvFocusModifiers,
        │   │       │                   # LiquidGlass, glass/{SevenAnimeGlass, SevenAnimeGlassDropdown, GlasmioInteractiveHighlight}
        │   │       ├── details/        # AnimeDetailsScreen, AnimeDetailsViewModel
        │   │       ├── home/           # HomeScreen, HomeViewModel, FilterChipPill
        │   │       ├── latest/         # LatestScreen, LatestViewModel (currently orphaned/unwired from navigation)
        │   │       ├── library/        # LibraryScreen, LibraryViewModel
        │   │       ├── player/         # PlayerScreen, PlayerViewModel, AmbientLightExtractor
        │   │       ├── profile/        # ProfileScreen, ProfileViewModel (ViewModel unused by screen)
        │   │       ├── schedule/       # ScheduleScreen, ScheduleViewModel
        │   │       ├── search/         # SearchScreen, SearchViewModel
        │   │       └── theme/          # Color.kt, Theme.kt, Type.kt
        │   └── res/                    # Drawables (logo, tv_banner, ic_google_logo, ic_discord_logo), layout, mipmaps, values, xml
        ├── test/...                    # 6 unit test files (16 tests total)
        └── androidTest/...             # ExampleInstrumentedTest.kt (default template test)
```

---

## 3. TV vs Mobile Architecture & Detection

### Detection Mechanism
- Implemented in `ui/components/TvFocusModifiers.kt`:
  - `rememberIsTvDevice()` memoizes `isTelevisionDevice(context, config)` using `context`, `config.screenWidthDp`, and `config.uiMode`.
  - `isTelevisionDevice()` returns `true` when:
    1. `UiModeManager.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION`, OR
    2. `FEATURE_LEANBACK` is present, OR
    3. `!FEATURE_TOUCHSCREEN && config.screenWidthDp >= 720`.
- Manifest support (`AndroidManifest.xml`):
  - Declares `<uses-feature android:name="android.software.leanback" android:required="false" />` and `<uses-feature android:name="android.hardware.touchscreen" android:required="false" />`.
  - Single `MainActivity` exposes both `CATEGORY_LAUNCHER` and `CATEGORY_LEANBACK_LAUNCHER` plus `android:banner="@drawable/tv_banner"`.

### Split of Files & Resources
- **TV-Only Composables / Resources:**
  - `TvNavigationRail` and `TvRailItem` inside `ui/components/FloatingBottomNav.kt`.
  - `TvFullscreenEpisodesDrawer` inside `ui/player/PlayerScreen.kt`.
  - TV QR Quick Sign-In card block inside `ui/auth/AuthDialog.kt`.
  - `app/src/main/res/drawable/tv_banner.png` (`320x180` Leanback banner).
- **Mobile-Only Composables / UI Chrome:**
  - `TopSiteBar` + `NotificationsDialog` (`ui/components/TopSiteBar.kt`).
  - `FloatingBottomNav` (`ui/components/FloatingBottomNav.kt`).
  - Inline scrollable Watch Page (server card, title summary card, List/Grid episodes section below 16:9 `videoStage`, Fullscreen expand/exit icon) in `ui/player/PlayerScreen.kt`.
  - Mobile centered hero poster layout in `ui/details/AnimeDetailsScreen.kt`.
  - Phone orientation & immersive system bar switching (`SCREEN_ORIENTATION_SENSOR_LANDSCAPE` / `UNSPECIFIED`) in `ui/player/PlayerScreen.kt`.
- **Shared Across Both (Branched via `isTv`):**
  - `navigation/AppNavigation.kt` (chooses `Row { TvNavigationRail + NavHost }` vs `Box { NavHost + TopSiteBar + FloatingBottomNav }`).
  - `ui/components/TvFocusModifiers.kt` (`tvFocusableClickable`: scales `1.06f` on TV vs `1.04f` mobile, wider focus border/shadow on TV).
  - `ui/components/Top10Carousel.kt` (`banner` artwork + left-to-right scrim + `468.dp` height on TV vs portrait `poster` + `520.dp` height on mobile).
  - `ui/home/HomeScreen.kt`, `ui/browse/BrowseScreen.kt`, `ui/schedule/ScheduleScreen.kt` (`GridCells.Fixed(2)` on TV vs `LazyColumn` on mobile), `ui/search/SearchScreen.kt`, `ui/library/LibraryScreen.kt`, `ui/details/AnimeDetailsScreen.kt` (split poster+logo row on TV vs stacked centered on mobile), `ui/profile/ProfileScreen.kt` (`widthIn(max = 900.dp)` centered on TV), `ui/player/PlayerScreen.kt`, `ui/player/AmbientLightExtractor.kt` (longer sample interval `2400ms` / `16x9` on TV API < 31).

---

## 4. Screens & Navigation Flow

### Navigation Graph (`navigation/AppNavigation.kt`)
- Single `NavHost` starting at `Screen.Home`:
  - Main Chrome Tabs (`showChrome = true`):
    1. `home` (`HomeScreen`)
    2. `browse` (`BrowseScreen`)
    3. `schedule` (`ScheduleScreen`)
    4. `search` (`SearchScreen`)
    5. `library` (`LibraryScreen`)
  - Secondary / Detail Routes (`showChrome = false`, hide `FloatingBottomNav`, `TopSiteBar`, and `TvNavigationRail`):
    - `profile` (`ProfileScreen`)
    - `details/{anilistId}` (`AnimeDetailsScreen`)
    - `player/{anilistId}/{episodeNumber}` (`PlayerScreen`)
  - Shared Overlays hosted at `AppNavigation` root:
    - `AuthDialog` (triggered on sign-in, avatar tap when guest, or watchlist/like actions while signed out).
    - `WatchlistStatusPickerDialog` (triggered on any card/`+` button across `Home`, `Browse`, `Search`, `Library`).
- **Orphaned Screen:** `ui/latest/LatestScreen.kt` exists on disk but has no route in `Screen` / `AppNavigation.kt` (`onViewAllLatest` on Home currently routes to `Screen.Schedule`).

### Screen-by-Screen UI Summary (Mobile vs TV)
- **Home (`ui/home/HomeScreen.kt`):**
  - Mobile: Full-bleed `Top10Carousel` under floating `TopSiteBar`, `Continue Watching` landscape cards (when signed in), `Top Weekly Animes`, `Top Weekly Movies`, `Top [Genre] Animes` (with selectable genre chips), `New Animes/Movies/OVAs`, `Latest Episodes` cards, `UpcomingHeroCarousel`, `Popular All Time`.
  - TV: Same sections inside `TvNavigationRail` + `40.dp` horizontal overscan, `468.dp` widescreen hero, `172.dp` portrait cards with smooth D-Pad `animateScrollToItem`.
- **Browse (`ui/browse/BrowseScreen.kt`):**
  - Capsule search field + 5 liquid glass dropdown filters (`Sort`, `Genre`, `Format`, `Year`, `Season`, `Reset`) + `2`-column mobile / adaptive `164.dp` TV grid with `Load More`.
- **Schedule (`ui/schedule/ScheduleScreen.kt`):**
  - 7 glass weekday pills (`MON`–`SUN` with episode counts in device local timezone) + mobile `LazyColumn` list or TV `GridCells.Fixed(2)` grid of airing cards with `AIRING SOON` / `RELEASED` status pill.
- **Search (`ui/search/SearchScreen.kt`):**
  - Capsule search field (`300ms` debounce); idle view shows `Trending Searches` numbered pills; active results show `2`-column mobile / `168.dp` adaptive TV grid.
- **Library (`ui/library/LibraryScreen.kt`):**
  - Guest state shows frosted glass Sign-In prompt card; signed-in shows 8 tabs (`Watching`, `Plan to Watch`, `Completed`, `On Hold`, `Dropped`, `Recently Watched`, `Liked`, `History`) with `EP X` progress bars in `History` tab.
- **Anime Details (`ui/details/AnimeDetailsScreen.kt`):**
  - Mobile: Centered poster over dark gradient backdrop, stylized title logo (or text fallback), metadata pills (`★`, year, eps, format, genres), `Watch now` / `Resume EP X` white pill + Watchlist Status dropdown + Heart like circle, expandable synopsis, Episode filters (`All`, `Canon`, `Mixed`, `Filler`, `Sub`, `Dub`), episode search, pagination (`1–50`), and episode rows.
  - TV: Left-aligned poster + logo metadata split with `40.dp` overscan margins.
- **Profile (`ui/profile/ProfileScreen.kt`):**
  - Close `X` button + `Profile` title + `Account` glass dropdown (when logged in) or `Sign In` button; overlapping avatar on banner + `@username` / `7anime.qd.je` pill; 2-column stat cards (`Watching`, `Total Saved`); `About` card; clickable `Personal stats` card (opens `PersonalStatsDialog`); `Playback Preferences` card with `Auto-Skip OP/ED`, `Ambient Light Mode`, and `Autoplay Next` glass switches. On TV, constrained to `widthIn(max = 900.dp)`.
- **Player (`ui/player/PlayerScreen.kt`):**
  - Mobile portrait: Top `16:9` ExoPlayer `TextureView` surrounded by `AmbientLightGlowLayer` glow + floating glass overlays (`Back`, `Ambient`, `Audio`, `CC`, `Settings`, `-10s`/`Play-Pause`/`+10s`, seekbar, skip pill), followed below by `Streaming Servers` card (`Server 1/2/3`, `SUB/DUB` or Server 2 language chips, `Subs`/`Speed`/`Ambient` dropdown pills), Title summary card, and `Episodes` section with List/Grid toggle + pagination.
  - Mobile fullscreen / Android TV (`isFullscreen` defaults `true` on TV): Fullscreen video wrapped in 4-edge Ambient glow bezel (`18.dp/12.dp` when Ambient ON on TV), top toolbar (`Back`, `Server`/`Audio`/`Subs` glass dropdowns, `Ambient`, `Episodes` drawer icon on TV, `Settings`), stylized title logo + metadata + concise `<epNum> <epTitle>` overlay when controls are visible, and slide-in `TvFullscreenEpisodesDrawer`.

---

## 5. Features Status Matrix

| Feature | Status | Code Evidence / Notes |
| --- | --- | --- |
| Home Feed, Hero Carousel, Genre & Format Filters | **Working (build/unit-tested); runtime UI not verified on device** | `HomeRepository.kt`, `HomeViewModel.kt`, `HomeRepositoryTest.kt` (AniList primary + backend fallback + fallback recent-airing generator). |
| Stylized Transparent Title Logos (TV & Movies) | **Working (code-verified); live API not verified** | `TitleLogoResolver.kt` (`/api/anime/logos`, `/api/anime/{id}/logo`, `api.ani.zip` fallback; 4-day hit / 3-min miss TTL). |
| Browse Multi-Facet Filtering (`Sort/Genre/Format/Year/Season`) | **Working (build/unit-tested); live UI not verified** | `BrowseScreen.kt`, `SearchRepository.kt`, `AniListApiService.kt` (`BROWSE_ANIME`), `SearchAndScheduleRepositoryTest.kt`. |
| Search (Debounced + Trending Suggestions) | **Working (build/unit-tested); live UI not verified** | `SearchScreen.kt`, `SearchViewModel.kt`, `SearchRepository.kt` (AniList primary + backend fallback). |
| Weekly Airing Schedule (`MON`–`SUN` local timezone) | **Working (build/unit-tested); live UI not verified** | `ScheduleScreen.kt`, `ScheduleRepository.kt` (AniList `airingSchedules` primary + backend fallback). |
| Supabase Email/Password, OTP, Password Recovery & OAuth (`Google`, `Discord`) | **Partial / live auth not verified** | `AuthDialog.kt`, `AuthViewModel.kt`, `SessionStore.kt`, `AndroidManifest.xml` (`sevenanime://auth/callback`); TV browser/QR flow depends on TV having a browser or external login. |
| 30-Day Persistent Session & Non-Destructive Network Error Handling | **Working (code-verified); long-lived expiry not verified** | `SessionStore.kt`, `SecureAuthStorage.kt` (retains tokens on `0`/`5xx`, wipes only on confirmed `401/403` refresh rejection or explicit sign out). |
| Universal 5-Status Watchlist Picker (`+` everywhere) & Favorites | **Working (code-verified); live backend sync not verified** | `WatchlistStatusDialog.kt`, `AppNavigation.kt`, `AnimeDetailsScreen.kt`, `SessionStore.kt`. |
| Library (`Watching`..`Dropped`, `Recently Watched`, `Liked`, `History`) | **Working (code-verified); live hydration not verified** | `LibraryScreen.kt`, `SessionStore.kt` (batch hydrates missing poster/cover images from AniList GraphQL). |
| Native Media3 HLS / MP4 Playback & Multi-Server Failover (`Server 1/2/3`) | **Partial (unit-tested URL resolution); live stream decode not verified on device** | `PlaybackResolver.kt`, `PlaybackResolverTest.kt`, `PlayerScreen.kt` (automatic fallback across `candidateUrls` -> `server3`). |
| Multi-Source Intro/Outro/Recap Skip System + Auto-Skip | **Partial** | `SkipTimesRepository.kt`: Stream windows & AniSkip v2 (`api.ani.zip` MAL lookup) implemented; Tier 3 AnimeSkip proxy is **disabled** because `BuildConfig.ANIME_SKIP_CLIENT_ID` is `""` (`app/build.gradle.kts`). |
| Ambient Light Mode (Mobile + TV) & DataStore Persistence | **Working (code-verified); visual FPS on TCL TV hardware not verified** | `AmbientLightExtractor.kt`, `PlayerPreferencesStore.kt`, `PlayerScreen.kt`. |
| Video Resolution / Quality Selector inside Player | **Broken / Missing** | `PlayerScreen.kt` (`onTracksChanged`) only collects `C.TRACK_TYPE_AUDIO` and `C.TRACK_TYPE_TEXT`; no `C.TRACK_TYPE_VIDEO` variant selector exists in UI or settings. |
| Notifications Bell & Latest Releases Modal | **Working (code-verified); live feed not verified** | `TopSiteBar.kt`, `SessionStore.refreshNotifications()`. |
| Legacy `Latest` Screen | **Dead / Unwired** | `ui/latest/LatestScreen.kt` has no route in `AppNavigation.kt`. |

---

## 6. Data, APIs, Auth & Persistence

### APIs Used
1. **7Anime Cloudflare Worker Backend** (`BuildConfig.BACKEND_BASE_URL` configured in `app/build.gradle.kts`, interface in `data/api/ApiService.kt`):
   - Catalog/Meta: `/api/health`, `/api/anime/feed`, `/api/anime/trending`, `/api/anime/search`, `/api/anime/recent-airing`, `/api/anime/notifications/recent`, `/api/anime/schedule`, `/api/anime/logos`, `/api/anime/{id}`, `/api/anime/{id}/episodes`, `/api/anime/{id}/logo`, `/api/anime/{id}/external-ids`, `/api/anime/{id}/likes` (`GET`/`POST`/`DELETE`).
   - Streaming/Skip: `/api/media/session`, `/api/media/skip-times/anime-skip` (used via raw OkHttp call in `SkipTimesRepository.kt` when configured).
   - Auth/User: `/api/auth/email/{login,signup,verify-otp,resend,recovery}`, `/api/auth/session/refresh`, `/api/auth/exchange`, `/api/auth/logout`, `/api/auth/me`, `/api/auth/watchlist`, `/api/auth/likes`, `/api/auth/history`.
2. **AniList GraphQL (`https://graphql.anilist.co/`)** (`AniListApiService.kt`, `AniListRetrofitClient.kt`): Primary source for batched Home sections (`GetHomepageSections`), Search (`SEARCH_ANIME`), Browse (`BROWSE_ANIME`), Schedule (`AIRING_SCHEDULE`), Media details (`MEDIA_DETAILS`), and batch hydration (`BATCH_MEDIA_BY_IDS`).
3. **Supabase Auth (`BuildConfig.SUPABASE_URL`)** (`SessionStore.kt`): Direct Custom Tabs OAuth authorize URL (`/auth/v1/authorize?provider=google|discord&redirect_to=sevenanime://auth/callback`), handling both PKCE `ticket`/`code` exchange and fragment `access_token`/`refresh_token`.
4. **Ani.zip (`https://api.ani.zip/mappings?anilist_id=...`)**: Fallback mapping for `mal_id`, `clearlogo`, `imdb_id` -> Metahub `images.metahub.space` (`TitleLogoResolver.kt`, `SkipTimesRepository.kt`).
5. **AniSkip v2 (`https://api.aniskip.com/v2/skip-times/...`)**: `op`, `ed`, `recap` windows (`SkipTimesRepository.kt`).
6. **Google DNS-over-HTTPS (`https://dns.google/resolve`)**: Fallback DNS in `FallbackDns.kt`.

### Auth, Storage & Watch Progress
- **Auth & Token Attachment:** `RetrofitClient.httpClient` attaches `Authorization: Bearer <token>` only when `request.url.host` matches the configured backend host (`RetrofitClient.kt`). On `401`, `SessionStore` synchronizes token refresh via `refreshMutex` (`refreshAccessTokenIfNeeded()`), updating tokens or clearing session only on explicit logout or `401/403` invalid refresh responses.
- **Local Storage:**
  - `SecureAuthStorage.kt`: `EncryptedSharedPreferences` (`AES256_SIV` / `AES256_GCM`, fallback to `MODE_PRIVATE`) stores `auth_token`, `refresh_token`, `expires_at`, user metadata, `player_auto_skip`, `player_auto_next`, `player_preferred_server`, `player_preferred_audio`. *(Note: `getPreferredServer`/`Audio` are defined in `SecureAuthStorage.kt` but not called in `PlayerViewModel.kt`.)*
  - `PlayerPreferencesStore.kt`: Jetpack Preferences DataStore (`sevenanime_player_prefs`) stores `ambient_light_enabled` (default `true`), `auto_skip_enabled`, and `auto_next_enabled`, synced with `SessionStore`.
- **Caching:**
  - OkHttp disk cache: `25 MB` each for backend (`okhttp_backend_cache`) and external client (`okhttp_external_cache`) (`RetrofitClient.kt`). Notice `AniListRetrofitClient.kt` does **not** attach a disk `Cache`.
  - Coil image cache: `25%` heap memory cache + `100 MB` disk cache (`coil_image_cache`) in `MainActivity.kt`.
  - In-memory caches: `AnimeCacheManager` (`250`-item LRU, `30 min` TTL, deduplicated in-flight `Deferred` calls), `HomeRepository` (`15 min` feed cache), `TitleLogoResolver` (`4 days` hit / `3 min` miss), `SkipTimesRepository` (`24 hr` hit / `6 hr` miss).
- **Watch History & Progress:** Saved optimistically into `SessionStore._continueWatching` and synced to `/api/auth/history` every **10 seconds** while playing (`> 3s` in `PlayerScreen.kt`), on `STATE_ENDED`, on `Back` exit, and on `DisposableEffect` dispose (`PlayerViewModel.saveProgress()`).

---

## 7. Video Player Deep-Dive (`ui/player/`, `data/player/`)

- **Engine:** `ExoPlayer` (`androidx.media3`, built in `PlayerScreen.kt`) bound to a `TextureView`-backed `PlayerView` (`res/layout/exo_player_texture_view.xml`) to avoid Compose `SurfaceView` black-screen/z-order bugs.
- **HLS / MP4 & Headers:** Uses `DefaultMediaSourceFactory(OkHttpDataSource.Factory(playerOkHttp))` built on `RetrofitClient.externalHttpClient` so `User-Agent` (Chrome UA), `Referer`, and extracted `Origin` attach to every `.m3u8`, `.ts`/`.m4s`, and `.vtt` subtitle request (`PlaybackResolver.extractOriginFromReferer`, `PlayerScreen.kt`). Supports `APPLICATION_M3U8` and `VIDEO_MP4`.
- **Servers & Failover:** `PlaybackResolver.SERVERS` defines `server1` (`7Anime HD`), `server2` (`Hindi / Multi`), and `server3` (`AniVault`). On `PlaybackException` (`onPlayerError`), advances through `candidateUrls` (`url + fallbackUrls`), then automatically fails over from `server1` to `server3` once (`s1AutoFailedOver`), otherwise displays inline Retry / Switch Server chips.
- **Audio, Sub/Dub & Quality:**
  - `server1` & `server3`: `sub` (Japanese) / `dub` (English). `server2`: dynamic multi-language list (`hin`, `eng`, `jpn`, etc.).
  - Supports embedded `C.TRACK_TYPE_AUDIO` and `C.TRACK_TYPE_TEXT` switching via `TrackSelectionOverride` (`PlayerScreen.kt`, `PlayerTracksDialog`, fullscreen glass dropdowns).
  - **Quality/Resolution Selection:** Not implemented (`C.TRACK_TYPE_VIDEO` tracks are not exposed; ExoPlayer relies purely on adaptive bitrate).
  - **Playback Speed:** `0.5x`, `0.75x`, `1.0x`, `1.25x`, `1.5x`, `2.0x`.
- **Subtitles:** WebVTT `.vtt` tracks parsed from backend (`subtitles` field on `PlaybackSource.Direct`) + embedded stream text tracks. `SubtitleView` shifts bottom padding dynamically (`0.34f`/`0.26f` when controls are visible vs `0.08f` when hidden) so subtitles do not collide with the seekbar.
- **Ambient Light:** `AmbientLightExtractor.kt` samples Coil artwork pre-playback, then captures `TextureView.getBitmap(24, 14)` (`16x9` on TV < API 31) every `1.5s–2.4s` and drives `AmbientLightGlowLayer` radial gradients.
- **Touch Gestures & TV Remote Controls:**
  - Touch: Single tap on `PlayerView` toggles `controlsVisible` and closes open player dropdowns; Slider scrubs seek position. **No** double-tap `-10s/+10s` or vertical brightness/volume swipe gestures.
  - TV Remote (`onPreviewKeyEvent` + `BackHandler` in `PlayerScreen.kt`):
    - `MEDIA_PLAY_PAUSE`, `MEDIA_PLAY`, `MEDIA_PAUSE`: toggles play/pause.
    - `DPAD_CENTER` / `ENTER` (when controls hidden): toggles play/pause; otherwise activates focused control.
    - `DPAD_LEFT` / `DPAD_RIGHT` (when controls hidden): seeks `-10s` / `+10s`.
    - `DPAD_UP` / `DPAD_DOWN` (when controls hidden): wakes controls and requests focus on active Skip Pill or Play/Pause button.
    - `BACK`: Priority chain closes open player dropdown -> `TvFullscreenEpisodesDrawer` -> `Settings`/`Tracks` dialog -> exits phone fullscreen -> saves progress and pops screen.

---

## 8. Design System, Colors, Typography, Spacing & Animations

- **Colors (`ui/theme/Color.kt`, `Theme.kt`):**
  - Base background `#100E11` (`SevenAnimeBackground`), deep `#141118`, top wash `#231E2C`, surfaces `#201D25` / `#29262F` / `#322E3A`.
  - Primary lavender `#B29CE0`, light `#C8B6EC`, neon accents `#A855F7` (purple), `#3B82F6` (blue), `#8AC4FF` (sky), `#F472B6` (pink), status `#FFD35A` / `#46D39A` / `#F59E0B` / `#FB7185` / `#FF8E8E`.
  - Glass fills (`SevenAnimeGlass.kt`): layered `#141118` translucent gradients (`~0.92–0.95` alpha `MODAL`, `~0.74–0.80` `REGULAR`, `~0.56–0.65` `CLEAR`, `#B29CE0`/`#3B82F6` wash `ACCENT`) with `1.dp` top-to-bottom white specular borders.
- **Typography (`ui/theme/Type.kt`):** Uses Material 3 `Typography` scale exclusively with `FontFamily.Default` (system Roboto/sans-serif; no bundled custom font files).
- **Spacing:**
  - Mobile screens use `12.dp–16.dp` horizontal padding, `top = 55.dp + statusBarsPadding()` under `TopSiteBar` on non-Home tabs (`AppNavigation.kt`), and `104.dp–110.dp` bottom content padding above `FloatingBottomNav`.
  - Android TV screens use `40.dp–44.dp` horizontal overscan padding, `28.dp–32.dp` top padding, `48.dp` bottom padding, and `24.dp` outer padding on `TvNavigationRail`.
- **Animations:**
  - `FloatingBottomNav`: Dynamic Island launch pop-out (`widthFactor` `0.38f -> 1f`, `scale` `0.90f -> 1f`, `spring(dampingRatio = 0.72f, stiffness = 360f)`) + active tab sliding capsule (`animateDpAsState`, `spring(0.78f, 420f)`).
  - `TvNavigationRail`: Width collapse/expand animation (`80.dp <-> 222.dp`, `spring(0.84f, 420f)`).
  - `TvFocusModifiers`: D-Pad/press scale spring (`0.965f` pressed, `1.04f`/`1.06f` focused).
  - `GlasmioInteractiveHighlight`: Touch-centered damped radial highlight (`PressInteraction` springs `3947.84f` attack / `157.91f` dissipation) + rim highlight.
  - `SevenAnimeGlassDropdownMenu`: Spring scale+fade unfold (`fadeIn` + `scaleIn(0.92f)`).
  - `Top10Carousel`: `6500ms` auto-advance + `Crossfade`.
  - `AnimeCardSkeleton`: Infinite `1250ms` linear shimmer sweep.
  - `AmbientLightExtractor`: `520ms` color `tween` cross-fade.

---

## 9. Problems, Bugs, Performance & Security Issues

### Build Status
- Debug build & unit tests **PASS** cleanly (`testDebugUnitTest` + `assembleDebug`).
- Release build optimization (`isMinifyEnabled` / `optimization`) is explicitly turned off (`enable = false` in `app/build.gradle.kts`), which leaves release APKs larger and unobfuscated (`rules.keep` is unused while optimization is off).

### Confirmed Functional Bugs / Gaps
1. **Nested Focusable Target Inside `AnimeCard` (`ui/components/AnimeCard.kt`):** Parent `Box` has `tvFocusableClickable` AND top-right `+` (`SevenAnimeGlassIconButton`) also uses `tvFocusableClickable`. On Android TV D-Pad navigation, focus can stop separately on the small `+` corner button before advancing between cards.
2. **Missing Video Quality / Resolution Picker (`ui/player/PlayerScreen.kt`):** Users cannot pick `1080p`/`720p`/`480p` manually from `.m3u8` variant playlists because `C.TRACK_TYPE_VIDEO` tracks are ignored.
3. **Tier 3 AnimeSkip Disabled (`app/build.gradle.kts`, `SkipTimesRepository.kt`):** `BuildConfig.ANIME_SKIP_CLIENT_ID` is `""`, so `fetchAnimeSkipProxy` never executes.
4. **Profile Watch Stats Incorrect (`data/repository/ProfileRepository.kt` & `ui/profile/ProfileScreen.kt`):** `ProfileScreen` ignores `ProfileViewModel` (which computes level/XP/history stats via `ProfileRepository`) and instead directly shows `WatchStatus.WATCHING` count & total watchlist count from `SessionStore` without calling `ProfileViewModel`.
5. **Unused Preferred Server/Audio Persistence (`data/local/SecureAuthStorage.kt`, `ui/player/PlayerViewModel.kt`):** `SecureAuthStorage` defines `getPreferredServer()`/`setPreferredServer()`/`getPreferredAudio()`/`setPreferredAudio()`, yet `PlayerViewModel.loadPlayback()` hardcodes `server = "server1"` and `language = "sub"` defaults instead of restoring saved server/audio preferences.
6. **Dead / Redundant Code:** `ui/latest/LatestScreen.kt` (unreachable), `ProfileViewModel.kt`/`ProfileRepository.kt` (unused by `ProfileScreen.kt`), `AuthInterceptor.kt` (redundant alongside inline interceptor in `RetrofitClient.kt`), `NetworkDiagnostics.kt` (unused), `HomeViewModel.toggleWatchlist()` (bypassed by `AppNavigation` watchlist picker).
7. **Missing Touch Video Gestures (`ui/player/PlayerScreen.kt`):** Single-tap only; no double-tap-to-seek or swipe brightness/volume gestures on mobile.

### Performance Notes
- **Heavy Shader Bottleneck Already Removed:** `SevenAnimeGlass` now uses pure Compose layered gradients/borders (zero AGSL / `GraphicsLayer` backdrop capture loops).
- **Remaining Performance Considerations:**
  - `AniListRetrofitClient.kt` has no OkHttp disk `Cache` (unlike `RetrofitClient.kt`'s `25 MB` caches), so repeated Browse/Schedule queries rely only on in-memory `AnimeCacheManager` (`HomeRepository`/`SearchRepository`) and have **no cache at all in `ScheduleRepository.kt`**.
  - `AnimeCacheManager` is in-memory only (cleared on process death); there is no disk JSON cache across cold app launches.
  - `PlayerScreen.kt` builds a new `OkHttpClient` (shallow copy via `externalHttpClient.newBuilder()`) and `DefaultMediaSourceFactory` inside `LaunchedEffect` per URL change; connection pool/cache are shared, though recreating `ExoPlayer` stream interceptors repeatedly isn't strictly necessary unless headers change.
  - `AmbientLightExtractor`: Uses `TextureView.getBitmap(w, h)` (`24x14` / `16x9`) every `1.5s–2.4s` cleanly on playing video frames and recycles bitmaps; however, on very low-end TV GPUs (`API 23–28`) even `getBitmap` readback has minor SurfaceTexture sync cost (only active when Ambient Light toggle is enabled).

### Security Notes
1. **`android:usesCleartextTraffic="true"` (`AndroidManifest.xml` line 26):** Allows unencrypted HTTP traffic app-wide instead of restricting HTTPS-only or scoping cleartext exceptions via a `networkSecurityConfig` if needed for specific HTTP streams.
2. **Client Publishable Key in `BuildConfig` (`app/build.gradle.kts`):** Contains `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY` compiled into `BuildConfig` (value intentionally omitted from report). As a public Supabase anon/publishable key it relies on backend/RLS enforcement, not secrecy; keep all privileged keys on `7anime-backend`.
3. **Logging:** `HttpLoggingInterceptor.Level.BASIC` runs in `RetrofitClient.kt` and `AniListRetrofitClient.kt` even in release builds (`BASIC` logs method/URL/status code without bodies or auth headers, though query params in URLs are logged to Logcat).
4. **OAuth Deep Link Handling (`MainActivity.kt`, `SessionStore.kt`):** Accepts either PKCE `ticket`/`code` or implicit token URL fragments (`access_token`/`refresh_token`) via `sevenanime://auth/callback`; prefer PKCE `ticket`/`code` exchange cleanly over implicit fragments where possible.
5. **Storage:** `SecureAuthStorage.kt` uses `EncryptedSharedPreferences` (with silent `MODE_PRIVATE` fallback if keystore initialization fails on older API 23 devices).

---

## 10. High-Risk Shared Code (Where Mobile Changes Could Break Locked TV UI)

**CRITICAL:** Because Mobile and Android TV share almost the entire UI and data codebase in `D:\7anime`, modifying any of the files below without guarding TV paths risks regressing the finalized TV 10-foot UI:

1. **`ui/components/TvFocusModifiers.kt`** — Used by **every** button, card, tab, chip, dropdown item, and switch on both Mobile and TV. Changing `focusedScale`, focus border drawing, `.focusable()` order, or `isTelevisionDevice()` directly breaks TV D-Pad navigation and focus visibility.
2. **`ui/components/glass/SevenAnimeGlass.kt` & `SevenAnimeGlassDropdown.kt`** — Shared by `TvNavigationRail`, `TvFullscreenEpisodesDrawer`, all Hero buttons, dropdown menus, and switches. Changing `SevenAnimeGlassButton`, `SevenAnimeGlassIconButton`, `SevenAnimeGlassPill`, `SevenAnimeGlassSwitch`, or `SevenAnimeGlassDropdownMenu` dimensions, padding, or focus request behavior alters TV 10-foot sizing and D-Pad trap/focus order.
3. **`navigation/AppNavigation.kt`** — Controls root branching (`if (isTv && showChrome)` vs phone chrome), `TvNavigationRail` placement, and shared `AuthDialog` / `WatchlistStatusPickerDialog` hosting.
4. **`ui/components/FloatingBottomNav.kt`** — Hosts **both** mobile `FloatingBottomNav` and TV `TvNavigationRail` (plus shared `BottomNavDestination` enum). Editing shared destination enum or helper styles impacts TV rail tabs.
5. **`ui/components/AnimeCard.kt`** — Rendered inside Home rails, Browse grid, Search grid, and Library grids on TV (`168.dp`–`172.dp` cards) as well as Mobile. Changing aspect ratio, clipping, or corner `+` focusability affects TV grid/rail focus traversal.
6. **`ui/components/Top10Carousel.kt`** — Shared Hero Banner controlled via `isTv` branches (`banner` vs portrait `poster`, `468.dp` vs `520.dp`, left cinema scrim, `Play`/`+`/`i`/`<`/`>` D-Pad pause-on-focus).
7. **`ui/player/PlayerScreen.kt` & `ui/player/AmbientLightExtractor.kt`** — Shares one `videoStage`, `onPreviewKeyEvent` TV remote handler, `BackHandler`, `SkipPill`, fullscreen top bar (`isFullscreen` defaults `true` on TV), `TvFullscreenEpisodesDrawer`, `PlayerSettingsDialog`, and `AmbientLightGlowLayer` bezel padding (`isTv && ambientLightEnabled`). Mobile edits to `videoStage`, `AnimatedVisibility(controlsVisible)`, or toolbar items directly change the TV player.
8. **All 6 Screen Files (`HomeScreen.kt`, `BrowseScreen.kt`, `ScheduleScreen.kt`, `SearchScreen.kt`, `LibraryScreen.kt`, `AnimeDetailsScreen.kt`, `ProfileScreen.kt`) + Dialogs (`AuthDialog.kt`, `WatchlistStatusDialog.kt`)** — Every one of these renders both Mobile and TV layouts inside shared composables branched by `isTv` (overscan paddings, `GridCells` column counts, TV max-width constraints, `DetailChip`, `FilterChipPill`).
9. **`data/local/SessionStore.kt` & Repositories (`HomeRepository`, `SearchRepository`, `ScheduleRepository`, `PlaybackResolver`, `SkipTimesRepository`)** — Shared state and networking for both form factors.
