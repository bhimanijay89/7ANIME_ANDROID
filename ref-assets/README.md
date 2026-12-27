# 7Anime Mobile Web Reference Screenshots

- **Source URL:** `https://www.7anime.qd.je`
- **Viewport:** `412x924` (DPR `2`, mobile touch emulation)
- **Captured:** `2026-12-25`

## Files
1. `01-home-top.png` — Home hero spotlight banner, translucent top bar, `Top Weekly Animes` start, and floating bottom tabbar.
2. `02-home-scroll.png` — Home scrolled carousels (`Top Weekly Movies`, `Top [Genre] Animes`, card spacing, bottom tabbar).
3. `03-browse.png` — Browse page header, search/filter pills, and 2-column `2:3` poster grid.
4. `04-schedule.png` — Weekly Airing Schedule page with day selector cards, filters, and episode rows.
5. `05-search.png` — Search overlay with query `"One Piece"` and 2-column matching results.
6. `06-library.png` — My Lists / Library page (logged-out sign-in prompt state + status tabs).
7. `07-details.png` — Anime Details page (`/anime/125428`) showing mobile centered poster, title logo, metadata pills, synopsis, actions, and Episodes tab/toolbar.
8. `08-watch-player.png` — Watch / Player page (`/watch/125428/1`) showing 16:9 player stage, 3-server selector pills, active server status pill, episode summary, and anime meta card.

> Note: `06-library.png` reflects the logged-out state because no user credentials were stored in headless Chromium. Note also that `TopSiteBar` in the Android app omits the top-right `...` / Schedule icon and replaces `Latest` with `Schedule` in the 5-tab navigation bar as specified.

---

## Step A — Complete Mobile Reference Captures (`390 x 844`, 2026-12-27)

- **Source URL:** `https://www.7anime.qd.je`
- **Viewport:** `390 x 844`, DPR `2`, mobile touch emulation (`Chrome` / Playwright)
- **Privacy:** User email addresses masked in all signed-in captures.

