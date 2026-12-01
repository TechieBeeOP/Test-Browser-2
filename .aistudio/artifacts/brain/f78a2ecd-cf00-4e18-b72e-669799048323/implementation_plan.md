# Bee Surf: Liquid Glass Customization, Bookmarks, Dynamic Extensions & App Settings

This plan completes Bee Surf's customization, browsing, and productivity suite with true smoky iOS 26 Liquid Glass calibration, a full folder-based Bookmarks Manager, real 1280px Desktop View rendering, a dynamic interactive Extensions Popover supporting both built-in and user-installed add-ons, a categorized Iconly/Solar Settings dashboard, and toggleable iOS-style Home widgets.

---

### User Review & Critical Decisions

> [!IMPORTANT]
> All four clarifying choices from your review are locked in below and take precedence across the design and implementation. Please review and approve to begin building.

- **Confirmed Decision 1 — Dark Mode Liquid Glass Calibration**: Dark Mode surfaces will be recalibrated to true smoky iOS glass at **22–28% translucency** with crisp silver-white crystal specular rim borders (instead of heavy dark fills), while exposing live **Glass Translucency (0–100%)** and **Blur Intensity (0–30dp)** sliders with a **Live Blur Preview** card.
- **Confirmed Decision 2 — Bookmarks Manager & Dual Save Access**: Bookmarks will support **folders, live search filtering, an edit sheet, and one-tap Pin to Home Speed Dial**. Both the **top address bar star button (`☆` / `★`)** (with toast + "Pin to Home Speed Dial") and the **dedicated "Save" button** in the Browser Menu bottom utility row (next to History and Share) will be preserved.
- **Confirmed Decision 3 — Dynamic Floating Extensions Popover**: Tapping **Extensions** opens a floating Liquid Glass popover listing **every installed extension dynamically**—covering the 4 built-in add-ons (MetaMask, AdGuard Shield, Dark Reader, Tampermonkey) **plus any extension added from the Chrome Web Store or imported manually**. Tapping any extension opens its own interactive popup window inside the floating glass sheet, with a **Manage Extensions** button at the bottom.
- **Confirmed Decision 4 — Weather Widget & Downloads Path**: The new iOS-style **Weather widget** uses a compact card with **manual city selection** (no GPS permission required). **Downloads Settings** supports both the native **Android folder picker (SAF)** and quick **preset Downloads subfolders** (`Downloads/BeeSurf`, `Downloads/Videos`, `Downloads/Documents`).

---

### 1. Overview & Core Concept

- **What It Does**: Transforms Bee Surf into a deeply customizable personal Android browser where every glass surface, start-page module, bookmark folder, desktop viewport, AI launchpad shortcut, and Chromium-style extension popup is controllable in real time and persisted locally via DataStore/Room (with optional Firebase Cloud Sync).
- **Target Audience / Persona**: Power mobile users and Web3/AI enthusiasts (`TechieBeeOP`) who want desktop-grade browsing (`chromewebstore.google.com`, dApps), instant access to Gemini AI & Meta Muse AI, and refined iOS 26 Liquid Glass ergonomics on Android.
- **Key Value**: Eliminates friction between mobile convenience and desktop power—bookmarking, toggling true 1280px desktop layout, running interactive extension popups, and stripping the Home Screen down to pure wallpaper all happen within one or two fluid taps.

---

### 2. User Experience & Visual Design

#### Key User Flows
1. **One-Tap Bookmarking & Folder Organization**:
   - While browsing, tap the `☆` star inside the right edge of the frosted top address bar (or tap **Save** in the Browser Menu utility row). The star illuminates (`★`) and displays a floating toast with a **"Pin to Home Speed Dial"** action.
   - Open **Bookmarks** from the Browser Menu to filter by folder chips (*All*, *Speed Dial*, *Favorites*, *Work*, *Crypto*, or custom folders), search by title/URL, edit details, toggle Speed Dial pinning, or launch any saved site.
