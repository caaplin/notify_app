# Notifi — Tiny Native Android Task Notifier

A fast, ultra-lightweight, offline-first native Android app built with pure Android SDK APIs (zero external dependencies, `minSdk 16` / Android 4.1+ up to Android 14).

- **Download Latest Release:** [GitHub Pages Download Site](https://caaplin.github.io/notify_app/)
- **Interactive HTML Draft:** [`draft/index.html`](draft/index.html)
- **Custom Release Signing Guide:** [`SIGNING.md`](SIGNING.md)

## Features
- **Light Mode first** with one-tap toggle to **Dark Mode**
- **Theme:** Deep Indigo (`#051230`), Jasper Red (`#EB5324`), Benzol Green (`#00978D`)
- **Quick Task Capture:** Tap `+` to add tasks with optional notes, check them off, or delete them
- **Bottom `notify_every` Bar:** Configure reminder interval (`15m`, `30m`, `1h`, `2h`, or custom minutes), toggle `ON`/`OFF`, and send a **Test Ping**
- **Battery & Reboot Safe:** Uses `AlarmManager` + `BOOT_COMPLETED` receiver and auto-pauses when 0 pending tasks remain
- **CI/CD Only:** Built automatically in GitHub Actions, published to GitHub Releases, and served from GitHub Pages
