# 7anime Website Audit, Mobile Parity Comparison & TV-Safe Plan

**Audit Scope & Rules:**
- **Website Source Inspected (Read-Only):** `E:\7ANIME_NEW` (`frontend/src/...`).
- **App Baseline Used:** `D:\7anime\APK_AUDIT.md`.
- **Live Website Browser Check (`https://www.7anime.qd.je` at `390 x 844`):** **not verified** in this audit session — `chrome_devtools` failed to attach (`DevToolsActivePort` missing / Chrome remote debugging disabled on the host). All website measurements, colors, fonts, spacing, breakpoints (`@media (max-width: 767px)` / `820px` / `375px`), APIs, and behaviors below come directly from reading the `E:\7ANIME_NEW\frontend` source files (supplemented only by the existing `D:\7anime\ref-assets\README.md` metadata from an earlier `412x924` capture).
- **TV Lock Rule:** Android TV UI in `D:\7anime` is **final** and must not change in visual appearance, D-Pad focus behavior, or remote key handling.

---

## PART 1: WEBSITE AUDIT (`E:\7ANIME_NEW`)

### 1.1 Tech Stack & Structure (`E:\7ANIME_NEW\frontend\package.json`)
- **Framework:** React `^19.3.1`, React Router `^7.18.5`, TypeScript `~7.0.2`, Vite `^8.3.6`.
- **Styling & UI Libraries:** Tailwind CSS v4 `^4.3.5`, custom CSS modules/stylesheets in `frontend/src/styles/`, `lucide-react ^1.74.0`, `@ui-sdk/core` + `@ui-sdk/react ^0.1.0-beta.13`, `youtube-ambientlight`.
- **State & Auth:** React Context (`frontend/src/context/AppContext.tsx`), Zustand `^5.1.0`, `@supabase/supabase-js ^2.119.1`.

### 1.2 Routes (`E:\7ANIME_NEW\frontend\src\App.tsx`)
- Primary routes:
  - `/` -> `HomePage`
  - `/anime` -> `BrowsePage`
  - `/schedule` -> `SchedulePage`
  - `/latest` -> `LatestPage`
  - `/genres` -> `GenresPage`
  - `/library` -> `LibraryPage`
  - `/anime/:id` and `/ani/:id` -> `AnimeDetailPage`
  - `/watch/:id` and `/anime/:id/:episode` -> `WatchPage`
  - `/profile` and `/user/:username` -> `ProfilePage`
  - `/settings` -> `SettingsPage`
  - `/watch-together` and `/watch-together/:code` -> `WatchTogetherPage`
  - `/leaderboard` -> `LeaderboardPage`
  - `/reset-password`, `/update-password`, `/about`, `/terms`, `/privacy`, `/developers`, `/search` (opens search view), `*` -> `NotFoundPage`.
- Redirects: `/discover` -> `/anime`; `/watchlist`, `/history`, `/downloads` -> `/library`; `/manga` -> `/anime`; `/community` -> `/`; `/appearance`, `/settings/sync`, `/sync` -> `/settings`.

### 1.3 Screens & Key Components (Mobile-Relevant Behavior)

1. **Global Chrome (`frontend/src/components/SiteHeader.tsx`, `styles/layout.css`, `styles/liquid-glass.css`)**
   - **Top Header (`.sitebar`, mobile `<=767px`):** Full-width fixed dock (`height: 54px`, `padding: 0 12px`, `border-bottom: 1px solid rgba(255, 255, 255, 0.08)`, scroll-hide via `computeNavbarScrollState` unless pinned/menu open). Left: `BrandMark`. Right: Notification Bell (with red dot when unread subscribed episode exists + dropdown popover), Overflow `MoreVertical` (`⋮`) menu (Watchlist/History counts, Theme/Language/Font drill-down subviews on mobile, Install App, Settings, Random anime), and Sign In pill or User Avatar trigger (`Profile` menu showing `Level`, `XP` progress, `VIP` badge). Center nav links & inline search bar are hidden on `<=767px`.
   - **Mobile Bottom Tab Bar (`MobileTabBar`, `.mobile-tabbar` in `SiteHeader.tsx` & `layout.css`):** Floating full-rounded pill (`width: min(92vw, 440px)`, `height: 60px`, `padding: 6px 10px`, `bottom: calc(12px + env(safe-area-inset-bottom))`, `border-radius: 9999px`). Contains 5 items:
     1. **Home** (`/`)
     2. **Browse** (`/anime` / `/anime/*` / `/genres`)
     3. **Latest** (`/latest`)
     4. **Search** (`button` opening `SearchModal` portal overlay — **not** a dedicated route page in mobile dock)
     5. **Library** (`/library`, includes saved item count badge when `> 0`)
