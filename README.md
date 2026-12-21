<div align="center">

# Loopi!

**Break the scroll loop. Take back your time.**

An Android app that limits YouTube Shorts, Instagram Reels, TikTok and other short-form feeds with daily limits, session limits and cooldowns, without blocking the rest of the app.

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-34A853?style=for-the-badge&logo=android&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%203-757575?style=for-the-badge&logo=materialdesign&logoColor=white)

![Status](https://img.shields.io/badge/status-in%20development-orange?style=flat-square)
![Min SDK](https://img.shields.io/badge/min%20SDK-26-blue?style=flat-square)

</div>

---

## Screenshots

<p align="center">
  <img src="docs/screenshots/home.jpg" width="260" alt="Home screen with daily usage ring" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/home-apps.jpg" width="260" alt="Per-app usage breakdown and Focus Mode" />
  &nbsp;&nbsp;
  <img src="docs/screenshots/settings.jpg" width="260" alt="Settings with daily, session and cooldown limits" />
</p>

<p align="center"><sub>Home dashboard · Per-app breakdown · Limits & settings</sub></p>

---

## Why Loopi?

Short-form feeds are designed to never end. Most screen-time tools block entire apps, but you still need YouTube for tutorials and Instagram for messages. **Loopi targets the feed, not the app.**

## Features

### Built
- **Daily usage ring.** Shows minutes used against your daily limit, shifting from mint to amber to coral as you approach it.
- **Per-app breakdown.** Minutes and swipe counts for YouTube Shorts, Instagram Reels, TikTok, X and Facebook Reels.
- **Swipe counter and streaks.** See how many videos you swiped, not just how long you spent.
- **Configurable limits.** Daily limit, session limit and cooldown period.
- **Focus Mode.** One tap to block every feed instantly.
- **Break Mode.** Pause all tracking and blocking.

### Coming next
- [ ] Real-time feed detection with Android's AccessibilityService
- [ ] Session timers and a block overlay
- [ ] Mindful friction: a short pause before a feed opens
- [ ] Scheduled Focus Mode (work hours, bedtime)
- [ ] Strict mode that locks settings during focus windows
- [ ] Shareable weekly report card
- [ ] Home-screen widget

## Tech stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Architecture | MVVM, StateFlow, unidirectional data flow |
| Feed detection | AccessibilityService *(in progress)* |
| Storage | Room + DataStore *(planned)* |
| DI | Hilt *(planned)* |

## Project structure

```
app/src/main/java/com/antoniovass/loopi/
├── MainActivity.kt        # Entry point and navigation
├── model/                 # Data models (TrackedApp, AppUsage, Limits)
├── data/                  # Repositories
└── ui/
    ├── components/        # Usage ring, cards, reusable UI
    ├── home/              # Home screen + ViewModel
    ├── settings/          # Settings screen + ViewModel
    └── theme/             # Colours, typography, theme
```

## Getting started

```bash
git clone https://github.com/antoniovasssss/Loopi.git
```

1. Open the project in **Android Studio**.
2. Let Gradle sync.
3. Connect an Android device (API 26+) with USB debugging enabled.
4. Press **Run ▶**.

## Roadmap

| Milestone | Status |
|---|---|
| 1. UI: home, settings, theme | ✅ Done |
| 2. Feed detection service | 🔄 In progress |
| 3. Timers, storage, DI | ⏳ Planned |
| 4. Block overlay + Focus Mode | ⏳ Planned |
| 5. Onboarding + permission consent | ⏳ Planned |
| 6. Friction, streaks, schedules | ⏳ Planned |
| 7. Widget + weekly report | ⏳ Planned |
| 8. Play Store release | ⏳ Planned |

## Privacy

Loopi is built privacy-first. **All usage data stays on your device.** There are no accounts, no analytics and no servers.

## Author

**Antonio**, Software Engineer

[![GitHub](https://img.shields.io/badge/GitHub-antoniovasssss-181717?style=flat-square&logo=github)](https://github.com/antoniovasssss)
[![Hugging Face](https://img.shields.io/badge/Hugging%20Face-antoniovass-FFD21E?style=flat-square&logo=huggingface&logoColor=black)](https://huggingface.co/antoniovass)
<!-- Add your LinkedIn: [![LinkedIn](https://img.shields.io/badge/LinkedIn-Antonio-0A66C2?style=flat-square&logo=linkedin)](https://linkedin.com/in/YOUR-HANDLE) -->

---

<div align="center"><sub>Built with Kotlin, Jetpack Compose and Claude Code.</sub></div>
