[**Pobierz najnowszy Release APK**](https://github.com/malcerz/Whisper_Captions_2/releases/latest)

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

## v2.3.0 – autoupdate

Aplikacja sprawdza GitHub Releases przy uruchomieniu i przez przycisk **Sprawdź aktualizacje**.
Po znalezieniu nowszej wersji użytkownik może pobrać i zainstalować APK (potwierdzenie Androida).
Plik jest przed instalacją weryfikowany sumą SHA-256 z GitHub API. Release podpisywany jest
stałym kluczem developerskim z GitHub Actions. Starsze instalacje z innym podpisem APK
wymagają wcześniejszego zapisania tekstu i ustawień, a następnie odinstalowania aplikacji.