2. **Home (`frontend/src/pages/HomePage.tsx`, `styles/home.css`)**
   - **Hero Spotlight (`.spot`, mobile `<=767px`):** `height: clamp(500px, 70svh, 580px)`, `min-height: 480px`. Full-bleed artwork with top-to-bottom cinematic gradient scrim (`.spot-cinematic-grade`), bottom-left `.spot-body` with title logo (`.spot-logo`, `max-height: clamp(48px, 9.5vh, 72px)`), wrapped frosted pills (`.spot-meta-frost`: Star score, year, eps, format, genres), 2-line `.spot-syn`, left action cluster (`Play` pill + circular `+` `LibraryStatusTrigger` + circular Info `i`), and bottom-right `<` `>` circular nav arrows (`38x38px`).
   - **Carousels & Sections (exact order in `HomePage.tsx`):**
     1. `Continue Watching` (landscape `cw` cards with progress bar; shown when entries exist)
     2. `Top Weekly Animes` (`t10` cards, `View All`)
     3. `Top Weekly Movies` (viewport-deferred `t10` cards)
     4. `Top [Genre] Animes` (with genre filter pills)
     5. `New Animes / Movies / OVAs` (format switch pills)
     6. `Most anticipated` (cards with anticipated date/countdown badges)
     7. `Newest Comments` (`.home-comments-grid` community comment cards)
     8. `Latest Episodes Grid` (`.latest-grid-4` landscape episode thumbnails with `SUB`/`DUB` badges + duration)
     9. `UpcomingCarousel` (countdown showcase)
3. **Cards & Universal Watchlist Picker (`frontend/src/components/AnimeCard.tsx`, `LibraryStatusTrigger.tsx`, `styles/poster-card.css`, `liquid-glass.css`)**
   - Portrait `2:3` poster card (`--poster-radius: 16px` grid `.ac`, `18px` rail `.t10`). Mobile widths: `.ac` `clamp(134px, 39vw, 156px)`, `.t10` `clamp(142px, 41vw, 166px)`.
   - Inside bottom gradient (`.ac-fade`/`.t10-fade`): stylized transparent `clearlogo` (`cov-clearlogo`) when available or text title + primary genre + `SUB`/`DUB` counts + `★ score`.
   - Top-right `+` / status trigger (`LibraryStatusTrigger`): opens `.library-status-picker` glass dropdown with 5 statuses (`Watching`, `Plan to Watch`, `Completed`, `On Hold`, `Dropped`), **custom Library Folders checkboxes + inline Create Folder input**, and `Remove` (or queues action and opens `AuthModal` when signed out).
4. **Browse (`frontend/src/pages/BrowsePage.tsx`, `styles/pages.css`)**
   - Page header + horizontally scrollable `.browse-filters` row on mobile (`<=767px`): `.browse-search-pill` (`width: 200px` mobile) + `GlassDropdownMenu` / mobile bottom-sheet `.facet-popover` (`border-radius: 22px 22px 0 0`) for Sort, Genres, Tags, Format, Season, Year, Status, Studio, Reset. Responsive poster grid (`AnimeCard`s) + pagination.
5. **Schedule (`frontend/src/pages/SchedulePage.tsx`)**
   - Horizontal day-selector pills (Mon–Sun with local `displayDate` & ep count badge), filter toolbar (search input + Format pills `All Formats`, `TV`, `MOVIE`, `ONA_OVA`, `SPECIAL` + Status pills), and airing cards showing `SchedulePosterImage`, countdown badge, episode number, and local airing time.
6. **Latest (`frontend/src/pages/LatestPage.tsx`)**
   - Header + `ALL` / `SUB` / `DUB` switch + filter input + responsive landscape episode drop grid (`AniListService.browseAnime({ status: 'releasing', sort: 'newest' })`).
7. **Search (`frontend/src/components/SearchModal.tsx`)**
   - Full-screen `.search-overlay` portal triggered from bottom tab bar or top header; `Titles` / `Describe` tabs, auto-focused input with **Voice Search** button (`SpeechRecognition`), recent search chips, and 2-column `AnimeCard` results grid.
8. **Library (`frontend/src/pages/LibraryPage.tsx`)**
   - Guest prompt when logged out. Signed-in view has **11 tabs**: 5 status tabs (`watching`, `plan`, `completed`, `on_hold`, `dropped`) + 6 collection/utility tabs (`recent`, `folders` custom playlists, `liked`, `history`, `watch_time`, `import` JSON/MAL/AniList import-export).
9. **Anime Details (`frontend/src/pages/AnimeDetailPage.tsx`, `styles/pages.css`)**
   - Backdrop hero (`--detail-hero-h: clamp(520px, 64vh, 600px)` at `<=820px`); mobile stacks centered poster (`max-width: clamp(140px, 36vw, 175px)`), centered title logo or title, centered meta chips, 3-line expandable synopsis (`RichText`), centered action row (`Watch now` `38px` pill + `LibraryStatusTrigger` + `Episode notifications Bell` + Share/Favorite — note Details has a **Bell episode alert button** & tabs: `episodes`, `related`, `similar`, `comments`, `downloads`), 2-column sidebar metadata glass box (`.detail-sidebar-meta`), and `WatchPlaylistPanel`-matching episode controls (List/Grid toggle, spoiler blur toggle, `Hide filler`, `Skip filler`, `Sub only`, `Dub only`, Canon/Mixed/Filler filters, season/arc/100-ep range selectors, and upcoming episode countdown card).
