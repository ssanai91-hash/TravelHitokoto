#!/usr/bin/env python3
"""Retired in 0.5.0.

The app now uses AndroidX CameraX and Google ML Kit (in-app camera translation), which this dependency-free
script cannot package. Build with Gradle instead:

  python3 tools/restore_resources.py        # voice clips, native libraries, JNA, signing key
  python3 import_osaka_content.py
  python3 tools/check_voice_assets.py
  gradle :app:assembleRelease               # Gradle 8.11+, JDK 17, Android SDK 35
  -> app/build/outputs/apk/release/app-release.apk (signed with signing/travel-test.jks)

GitHub Actions (.github/workflows/android-apk.yml) does all of this on every push to main and publishes the
APK on the "latest-apk" release.
"""
raise SystemExit(__doc__)