2. **True Desktop View Mode**:
   - Tap the active **Desktop View / Mobile View** toggle inside the Browser Menu (or Security/Privacy Settings).
   - Bee Surf immediately reloads the active WebView using a Desktop Chrome User-Agent and injects a `1280px` desktop viewport scaling bridge so desktop web apps and `chromewebstore.google.com` render full desktop controls (*"Add to Chrome"*).
3. **2×3 Quick Actions & Dynamic Extensions Popover**:
   - Tap the glowing Center Action Orb to reveal a crisp **2-row × 3-column** frosted grid:
     - *Top Row*: **New Tab**, **Video Grabber**, **Extensions**
     - *Bottom Row*: **Gemini AI** (`https://gemini.google.com`), **Muse AI** (`https://ai.meta.com/muse`), **Browser Menu**
   - Tapping **Extensions** opens a **floating Liquid Glass Popover** listing all installed extensions. Tapping any extension opens its live interactive popup directly inside the floating glass frame:
     - *MetaMask*: Unlock/Lock vault toggle, network switcher (Ethereum, BNB, Polygon, Arbitrum, Solana), active account address, connected dApp approvals.
     - *AdGuard Shield*: Live blocked counter, shield toggle, current-site protection status, cosmetic/strict filter mode.
     - *Dark Reader*: Live enable switch + brightness & contrast sliders that re-inject CSS in real time on the active tab.
     - *Tampermonkey*: Quick script enable toggle, one-tap "Run on Active Tab", and inline script viewer/editor.
     - *User-Installed / Chrome Web Store / Imported Extensions*: Dynamic sandboxed popup view displaying the extension's custom interactive HTML/JS UI (or generated manifest action controls, permissions, active-tab script runner, and toggle switch).
   - Tapping **Manage Extensions** at the bottom opens the full Extensions Manager, which includes a **Chrome Web Store** launcher (auto-opening in Desktop View with one-tap *"Add to Bee Surf"* detection) and a **Manual Extension Import** wizard (import `.zip`/`.crx` manifest/script metadata or custom popup/content-script package).
4. **Categorized App Settings & Live Glass Calibration**:
   - Opening Settings presents 7 clean categories with two-tone pastel **Iconly / Solar Icons** rounded-square badges: *Profile & Account Sync*, *Start Page & Appearance*, *Web3 Wallet & Crypto*, *Extensions*, *Security & Ad Blocker*, *Downloads & Video Grabber*, and *About & Version* (*"Developed by TechieBeeOP"* + Check Updates).
   - Inside *Start Page & Appearance*, users adjust **Theme Mode** (*Auto System / Day / Night*), **Glass Translucency (0–100%)**, and **Blur Intensity (0–30dp)** while watching a **Live Blur Preview** card show Light milky-white crystal glass and Dark smoky translucent glass side-by-side.
5. **Home Customize Dashboard & iOS 26 Glass Widgets**:
   - The Home Screen gains sleek iOS 26-style frosted **Clock**, **Calendar**, and **Compact Weather** (with tap-to-change city picker) widgets, plus a dedicated **Privacy & Cloud Sync Status** card.
   - Tapping **Edit Home & Layout** (from Home or Settings) opens individual toggles for *Clock/Calendar/Weather Widgets*, *Speed Dial*, *Crypto & Market Cards*, *Privacy & Cloud Sync Card*, and *Recent History*. Disabling modules smoothly collapses the grid via spring animations to reveal a pure edge-to-edge wallpaper canvas with only the greeting, Google search pill, and bottom floating bar.