10. **Watch / Player (`frontend/src/pages/WatchPage.tsx`, `components/GlassPlayer.tsx`, `components/player/PlayerOverlayControls.tsx`, `components/player/PlayerSettingsPanel.tsx`, `components/WatchPlaylistPanel.tsx`, `styles/glassplayer.css`)**
    - Mobile vertical stack under `SiteHeader`: `16:9` edge-to-edge `GlassPlayer` (`border-radius: 0` on `<=767px`), `watch-server-bar` (`Server 1 Sub/Dub`, `Server 2 Hindi/Multi` + dynamic `Audio:` language pills when S2 active, `Server 3 Backup`, active playback pill + failover alert notice), `watch-ep-summary` (`{ep}. {title}` + expandable synopsis), `WatchAnimeMeta` card, `WatchPlaylistPanel` (search, arc/season dropdowns, sort, filler toggle, List/Grid toggle, 100-ep chunks), `WatchSidebarExtras` (related anime), and `WatchCommentsSection`.
    - **Does the website have a Quality Selector? YES:** `QualityController` (`services/player/hls/qualityController.ts`) exposes `hls.js` ABR levels (`qualityState.levels`). Exposed in TWO places inside `PlayerOverlayControls.tsx` & `PlayerSettingsPanel.tsx`:
      1. Quick bottom-dock quality pill (`Auto` / `1080p` / `720p` / bitrate kbps — hidden on extra-small screens via `glassplayer__btn--hide-sm` unless opened in Settings).
      2. **Settings Panel -> `Quality` tab** (`PlayerSettingsPanel.tsx` lines 321–383): shows `"Auto (Adaptive)"` + all detected resolution/bitrate levels, or an honest `"Manual quality selection is unavailable on this stream"` message for single-quality sources.
    - **Player Touch & Mobile UI (`PlayerOverlayControls.tsx`, `GlassPlayer.tsx`):** Single tap on touch reveals controls first when hidden without immediately pausing; center mobile transport cluster (`-skipStepSec`, Play/Pause, `+skipStepSec` — **no** double-tap seek or vertical brightness/volume swipe handlers exist in `GlassPlayer.tsx`); bottom mobile sheets (`useMobileSheet = isCompactViewport && !isFullscreen`) for Audio, Subtitles, Settings (`Playback`, `Quality`, `Audio`, `Subtitles`, `Ambient`, `Keys` shortcuts), Skip Intro/Outro floating pill, and `youtube-ambientlight` WebGL/Canvas live ambient frame glow (+ pre-playback blurred poster fallback `.glassplayer-ambient`). Notice `.glassplayer__top-bar` renders `animeLogoUrl` / title on the left and `7ANIME` brand mark on the right inside the player overlay.
11. **Profile & Profile Stats (`frontend/src/pages/ProfilePage.tsx`, `context/AppContext.tsx`, `utils/libraryStore.ts`, `styles/profile.css`)**
    - **Layout:** Left sidebar nav + stacked `#121212` cards (`--pf-radius: 24px` desktop, `16px` mobile). Top hero card has a `120px` mobile banner (`BannerEffectRenderer`), overlapping `AvatarBadge` (`AvatarDecorationRenderer`), bold username + `@handle`, bio, action pills (`Edit profile`, `Profile style`, `Copy link`), **XP & Level progress card** (`Level X · XP / nextLevelXp`, watch time `Math.floor(watchTimeMinutes / 60)h watched`, `4 badges`), `Active Profile Style` card, and `Recent Watchlist (N)` grid of `AnimeCard`s.
    - **How the Website Gets Profile Stats:**
      - `level`, `xp`, `isVip`, `avatarDecoration`, `bannerEffect`, `bannerUrl`, `bio`: hydrated from backend `GET /api/auth/me` (`user_metadata` / `profile`, fallback `0`, fixed `nextLevelXp = 75` in `AppContext.tsx` lines 227–242).
      - `watchTimeMinutes`: computed client-side in `computeWatchTimeMinutes(library)` (`libraryStore.ts` lines 462–469) as `Math.max(sum(history.positionSec / 60), sum(entry.progress * 24))`.
12. **Auth Modal (`frontend/src/components/Dialogs.tsx`)**
    - Mobile bottom-sheet dialog (`border-radius: 22px 22px 0 0` at `<=767px`): `Continue with Google`, `Continue with Discord`, Email/Password login, Register, Forgot Password, Update Password.

### 1.4 Backend & External APIs (`E:\7ANIME_NEW\frontend\src\services\apiClient.ts` & related)
- **7Anime Backend Worker:** `getHealth`, auth/OTP/recovery/refresh/exchange/logout, `getMe`, `updateProfile`, `getWatchlist`, `updateWatchlist`, `removeFromWatchlist`, `importWatchlist`, `getLikedAnimes`, `getWatchHistory`, `recordWatchHistory`, `clearWatchHistory`, `getLibraryFolders`, `upsertLibraryFolder`, `deleteLibraryFolder`, `getAnimeById`, `getAnimeArtwork`, `searchAnime`, `getLogo`, `getBatchLogos`, `getExternalIds`, `getHomepageFeed`, `getTrending`, plus `/api/media/session` playback session & `/api/anime/notifications/recent`, comments, likes, Watch Together rooms, Discord status.
- **Direct Client APIs:** AniList GraphQL (`AniListService`), Supabase OAuth (`signInWithDiscord` / PKCE & session auth), AniSkip v2 + AnimeSkip + `api.ani.zip` (via backend/services).

### 1.5 Exact Design Tokens & CSS Values (`E:\7ANIME_NEW\frontend\src\styles\`)

