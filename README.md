# WeatherTrack

A minimalist **Liquid Glass** Android weather application built with Kotlin and Jetpack Compose featuring live local weather, a 7-day forecast, global coverage across all countries, interactive animated skies, dark mode support, and Google Sign-In cloud sync.

## Download APK

- **Direct Public APK Download (Latest):** [Download WeatherTrack.apk](https://github.com/cadetsaif11-lgtm/weather-track-apk/releases/latest/download/WeatherTrack.apk)
- **All Releases:** [View GitHub Releases](https://github.com/cadetsaif11-lgtm/weather-track-apk/releases/latest)

> **Installation Note:** On your Android device, tap the downloaded `WeatherTrack.apk` file and allow **"Install unknown apps"** when prompted.
> **Note for First Push:** After pushing this repository to GitHub (as a **Public** repo), GitHub Actions automatically builds and publishes `WeatherTrack.apk` within ~2 minutes so the download link above resolves without a 404.

## Features

- **Local GPS Weather:** Automatically detects your current location (`ACCESS_COARSE_LOCATION`) for real-time conditions, temperature, feels-like, wind, humidity, UV index, pressure, cloud cover, and sunrise/sunset times.
- **7-Day & 24-Hour Forecasts:** Clean hourly outlook strip and expandable 7-day thermal range forecast cards.
- **All Countries & Global Search:** Browse a curated directory of 195+ countries across all continents or search any city worldwide via Open-Meteo Geocoding.
- **Liquid Glass UI & Interactive Sky Animations:** Layered translucent cards with specular highlights and physics-driven animated weather states (clear sun, starry night, clouds, rain, thunderstorm lightning, snow, and fog) that react to taps and drags.
- **Light, Dark & System Themes:** Seamless theme switching with Celsius (`°C`) and Fahrenheit (`°F`) support.
- **Google Sign-In & Cloud Sync:** Authenticate via Jetpack Credential Manager + Firebase Auth to sync your saved global locations and preferences in Firestore.

## Automated Release Workflow

`.github/workflows/release.yml` automatically builds `WeatherTrack.apk` and publishes/updates the GitHub Release whenever code is pushed to `main`/`master` or a `v*` tag is created.

## Developer Credits

- **Developer & UI Architect:** Abdullah Saif Bin Nazrul
- **Weather & Geocoding Data:** [Open-Meteo](https://open-meteo.com/)
