# 🌟 Scrabble Word Arena

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84.svg?style=flat-square&logo=android)](https://developer.android.com)
[![Language](https://img.shields.io/badge/Language-Kotlin-7F52FF.svg?style=flat-square&logo=kotlin)](https://kotlinlang.org)
[![UI Framework](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4.svg?style=flat-square&logo=jetpackcompose)](https://developer.android.com/jetpack/compose)
[![Database](https://img.shields.io/badge/Local%20DB-Room-3DDC84.svg?style=flat-square)](https://developer.android.com/training/data-storage/room)
[![Design](https://img.shields.io/badge/Design-Material%203-6750A4.svg?style=flat-square)](https://m3.material.io/)

**Scrabble Word Arena** is a premium, fully offline Android word puzzle application. Pit your vocabulary and tactical skills against an intelligent AI opponent on a classically laid-out Scrabble board. Styled with a striking dark **Cosmic Slate** aesthetic, the app offers fluid tile placements, complete state persistence, word validation, and local leaderboards.

---

## ✨ Primary Features

### 🤖 Intelligent AI Opponent
The AI isn't just a basic dictionary lookup; it operates on a custom **heuristic constraint satisfier** built from scratch. On its turn, it parses the active board's anchor positions, searches for subset crosswords, calculates letter-specific premiums (DL, TL, DW, TW), and places the highest-scoring optimal word from the dictionary—or swaps tiles strategically if no plays are playable.

### 💾 Auto-Saving Room Engine
Never lose your progress. A persistent database layer managed by **Room** actively tracks cell locked states, current bag tiles, player racks, current logs, and scores. If you receive a call, close the app, or exit to the menu, the match state is perfectly preserved to resume later.

### 📖 Offline Dictionary Validation
Features a fast, memory-optimized trie search dictionary containing over **10,000+ official tournament words** bundled inside the local assets. Scan, validate, and learn words instantly using the dedicated **Dictionary Search Screen** or play them safely during live matches.

### 📊 Comprehensive Game Metrics & Rules
- **Interactive Multiplier Legend**: Clear, beautiful visual legends detailing Triple Word (TW), Double Word (DW), Triple Letter (TL), Double Letter (DL), and Start (★) scoring indices.
- **Dynamic Leaderboard**: An elegant Local High Score system detailing past match victories, performance comparisons, and formatted live timestamps.
- **Bingo! Bonus**: Form words using all 7 of your active rack tiles to instantly gain a massive **+50 point bonus**.

---

## 🎨 Design Theme & Visual Identity

The aesthetic direction pivots away from generic bright interfaces, choosing a safe, eye-friendly **Cosmic Slate Theme**:
* **The Cosmic Canvas**: A dark navy backdrop paired with high-contrast, beautiful golden-oak wooden tiles.
* **Premium Typography**: Serif headings establish a classic, intellectual feel while clean Material Symbols simplify visual navigation.
* **Sizing Fluidity**: Fully adaptive, scaling smoothly regardless of screen resolutions, multi-window mode, or aspect ratio changes.
* **Responsive Interactions**: Ripple feedback triggers on tile taps/drags with micro-indicators displaying accurate relative tile count values in real time.

---

## 🛠️ Architecture & Tech Stack

Following modern Android development guidelines, the architecture separates business rules cleanly from rendering layers:

```
[  UI View (Jetpack Compose)  ]
              ▲
              │ Flow States
              ▼
[ ScrabbleViewModel (StateHolder) ]
              ▲
              │ Coroutines / Dispatchers
              ▼
[ ScrabbleRepository (Data Layer) ]
        /            \
       ▼              ▼
 [ Room DB ]   [ Assets WordBank ]
```

* **Jetpack Compose**: 100% declarative UI layout, utilizing beautiful, themeable components.
* **Modern MVVM Architecture**: Secure, test-isolated standard data-flowing pipeline using `ViewModel` and thread-safe dynamic `StateFlow` structures.
* **Room SQLite Database**: Clean Entities, DAOs, and asynchronous database-level transactions.
* **Asynchronous Coroutines & Flows**: All heavyweight AI word evaluation, database commits, and word lists parsing execute on localized `Dispatchers.Default` and `Dispatchers.IO` threads to protect key framerates.

---

## 🚀 How to Build and Run

### Prerequisites
* JDK 17+
* Android SDK 34 (Upside Down Cake) or above
* Android Gradle Plugin 8.x+

### Quick Execution
Build the application from the project root using standard Gradle build scripts (exclude wrapper for local system compatibility if necessary):

```bash
# Compile and package standard Debug APK
gradle assembleDebug

# Run unit and local integration tests
gradle :app:testDebugUnitTest
```

### Visual Verification
This app implements **Roborazzi** screenshot visual verification tests. Run local visual checks via Robolectric without launching emulation layers:

```bash
# Verify screenshot visual changes
gradle :app:verifyRoborazziDebug

# Record new screenshot benchmarks after visual updates
gradle :app:recordRoborazziDebug
```

---

## 📐 Board Scoring References

| Multiplier Icon | Color | Type | Effect |
| :---: | :---: | :---: | :--- |
| **TW** | 🟥 Deep Red | Triple Word | Multiplies entire completed word score by **3x** |
| **DW** | 🟪 Soft Pink | Double Word | Multiplies entire completed word score by **2x** |
| **TL** | 🟦 Royal Blue | Triple Letter | Multiplies newly placed tile score inside by **3x** |
| **DL** | 🧊 Light Sky | Double Letter | Multiplies newly placed tile score inside by **2x** |
| **★** | 🟨 Soft Gold | Start (Center) | Double Word premium applied to the opening play |

---

## 📜 Development Standards Applied
* **Edge-to-Edge Enabled**: Clean, uninterrupted fullscreen design utilizing standard Android `enableEdgeToEdge()` and safety-inset boundaries.
* **Zero Hardcoded Colors**: Colors adaptively hook into thematic styles, maintaining strict compliance with Android Material Design 3 guidelines.
* **Accessible Touches**: Touch metrics adhere strictly to 48dp boundaries, featuring semantic text descriptions (`contentDescription`) for screen readership accessibility.