| Token / Property | Exact Value in Website Source | Source File |
| --- | --- | --- |
| Primary Font | `'Geist Variable', 'Geist', system-ui, -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif` (`woff2-variations`, weights `100 900`) | `tokens.css`, `fonts.css` |
| Default Theme (`graphite`) Background | `--c-bg: 16 14 17` (`#100E11`), gradient wash `#231e2c` -> `#1a1620` -> `#141118` | `themes.css` |
| Surface Colors | `--c-bg2: 32 29 37` (`#201D25`), `--c-surface: 41 38 47` (`#29262F`), `--c-surface2: 50 46 58` (`#322E3A`) | `themes.css` |
| Accent & Text Colors | `--c-accent: 178 156 224` (`#B29CE0`), `--c-accent-bright: 200 182 236` (`#C8B6EC`), `--c-text: 238 234 241` (`#EEEAF1`), `--c-text2: 171 163 182` (`#ABA3B6`), score star `#ffd35a`, danger `#ff8e8e` | `themes.css`, `home.css`, `tokens.css` |
| Profile Card Palette | Card `#121212`, Input `#262626`, Line `rgba(255,255,255,0.09)`, Radius `24px` (`16px` mobile) | `profile.css` |
| Mobile Horizontal Padding | `--pad: 14px` at `@media (max-width: 767px)` | `tokens.css` |
| Top Header Bar (Mobile) | `height: 54px`, `padding: 0 12px`, `border-bottom: 1px solid rgba(255,255,255,0.08)`, glass `blur(20px) saturate(180%)` | `layout.css` |
| Mobile Bottom Tab Bar | Floating pill `width: min(92vw, 440px)`, `height: 60px`, `padding: 6px 10px`, `bottom: calc(12px + env(safe-area-inset-bottom))`, `border-radius: 9999px`, `border: 1px solid rgba(255,255,255,0.22)`, active pill `rgba(255,255,255,0.22)` | `layout.css` |
| Hero (Mobile `<=767px`) | `height: clamp(500px, 70svh, 580px)`, title logo `max-height: clamp(48px, 9.5vh, 72px)`, Play/Circle actions `38px..42px` (`1:1` circles), Meta frost `min-height: 22..26px`, radius `999px`, backdrop `rgba(12,15,22,0.56)` + `blur(10px)` | `home.css`, `liquid-glass.css` |
| Poster Card Radius & Widths | Grid `.ac` `16px` (`clamp(134px, 39vw, 156px)` mobile), Rail `.t10` `18px` (`clamp(142px, 41vw, 166px)` mobile), `aspect-ratio: 2 / 3`, fallback `#0e0e12` | `poster-card.css` |
| Liquid Glass Surfaces & Menus | `--lg-surface-bg: rgba(16,18,28,0.54)`, `--lg-surface-bg-strong: rgba(16,18,28,0.78)`, `--menu-surface: rgba(20,21,25,0.96)`, `--lg-blur: 18px`, menus `blur(22px) saturate(190%)`, menu radius `22px` (`.facet-popover`/`.ytdlg-panel` mobile sheets `22px 22px 0 0`), picker `border-radius: 20px` | `liquid-glass.css`, `tokens.css`, `pages.css`, `poster-card.css` |
| Player Ambient Light | Desktop `inset: -44px`, `blur(42px)`, opacity `0.65`; Mobile `<=767px` `inset: -14px`, `border-radius: 0`, opacity `0.24`, `blur(28px)`, fade `var(--ambient-fade, 497ms)` | `glassplayer.css` |
| Motion & Easing Curves | `--ease-spring: cubic-bezier(0.34, 1.56, 0.64, 1)`, `--ease-out-expo: cubic-bezier(0.16, 1, 0.3, 1)`, `--lg-spring-curve: cubic-bezier(0.22, 1.28, 0.36, 1)`; Hero slide `700ms cubic-bezier(0.25, 0.1, 0.25, 1)`; Card image hover `380ms cubic-bezier(0.16, 1, 0.3, 1)`; Menu pour `260ms`, fold `180ms`, item glide `200ms` (`16ms` stagger); Sheet slide `220ms–240ms --ease-out-expo` | `tokens.css`, `home.css`, `poster-card.css`, `liquid-glass.css`, `pages.css` |

---

## PART 2: COMPARISON (Website Mobile vs App Mobile)

**Rating Legend:**
- **A** = Can match cleanly and almost identically in Jetpack Compose.
- **B** = Can match closely; real visual/platform gap explained.
- **C** = Not practical on native Android / Compose; reason explained.