#### Visual Identity & Theme
- **Aesthetic Direction**: Refined Apple iOS 26 Liquid Glass paired with soft two-tone pastel Iconly / Solar Icons.
- **Color Palette & Mood**:
  - *Dark Mode (Recalibrated)*: Smoky translucent obsidian glass at **22–28% alpha** over vivid backdrops, framed by crisp silver-white diagonal specular rim highlights (`1.dp`) and pure white legibility tokens.
  - *Light Mode*: Milky-white crystal frosted glass (~70% luminance sheen) with deep slate ink typography and crisp white top-edge highlights.
  - *Adaptive System Sync*: Supports `SYSTEM` (follows OS dark/light), `DAY`, and `NIGHT` modes, dynamically synchronizing transparent edge-to-edge status and navigation bar icon contrast.
- **Typography & Hierarchy**: `Plus Jakarta Sans` for crisp greetings and widget readouts, `Inter` for clean UI labels and settings rows, and `JetBrains Mono` for URLs, clock readouts, market tickers, and wallet addresses.
- **Motion & Feedback**: Consistent iOS 26 spring physics (`dampingRatio = 0.72f, stiffness = 380f`) for widget collapse/expand, popover transitions, and theme/glass recalibrations, paired with non-blocking glass snackbars and clear empty states.

---

### 3. Key Product Decisions & Trade-Offs

- **Decision 1 — True Desktop Viewport + User-Agent Injection**:
  - *Chosen Approach*: Combine a modern Desktop Chrome User-Agent string with `useWideViewPort = true`, `loadWithOverviewMode = true`, and a page-start/page-finish JavaScript viewport override enforcing `width=1280` plus desktop `navigator.userAgentData` hints.
  - *Why*: Changing only the Android WebView User-Agent string still leaves responsive sites and `chromewebstore.google.com` reading narrow mobile CSS viewport widths; forcing a 1280px viewport guarantees authentic desktop layouts and *"Add to Chrome"* buttons.
  - *Alternatives Considered*: User-Agent swap alone (insufficient for responsive dApps and Chrome Web Store).
- **Decision 2 — Safe Dynamic Extensions Runtime (Chrome Web Store + Manual Import)**:
  - *Chosen Approach*: Store every extension's metadata, popup HTML/URL or interactive preset type, and JavaScript content script in Room. Detect `chromewebstore.google.com/detail/...` visits to offer a one-tap *"Install Extension to Bee Surf"* banner, and support manual `.zip`/`.crx`/JSON/JS import via Android's document picker. Render user-added extension popups inside a sandboxed WebView or native interactive control panel inside the floating Liquid Glass popover.
  - *Why*: Delivers a real, dynamic multi-extension workflow while strictly complying with Google Play policy (zero native `.dex`/`.jar`/`.so` dynamic code loading—strictly sandboxed HTML/CSS/JS web content).
  - *Alternatives Considered*: Hardcoding only 4 extensions (rejected per your requirement for dynamic user-added extensions).
- **Decision 3 — Scoped Storage Folder Picker (SAF) for Downloads**:
  - *Chosen Approach*: Use `ActivityResultContracts.OpenDocumentTree()` with persisted URI read/write permissions alongside preset subfolders under `Downloads` (`BeeSurf`, `Videos`, `Documents`).
  - *Why*: Gives full folder customization across Android versions without requesting prohibited broad external storage permissions.
  - *Alternatives Considered*: Requesting `MANAGE_EXTERNAL_STORAGE` (violates Google Play storage policy).
- **Decision 4 — Global Liquid Glass Style Provider**:
  - *Chosen Approach*: Extend `LocalLiquidGlassPalette` to carry calibrated `translucency` (0..1f) and `blurRadiusDp` (0..30.dp) tokens driven directly from DataStore preferences, recalculating glass body alphas and Android 12+ `RenderEffect` blur radii app-wide.
  - *Why*: Ensures every card, top bar, popover, and bottom capsule updates smoothly and instantaneously as sliders move, without duplicating styling parameters across screens.

---

### 4. Technical Architecture & Data Strategy *(Technical Reference)*

