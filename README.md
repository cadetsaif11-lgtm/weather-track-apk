# WeatherTrack

A minimalist **Liquid Glass** Android weather application built with Kotlin and Jetpack Compose featuring live local weather, a 7-day forecast, global coverage across all countries, interactive animated skies, dark mode support, and Google Sign-In cloud sync.

## Download APK

- **Latest Releases:** [View All Releases](https://github.com/cadetsaif11-lgtm/weather-track-apk/releases/latest)
- **Direct APK Download (`v1.0.0`):** [Download WeatherTrack-v1.0.0.apk](https://github.com/cadetsaif11-lgtm/weather-track-apk/releases/download/v1.0.0/WeatherTrack-v1.0.0.apk)

> **Installation Note:** On Android, tap the downloaded `.apk` file and allow **"Install unknown apps"** when prompted.

## Features

- **Local GPS Weather:** Automatically detects your current location (using `ACCESS_COARSE_LOCATION`) for real-time conditions, temperature, feels-like, wind, humidity, UV index, pressure, cloud cover, and sunrise/sunset times.
- **7-Day & 24-Hour Forecasts:** Clean hourly outlook strip and expandable 7-day thermal range forecast cards.
- **All Countries & Global Search:** Browse a curated directory of 195+ countries across all continents or search any city worldwide via Open-Meteo Geocoding.
- **Liquid Glass UI & Interactive Sky Animations:** Layered translucent cards with specular highlights and physics-driven animated weather states (clear sun, starry night, clouds, rain, thunderstorm lightning, snow, and fog) that react to taps and drags.
- **Light, Dark & System Themes:** Seamless theme switching with Celsius (`°C`) and Fahrenheit (`°F`) support.
- **Google Sign-In & Cloud Sync:** Authenticate via Jetpack Credential Manager + Firebase Auth to sync your saved global locations and preferences in Firestore.

## Automated Release Workflow

This repository includes `.github/workflows/release.yml` to automatically build and publish a release APK:

1. Push a version tag (e.g., `v1.0.0`), or open **Actions → Release APK → Run workflow** on GitHub.
2. GitHub Actions builds the signed APK and creates a GitHub Release with `WeatherTrack-<tag>.apk` attached.

## Developer Credits

- **Developer & UI Architect:** Abdullah Saif Bin Nazrul
- **Weather & Geocoding Data:** [Open-Meteo](https://open-meteo.com/)