| Area / Screen | Website (Mobile `<=767px` / `390x844` CSS) | App (Mobile in `APK_AUDIT.md`) | Difference & Classification |
| --- | --- | --- | --- |
| **Typography & Theme** | `Geist Variable` font (`100..900`); Graphite `#100E11` + 3-stop wash `#231E2C->#141118`; real CSS `backdrop-filter: blur(18px..22px) saturate(185%)`; 8 selectable themes | System `FontFamily.Default` (Roboto); `#100E11` + `#231E2C->#141118`; gradient alpha glass (real AGSL blur removed earlier for performance) | **A** for bundling `Geist` `.ttf`/variable font into `res/font/` (`Type.kt`). **B** for real backdrop blur (`minSdk 23`: API 31+ could blur selectively, API 23–30 cannot blur underlying dynamic views natively without CPU/RenderScript lag, and static translucent glass avoids scroll stutter). |
| **Top Bar (`SiteHeader` / `TopSiteBar`)** | Scroll-hides cleanly; compact `54px` full-width header (`BrandMark`, Bell with unread red dot, `MoreVertical` `⋮` drawer/menu with Language/Font/Settings/Random, Sign-in/Avatar) | Floating translucent `TopSiteBar` (no `⋮` overflow menu, no scroll-to-hide, no inline Random/Font/Language switcher) | **A** — Adding scroll-to-hide / pinned chrome styling and matching the compact `54.dp` height + Bell + `⋮` overflow menu + Avatar/Sign-In actions maps cleanly in Compose. |
| **Bottom Navigation (`MobileTabBar` / `FloatingBottomNav`)** | 5 tabs: `Home`, `Browse`, **`Latest`**, `Search` (opens overlay), `Library` (count badge); pill `92vw` max `440px`, `60px` tall | 5 tabs: `Home`, `Browse`, **`Schedule`**, `Search` (route), `Library` (no `Latest` route; `Schedule` intentionally replaced `Latest` in prior request) | **B** — Pill proportions, active white highlight (`rgba(255,255,255,0.22)`), and `Library` saved-count badge are **A**; keeping `Schedule` vs reverting to `Latest` is a product decision (app already has orphaned `LatestScreen.kt` on disk), and keeping `Search` as a NavHost destination vs modal overlay behaves equivalently on mobile. |
| **Home Screen & Hero** | Full-bleed hero `clamp(500px,70svh,580px)`, 2-line syn, 3 action btns (`38..42px`) + bottom-right `< >`; rails order includes `Most anticipated`, `Newest Comments`, `Latest Episodes` landscape grid, `UpcomingCarousel`; cards show transparent `clearlogo` on posters! | `Top10Carousel` `520.dp`, frosted glass buttons; rails have `Continue Watching`, `Top Weekly Animes/Movies`, `Top [Genre]`, `New Animes/Movies/OVAs`, `Latest Episodes`, `UpcomingHeroCarousel`, `Popular All Time`; `AnimeCard` always renders plain text title (no `clearlogo` on grid/rail cards) | **A** for card `clearlogo` overlay (reusing `TitleLogoResolver` already built), `Most anticipated` shelf/badges, hero button proportions & `38.dp` nav circles, and `14.dp` mobile horizontal padding. **C** for interactive community `Newest Comments` feed until a mobile Comments repository/API client + moderation UI is wired (heavy scope outside current app data layer). |
| **Browse Screen** | Single horizontally scrollable `.browse-filters` chip row on mobile (`200px` search pill + glass pills opening bottom sheet `.facet-popover` on mobile `<=767px`) | Vertical stacked search bar + wrapped dropdown pills opening inline `DropdownMenu`s; `Load More` button instead of page stepper | **A** — Changing mobile dropdowns/selectors to modal bottom sheets (`ModalBottomSheet` / bottom glass sheet) + single horizontal scrollable filter strip matches web mobile directly. |
| **Schedule Screen** | Day pills (`MON..SUN` + date + ep badge), inline day search bar + Format & Status pill chips (`ALL`, `TV`, `MOVIE`, `ONA_OVA`, `SPECIAL`) | Day pills only (`MON..SUN` + ep count); **no** day search input, **no** Format or Status filter pills | **A** — Adding local day search + Format/Status filter pills inside the mobile Schedule view is straightforward. |
| **Search Experience** | Modal portal with `Titles` vs `Describe` tabs, **Voice Search** (`Mic`), Recent Searches history pills, 2-col grid | Route screen with debounced search + **Trending Searches** pills; **no** Voice Search, **no** Recent Searches persistence, **no** Describe mode | **A** for Recent Searches (`DataStore`/`SharedPrefs`) and Android `RecognizerIntent` speech-to-text button (`Mic`). **B** for `Describe` AI/semantic search (depends on backend/semantic endpoint availability, **not verified** in `APK_AUDIT`). |
| **Library Screen** | 11 tabs: 5 statuses + `Recent`, **`Folders`** (create/manage custom folders), `Liked`, `History`, **`Watch Time`** summary, **`Import/Export`** (JSON/MAL/AniList) | 8 tabs: 5 statuses + `Recently Watched`, `Liked`, `History`; **no** `Folders`, **no** `Watch Time` tab, **no** `Import/Export` | **A** for adding custom **Folders** inside `+` picker and Library (`api/auth/library-folders` exists on backend) and Watch Time stats. **B** for JSON/MAL/AniList file Import/Export (requires Android SAF `OpenDocument` / `CreateDocument` file picker + parser). |
| **Anime Details Screen** | Mobile centered poster (`140..175px`), logo, `Watch now` + `+ Watchlist` + **`Bell` episode notify toggle**, 2-col `.detail-sidebar-meta` glass box (`Status/Studio/Season/Source/Duration/Country`), tabs (`Episodes`, `Related`, `Similar`, `Comments`, `Downloads`), rich ep toolbar (List/Grid, spoiler eye toggle, `Hide filler`, `Skip filler`, 100-ep chunks, upcoming ep card) | Mobile centered hero + `Watch now` + Watchlist dropdown + `Heart` like; **no** `Related` or `Similar` tabs, **no** `Bell` episode alert toggle, **no** `Hide spoiler thumbs` toggle, **no** 2-col metadata grid box, missing `100-ep` chunk filter tabs | **A** for `Related` & `Similar` tabs (already present in AniList `MEDIA_DETAILS` or small query addition), 2-column metadata grid card, `Spoiler thumbnails` toggle, `Hide filler` + `Skip filler` pills, and `100-ep` chunks. **B** for `Bell` notification subscription (`apiClient` endpoint parity needs backend verification) & `Comments`. |
| **Watch / Player Screen** | **Manual Video Quality Picker** (`Auto` + HLS heights/bitrates in quick dock & Settings -> `Quality` tab); bottom mobile sheets for Audio/Subtitles/Full Settings; **Landscape/Portrait** top-left Anime Title Logo + top-right `7ANIME` mark inside overlay; `Server 1/2/3` + `Active` dot pill + `Episode summary` + `WatchAnimeMeta` + `WatchPlaylistPanel` (`Arc`/`Season`/`100-ep chunk`/spoiler eye) + `Related` + `Comments`; Mobile Ambient Light subtle (`inset -14px`, `0.24` opacity) | **No Quality/Resolution Picker** (`C.TRACK_TYPE_VIDEO` missing); `PlayerSettingsDialog` centered popup instead of bottom sheet; portrait hides anime logo inside player; `PreferredServer`/`Audio` in `SecureAuthStorage` unused; `Ambient` always enabled unless toggled | **A** for exposing `C.TRACK_TYPE_VIDEO` manual resolution picker (`Auto` + `1080p`/`720p`/`480p`/`360p`), wiring saved server/audio defaults, using bottom sheet dialogs on mobile, matching soft mobile Ambient opacity (`~0.24`), and adding `WatchAnimeMeta` + episode `Arc/Season/Spoiler` filters. **B** for `7ANIME` corner watermark + `Keyboard Shortcuts` help tab (desktop-oriented) & live `youtube-ambientlight` blur spread matching exact CSS Gaussian blur on API < 31. |
| **Profile & Stats** | Banner (`BannerEffectRenderer`) + overlapping Avatar (`AvatarDecorationRenderer`), bio, edit profile / style modals, **XP bar (`Level`, `XP / 75`, `Xh watched`, `4 badges`)** from `/api/auth/me` + `computeWatchTimeMinutes(library)`, and **Recent Watchlist** anime poster grid | Cronicle-style close `X` + `Account` menu + overlapping avatar + 2-col (`Watching` / `Total Saved`) cards + `About` + `Personal stats` dialog + `Playback Preferences` toggles. App's `ProfileViewModel` & `ProfileRepository` (with `level`/`xp`) exist on disk but are **unused**! | **A** — Rewiring `ProfileScreen` (mobile) to consume `ProfileViewModel` + `/api/auth/me` (`level`, `xp`, `isVip`, computed `watchTimeMinutes`), keeping `Playback Preferences` (mobile convenience), and adding `Recent Watchlist` cards. (**B** for custom animated SVG `BannerEffectRenderer` / `AvatarDecorationRenderer` parity & avatar/banner file upload). |
| **Auth Dialog** | Responsive bottom sheet on mobile (`border-radius: 22px 22px 0 0`), Google + Discord + Email login/register/reset/update password | Centered translucent card (`AuthDialog`); supports Google/Discord/Email/OTP/Reset (+ TV QR block) | **A** — Render `AuthDialog` as a bottom-anchored `22.dp` top-corner sheet on mobile (`!isTv`), leaving TV centered + QR untouched. |