#### System & Component Architecture
```
┌────────────────────────────────────────────────────────────────────────────┐
│                         PERSISTENT DATA LAYER                              │
│  ┌──────────────────────────────┐   ┌───────────────────────────────────┐  │
│  │ DataStore Preferences        │   │ Room Database (v2 Migration)      │  │
│  │ • ThemeMode (System/Day/Ngt) │   │ • Bookmarks (+ folder column)     │  │
│  │ • Glass Translucency (0-100) │   │ • Extensions (+ popupHtml/source) │  │
│  │ • Blur Intensity (0-30dp)    │   │ • History, Tabs, Downloads        │  │
│  │ • Desktop View Mode          │   │ • Wallet Assets & Transactions    │  │
│  │ • Widget Toggles (5 flags)   │   └───────────────────────────────────┘  │
│  │ • Weather City & Downloads   │   ┌───────────────────────────────────┐  │
│  │   Folder URI / Preset        │   │ Firebase Firestore Cloud Sync     │  │
│  └──────────────┬───────────────┘   │ (Optional Google Sign-In Backup)  │  │
│                 │                   └───────────────────────────────────┘  │
└─────────────────┼──────────────────────────────────────────────────────────┘
                  ▼
┌────────────────────────────────────────────────────────────────────────────┐
│                   STATE & BROWSER ENGINE (MVVM)                            │
│  ┌──────────────────────────────┐   ┌───────────────────────────────────┐  │
│  │ BrowserViewModel             │◄─►│ WebViewPool & ExtensionBridge     │  │
│  │ • Active Destination & Stack │   │ • Desktop Chrome UA + 1280px JS   │  │
│  │ • Bookmarks CRUD & Folders   │   │ • Dynamic Content-Script Runner   │  │
│  │ • Dynamic Extension Registry │   │ • Chrome Web Store Detail Sniffer │  │
│  │ • Weather City Fetch/State   │   │ • AdBlock + Media DOM Sniffer     │  │
│  │ • Toast w/ Pin Action Event  │   └───────────────────────────────────┘  │
│  └──────────────┬───────────────┘                                          │
└─────────────────┼──────────────────────────────────────────────────────────┘
                  ▼
┌────────────────────────────────────────────────────────────────────────────┐
│              LIQUID GLASS UI LAYER (JETPACK COMPOSE)                       │
│  ┌──────────────────┐ ┌────────────────────────┐ ┌──────────────────────┐  │
│  │ HomeScreen       │ │ BrowserScreen          │ │ Floating Overlays    │  │
│  │ • Greeting/Search│ │ • Top Pill + ☆/★ Star  │ │ • 2x3 Quick Actions  │  │
│  │ • iOS26 Clock,   │ │ • 1280px Desktop View  │ │   (Gemini & Muse AI) │  │
│  │   Cal & Weather  │ │ • CWS Install Banner   │ │ • Dynamic Extensions │  │
│  │ • Bento & Sync   │ │ • Edge-to-Edge Scroll  │ │   Popover + Mini-App │  │
│  │ • Edit Layout    │ └────────────────────────┘ │ • Browser Menu +     │  │
│  └──────────────────┘                            │   Bookmarks Manager  │  │
│  ┌─────────────────────────────────────────────┐ │ • 7-Category App     │  │
│  │ Categorized SettingsScreen Hub + Sub-Views  │ │   Settings & Preview │  │
│  └─────────────────────────────────────────────┘ └──────────────────────┘  │
└────────────────────────────────────────────────────────────────────────────┘
```