| File | Page | Button / State | Observed Behaviour |
| --- | --- | --- | --- |
| `web_home_loading.png` | `/` | Initial load | Skeleton placeholders for Hero and sections under floating translucent top bar |
| `web_home_hero.png` | `/` | Hero default | Full-bleed spotlight banner, stylized logo, metadata pills, `Play` / `+` / `i`, `<` `>`, bottom floating tab bar |
| `web_home_scrolled.png` | `/` | Scroll down | Horizontal `2:3` poster carousels (`Top Weekly Animes`, `Top Weekly Movies`) with top-right `+` glass pills |
| `web_home_bell_open.png` | `/` | Top bar Bell button | Opens Notifications glass popover below header |
| `web_home_more_menu.png` | `/` | Top bar `⋮` button | Opens More glass menu showing `Font style` row (`T` icon, current font label, `>`) |
| `web_home_font_submenu.png` | `/` | `Font style` row in `⋮` menu | Slides into `< Font Style` submenu with 5 single-line font options and sky-blue check on active default |
| `web_home_font_mono_selected.png` | `/` | `JetBrains Mono` in Font Style | Keeps menu open, updates typography live app-wide, moves sky-blue check, shows bottom `"Font changed to JetBrains Mono"` pill toast |
| `web_auth_signin_from_plus.png` | `/` | Card `+` while signed out | Opens Auth bottom sheet (`Sign in` with Google, Discord, Email/Password, Forgot password, Create one) |
| `web_auth_forgot.png` | `/` | `Forgot password?` in Auth | Switches sheet to Reset Password view |
| `web_home_signed_in.png` | `/` | Signed-in `/` | Header `Sign in` becomes circular user avatar; `Continue Watching` row appears automatically |
| `web_header_avatar_menu.png` | `/` | Top bar Avatar button | Opens signed-in profile popover with XP bar, Library/History tiles, Profile, Sign out |
| `web_card_plus_open.png` | `/` | Card `+` while signed in | Opens `.library-status-picker` anchored near card `+`: `Choose category`, 5 statuses with icons, initial purple dot on `Watching`, royal blue `#0A6CFF` Save pill + detached circle droplet, folders, `Create folder` |
| `web_card_plus_staged.png` | `/` | `Plan to Watch` row in picker | Stays open, highlights `Plan to Watch` with dark `#222228` rounded box + purple dot, updates pill to `Save to Plan to Watch` |
| `web_card_plus_create_folder_input.png` | `/` | `Create folder` in picker | Expands inline into `Folder name...` dark field + white `Add` button |
| `web_card_plus_folder_checked.png` | `/` | Folder row (`All-Time Favorites`) | Toggles checkmark immediately on folder row without closing picker |
| `web_card_plus_saved_open.png` | `/library` | Saved card status trigger (`Watching v`) | Shows 5 statuses with checkmark on active `Watching` and red `Remove from list` trash row below divider |
| `web_browse_default.png` | `/anime` | Default Browse | Header (`Browse anime`), search input, `Trending v`, `Genres`, 2-col `2:3` poster grid |
| `web_browse_sort_open.png` | `/anime` | `Trending v` pill | Opens frosted Sort glass dropdown with checkmark on selected item |
| `web_browse_genre_open.png` | `/anime` | `Genres` pill | Opens scrollable Genre dropdown |
| `web_browse_filtered_action.png` | `/anime` | Select `Action` genre | Updates Browse grid with Action-filtered anime cards |
| `web_latest_all.png` | `/latest` | Default Latest *(excluded on mobile Android nav)* | Website `/latest` grid reference |
| `web_schedule_default.png` | `/schedule` | Default Schedule | Day selector pills (`Mon`..`Sun`) and airing schedule list |
| `web_schedule_tv_filter.png` | `/schedule` | `TV` filter on Schedule | Filters airing schedule rows to TV releases |
| `web_search_idle.png` | `/search` | Default Search | Search bar + suggestions / empty prompt |
| `web_search_describe.png` | `/search` | Describe-scene toggle/input | Search input state |
| `web_search_loading.png` | `/search` | Query submitted | Loading skeletons during search |
| `web_search_results.png` | `/search` | Query `"One Piece"` | 2-column matching anime poster grid |
| `web_library_guest.png` | `/library` | Signed-out `/library` | Empty / sign-in CTA prompt |
| `web_library_signed_in_watching.png` | `/library` | Signed-in `/library` (`Watching`) | Status filter chips with counts + saved cards with frosted `✓ Watching` top-right pill |
| `web_library_folders_tab.png` | `/library` | `Folders` tab | Custom folders list (`All-Time Favorites`, etc.) |
| `web_library_history_tab.png` | `/library` | `History` tab | Timestamped watch history rows |
| `web_library_liked_tab.png` | `/library` | `Liked` tab | Liked anime cards with frosted top-right status badge (`✓ Watching`, `✓ Planned`, `✓ Completed`) |
| `web_profile_guest.png` | `/profile` | Signed-out `/profile` | Guest sign-in CTA |
| `web_profile_signed_in.png` | `/profile` | Signed-in `/profile` | Banner + overlapping avatar, username, XP bar, watch hours, badges, Recent Watchlist |
| `web_details_hero.png` | `/anime/:id` | Details top | Mobile centered poster, title logo, metadata badges, 2-line synopsis + `More`, `Watch now` / `+` / bell / share / heart |
| `web_details_synopsis_more.png` | `/anime/:id` | `More` synopsis button | Expands full anime description |
| `web_details_episodes_list.png` | `/anime/:id` | Episodes List view | Search episodes, sort dropdown, `List | Grid` segmented toggle, filler/sub/dub filters |
| `web_details_episodes_grid.png` | `/anime/:id` | `Grid` toggle | Compact numbered episode grid view |
| `web_watch_portrait.png` | `/watch/:id/:ep` | Portrait player | 16:9 stage with server pills (`Server 1..3`), active server pill, episode header, anime meta card |
| `web_watch_controls_open.png` | `/watch/:id/:ep` | Player stage tapped | Shows top title logo, metadata line, episode title, connecting/controls pill |
| `web_watch_server2.png` | `/watch/:id/:ep` | `Server 2 Hindi / Multi` | Switches active server highlight pill to Server 2 |