### 1.6 Feature Parity Summary (One Side Only)
- **Website Only (Missing in App):**
  1. **Manual Video Quality / Resolution Selector** (`Auto` + HLS resolution levels in `QualityController` & `PlayerSettingsPanel`).
  2. **Profile Level / XP Progress Bar, Watch Time Hours (`computeWatchTimeMinutes`), VIP badge, Profile Style / Decorations, Edit Profile, and Recent Watchlist Grid.**
  3. **Custom Library Folders** (inside `+` picker and Library tab) + `Watch Time` + JSON/MAL/AniList **Import/Export** tabs.
  4. **Details Screen:** `Related` & `Similar` tabs, `Bell` episode alert subscription button, `Spoiler Thumbnail` toggle, `2-col Studio/Source/Duration Metadata Card`, `Upcoming Next Episode` status card.
  5. **Player:** Bottom-sheet quick menus on mobile, `Playback Speed` persistence, `Arc` / `Season` / `Spoiler Thumb` / `Skip Filler` controls in playlist panel.
  6. **Search:** Voice Search (`Mic`), Recent Searches persistence, `Describe` tab.
  7. **Community & Social:** `Watch Together` rooms, `Leaderboard`, `Newest Comments` & episode comments, `SiteHeader` font/theme/language pickers, `Latest` tab (orphaned in app).
- **App Only (Missing or Different on Website Mobile):**
  1. **`Schedule` as a Bottom Nav Tab** (replacing `Latest`).
  2. **Native `Schedule` TV Grid & Android System Voice Search / Deep Links (`sevenanime://auth/callback`).**
  3. **Profile `Playback Preferences` inline switches** (`Auto-Skip OP/ED`, `Ambient Light`, `Autoplay Next` directly inside `ProfileScreen` instead of `SettingsPage`).
  4. **Chronicle-style `Personal stats` breakdown dialog** (`Watching / Completed / Plan to Watch / Liked / History`).