#### Data Model & State
- **DataStore (`BrowserPreferences`)**: Adds `themeMode` (`SYSTEM`, `DAY`, `NIGHT`), `glassTranslucency` (default `0.26f` for dark smoky calibration / scaled smoothly for light), `glassBlurDp` (default `18f`, range `0..30f`), `showClockCalendarWeather`, `showPrivacySyncCard`, `weatherCity` (default `"San Francisco"`), `downloadDirectoryLabel` & `downloadTreeUri`, `walletActiveNetwork`, `walletWatchlistSymbols`, `darkReaderBrightness`, and `darkReaderContrast`.
- **Room Database (Safe Schema Upgrade)**:
  - `BookmarkEntity` adds `folder: String = "General"` (supporting folder filtering, creation, and editing).
  - `ExtensionEntity` adds `sourceType: String = "BUILTIN"` (`BUILTIN`, `CHROME_WEB_STORE`, `MANUAL_IMPORT`), `storeUrl: String = ""`, `popupHtml: String = ""`, and `permissionsSummary: String = ""`.
  - Uses explicit Room migration (`1 -> 2` with `ALTER TABLE ... ADD COLUMN` defaults) so existing user bookmarks, tabs, and wallet balances are preserved intact on upgrade.

#### Interactive Component & State Mapping
- **Address Bar Star (`☆`/`★`) & Menu "Save" Pill**: Checks `bookmarks.any { normalize(it.url) == normalize(activeTab.url) }`. Tapping toggles bookmark membership; adding emits a structured snackbar event (`message`, `actionLabel = "Pin to Speed Dial"`, `bookmarkId`) that promotes the bookmark to `isSpeedDial = true` when clicked.
- **Bookmarks Manager Overlay**: Maintains local `selectedFolder`, `searchQuery`, and `editingBookmark` state; supports adding folders, editing title/URL/folder/Speed Dial pin, deleting entries, and opening URLs directly in the active browser tab.
- **Dynamic Extensions Popover**: Reads `extensions.filter { it.isInstalled }` from `BrowserViewModel`. Maintains `selectedExtensionId: String?` inside the floating Liquid Glass window:
  - When `null`: displays the scrollable list of all installed extensions with live enable switches and chevron indicators, plus a bottom **"Manage Extensions"** button.
  - When non-null: transitions inside the same floating glass card to that extension's interactive popup view (MetaMask / AdGuard / Dark Reader / Tampermonkey native controls, or a sandboxed HTML/JS WebView + action runner for any Chrome Web Store or manually imported extension) with a Back button to return to the list.
- **Settings Category Hub (`SettingsScreen.kt`)**: Maintains a `SettingsSection` enum (`HUB`, `PROFILE_SYNC`, `APPEARANCE`, `WEB3_CRYPTO`, `EXTENSIONS`, `SECURITY_ADBLOCK`, `DOWNLOADS_GRABBER`, `ABOUT`) with `BackHandler` returning cleanly from any sub-section to `HUB`, and from `HUB` to the main app.
- **Home Layout Collapse**: Every widget section on `HomeScreen` animates in/out cleanly via `AnimatedVisibility` / conditional `LazyColumn` items keyed by the 5 individual DataStore toggles; when all 5 are OFF, only the greeting header, authentic Google Search bar, a subtle frosted `"Edit Home"` chip, and the bottom floating capsule bar remain over the full-bleed wallpaper.

#### Key Sequences & Integrations
- **Weather Widget Manual City Update**: Selecting or searching a city fetches live current temperature and condition code via the public Open-Meteo API (no API key or GPS permission required) with graceful cached/offline display if offline.
- **Chrome Web Store Detection**: When a tab navigates to `chromewebstore.google.com/detail/<name>/<id>`, Bee Surf parses the page title/extension ID and surfaces a compact Liquid Glass *"Add to Bee Surf Extensions"* banner that installs the extension entry directly into Room so it immediately appears inside the floating Extensions Popover.
- **Manual Extension Import**: Inside Extensions Manager, tapping **"Import Extension"** lets users pick a `.zip`/`.crx`/`.js`/`.json` file via `ActivityResultContracts.OpenDocument` (parsing `manifest.json` + popup HTML + content script when present) or enter a custom extension name, popup HTML/URL, and userscript—immediately registering it into the dynamic Extensions Popover.
