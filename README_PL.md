# Whisper Captions 2

Osobna aplikacja Android (`pl.whisperfiles2`) z teleprompterem,
nagrywaniem wideo z dźwiękiem i generowaniem napisów do MP4.

## Funkcje

- Edycja scenariusza telepromptera.
- Nagrywanie filmu MP4 do Movies/WhisperCaptions2.
- Wyświetlanie ustawianej liczby słów scenariusza (3–30).
- Automatyczne przesuwanie tekstu na podstawie aktywności mowy,
  niezależnie od treści wypowiadanych słów.
- Opcje dostrajania progów detekcji i pauz podczas nagrywania.
- Transkrypcja WAV/MP4 offline z wybranym modelem Whisper,
  edycja i wypalanie napisów do MP4.

## Kompilacja

Actions → Build Whisper Captions 2 APK → Run workflow (main).
APK pojawi się jako artefakt oraz w GitHub Releases.

Wymagania: Android SDK 36, NDK 25.2.9519653, Java 17, arm64-v8a.
whisper.cpp: commit 52a939a2a762224e255d366c1182b2af4dd1a032.