---

## PART 3: TV-SAFE ALIGNMENT PLAN

**Core Principle:** Never alter TV composables, TV sizes, `TvFocusModifiers.kt` focus semantics, or `onPreviewKeyEvent` remote handlers. For every shared screen/component below, keep the TV implementation **100% isolated** via either an explicit `if (isTv) { ... } else { /* New Mobile Composable */ }` branch at the screen root or a dedicated `*Mobile(...)` sibling composable so the TV code path literally never executes mobile code and stays diff-clean.

### Ordered Implementation Steps (Smallest Risk First)

#### Step 1 — Theme Font, Mobile Tokens & Non-Shared Helpers (Lowest Risk)
- **Goal:** Match exact website typography (`Geist`), mobile horizontal padding (`14.dp`), and bottom-sheet dialog shape without altering TV typography or glass tokens.
- **Files to Change:**
  - `app/src/main/res/font/` *(new)*: Add `geist_regular.ttf`, `geist_medium.ttf`, `geist_semibold.ttf`, `geist_bold.ttf` (copied/converted from `E:\7ANIME_NEW` `Geist Variable` / `woff2` -> TTF/OTF).
  - `ui/theme/Type.kt`: Provide `SevenAnimeMobileTypography` using `GeistFontFamily` alongside existing `SevenAnimeTypography` (`Theme.kt` applies `SevenAnimeMobileTypography` only when `!isTv`, keeping TV font metrics unchanged).
  - `ui/components/glass/SevenAnimeGlass.kt`: Add a mobile-only bottom sheet container composable `SevenAnimeMobileBottomSheet(...)` (`22.dp` top corners, grabber pill `36x4.dp`, dark `#14161D` scrim). **Do NOT modify `SevenAnimeGlassButton`, `SevenAnimeGlassPill`, `SevenAnimeGlassIconButton`, `SevenAnimeGlassSwitch`, or `SevenAnimeGlassDropdownMenu`** (all shared with TV).

#### Step 2 — Mobile Shell, Top Header & Floating Bottom Nav
- **Goal:** Match `.sitebar` (`54.dp`, scroll-auto-hide behavior optional/clean, `⋮` More overflow menu with Language/Random/Profile shortcuts, Bell badge) and `.mobile-tabbar` proportions (`92%` / `max 440.dp`, `60.dp` height, active `22%` white pill, `Library` saved-count badge).
- **Files to Change & TV Preservation:**
  - `ui/components/TopSiteBar.kt` *(Mobile-only UI — `AppNavigation` only renders it when `!isTv && showChrome`, so TV is 100% untouched)*: Match `54.dp` bar height, `1.dp` bottom divider, Bell dot indicator, and `⋮` More sheet with Random Anime + Settings/Preferences shortcut.
  - `ui/components/FloatingBottomNav.kt` *(Shared file — hosts BOTH `FloatingBottomNav` and `TvNavigationRail`)*: **Do NOT touch `TvNavigationRail`, `TvRailItem`, or `BottomNavDestination` enum entries used by TV.** Only update `FloatingBottomNav(...)` (which is only called when `!isTv`) to match `.mobile-tabbar` height (`60.dp`), `min(92vw, 440.dp)`, `22%` white active capsule, and optional Library count badge. *(Clarify with user before coding whether `Latest` stays replaced by `Schedule` as previously requested, or whether `Latest` should return to slot 3.)*
  - `navigation/AppNavigation.kt` *(Shared file)*: Keep `if (isTv && showChrome)` block untouched. Only update `!isTv` `AuthDialog` / mobile chrome spacing (`54.dp + statusBarsPadding()`).

#### Step 3 — Cards, Search History & Auth Bottom Sheet (Mobile-Only)
- **Goal:** Show `clearlogo` on mobile `AnimeCard` posters (`cov-clearlogo`), persist Recent Searches + add Android Voice Search mic, and present `AuthDialog` as a mobile bottom sheet.
- **Files to Change & TV Preservation:**
  - `ui/components/AnimeCard.kt` *(Shared)*: Pass `showClearLogoOnCard: Boolean = !isTv` (default or `rememberIsTvDevice()` guard). On **TV (`isTv == true`)**, render the exact existing `AnimeCard` layout and focus box unchanged; on **Mobile (`!isTv`)**, apply `16.dp`/`18.dp` poster corners (`poster-card.css`), `clearlogo` rendering at bottom fade via `TitleLogoResolver`, and `+` button alignment.
  - `ui/auth/AuthDialog.kt` *(Shared)*: Wrap root layout with `if (isTv) { /* existing centered AuthDialog + QR card untouched */ } else { AuthMobileBottomSheet(...) }` (`22.dp` top-rounded sheet on mobile matching `Dialogs.tsx`).
  - `ui/search/SearchScreen.kt` & `SearchViewModel.kt` *(Shared)*: Add recent searches persistence in `SearchViewModel` + `SpeechRecognizer`/`RecognizerIntent` launcher inside an `if (!isTv)` branch (`SearchMobileContent` vs untouched `SearchTvContent`).

#### Step 4 — Home, Browse & Schedule Mobile Parity
- **Goal:** Align Home hero mobile sizing/gaps (`14.dp` pad, `38.dp` action buttons & nav arrows), Browse mobile bottom-sheet facet pickers + horizontal scrollable chip strip, and Schedule mobile day-search + Format/Status pills.
- **Files to Change & TV Preservation:**
  - `ui/components/Top10Carousel.kt` *(Shared)*: Keep the `if (isTv)` branch (`468.dp` banner, left scrim, D-Pad focus pause) **100% untouched**. Refine only the `else` (mobile) branch (`clamp`-equivalent height, logo size, 2-line synopsis, `38.dp` icon buttons, bottom-right `<` `>` arrows).
  - `ui/home/HomeScreen.kt` *(Shared)*: Keep `isTv` overscan & rail cards intact; inside `!isTv`, apply `14.dp` section padding, `22.dp` vertical spacing, and `Most anticipated` shelf/badges (`HomeViewModel.kt` data additive only).
  - `ui/browse/BrowseScreen.kt` *(Shared)*: Split top level into `if (isTv) BrowseTvContent(...) else BrowseMobileContent(...)`; `BrowseMobileContent` uses a single horizontally scrollable filter chip bar + `SevenAnimeMobileBottomSheet` for Sort/Genre/Format/Year/Season pickers instead of `DropdownMenu`.
  - `ui/schedule/ScheduleScreen.kt` *(Shared)*: Keep `ScheduleTvGrid` untouched; inside `!isTv` (`ScheduleMobileContent`), add inline day search input + Format (`ALL`, `TV`, `MOVIE`, `ONA_OVA`, `SPECIAL`) & Status pills (`ALL`, `UPCOMING`, `RELEASED`).

#### Step 5 — Library, Profile Stats & Anime Details Parity
- **Goal:** Rewire mobile `ProfileScreen` to show real Level/XP & Watch Time stats + Recent Watchlist grid (using existing `ProfileViewModel` / `ProfileRepository` + `/api/auth/me` + `computeWatchTimeMinutes` logic), add `Watch Time` & `Folders` (phase 2 if backend routes verified) to `Library`, and enrich mobile `AnimeDetailsScreen` (`Related` & `Similar` tabs, 2-column metadata grid box, `Spoiler` thumb toggle, `100-ep` chunks).
- **Files to Change & TV Preservation:**
  - `ui/profile/ProfileScreen.kt` *(Shared)*: Keep TV `widthIn(max = 900.dp)` branch untouched (`if (isTv) ProfileTvContent(...) else ProfileMobileContent(...)`). Update `ProfileViewModel.kt` & `ProfileRepository.kt` to compute `watchTimeMinutes` using the same formula as `libraryStore.ts` (`max(sum(history.positionSec/60), sum(progress*24))`) and expose `level`/`xp`/`recentWatchlist` into `ProfileMobileContent`.
  - `ui/details/AnimeDetailsScreen.kt` & `AnimeDetailsViewModel.kt` *(Shared)*: Keep TV horizontal split hero & focusable `DetailChip`s untouched; extract `AnimeDetailsMobileContent(...)` for `!isTv` with 2-col metadata grid, `Related`/`Similar` tabs, `100-ep` range pills, and `Hide Spoiler Thumbs` toggle.
  - `ui/library/LibraryScreen.kt` *(Shared)*: Guard `LibraryTvContent` vs `LibraryMobileContent` (`isTv`); add `Watch Time` summary card/tab and saved folders view (if verified against backend).

#### Step 6 — Player Quality Selector, Ambient Tuning & Mobile Watch Page
- **Goal:** Expose manual HLS **Video Quality Selection** (`Auto` + `1080p`/`720p`/`480p`/`360p` via ExoPlayer `TrackSelectionOverride` on `C.TRACK_TYPE_VIDEO`), restore `SecureAuthStorage` preferred server/audio defaults, calibrate mobile Ambient Light (`~0.24` alpha matching `glassplayer.css`), and convert mobile player menus (Audio, Subtitles, Quality, Speed, Settings) to bottom sheets + add `WatchAnimeMeta` & `Arc`/`Season` filters on the mobile Watch page.
- **Files to Change & TV Preservation:**
  - `ui/player/PlayerViewModel.kt` & `ui/player/PlayerScreen.kt` *(High-Risk Shared)*:
    - **Critical TV Guard:** Keep **all** of `onPreviewKeyEvent`, `TvFullscreenEpisodesDrawer`, `isTv` fullscreen top toolbar, `AmbientLightGlowLayer` TV `18.dp/12.dp` bezel, and TV Settings/Tracks dialogs untouched (`if (isTv)`).
    - **Shared Safe Upgrade (beneficial + opt-in):** Collect `C.TRACK_TYPE_VIDEO` format groups (`height`, `bitrate`) in `onTracksChanged` inside `PlayerScreen.kt` -> expose quality state cleanly, rendering a **Quality tab / pill** inside Mobile's new `PlayerMobileBottomSheet` (`!isTv`), without altering TV player overlay buttons or focus order unless explicitly requested for TV later.
    - **Mobile Watch Page (`if (!isTv && !isFullscreen)` only):** Apply exact `watch-server-bar` active dot pill, episode summary expand toggle, `WatchAnimeMeta` card, and `WatchPlaylistPanel` `Arc`/`Season`/`Spoiler` filters cleanly below the `16:9` `videoStage`.

---

**Next Step:** Waiting for your review and approval of this audit and TV-safe plan before making any code edits in `D:\7anime`.
