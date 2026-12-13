[**Pobierz najnowszy Release APK**](https://github.com/malcerz/Whisper_Captions_2/releases/latest)

# Whisper Captions 2

Aplikacja Android (ARM64) do nagrywania MP4 z teleprompterem i generowania oraz wypalania napisów Whisper.

## Funkcje

- Teleprompter pokazuje od 3 do 30 kolejnych słów, domyślnie 10.
- Automatyczne przewijanie według impulsów mowy bez analizowania treści słów.
- Przycisk **Opcje** pozwala ręcznie dostroić czułość, próg, pauzy i tempo przesuwania.
- Nagrywanie wideo MP4 z dźwiękiem, transkrypcja i edycja napisów.
- **Autoupdate:** po uruchomieniu sprawdzana jest najnowsza wersja w GitHub Releases. Można też nacisnąć **Sprawdź aktualizacje**. APK jest pobierany przez Android DownloadManager, sprawdzany przez SHA-256 i instalowany po zatwierdzeniu przez użytkownika.

## Kompilacja

GitHub Actions → **Build Whisper Captions 2 APK** → Run workflow (gałąź `main`). Testy, lint i Release są budowane z tej gałęzi. Wymagane są sekrety: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` — Release jest podpisywany kluczem developerskim i weryfikowany przed publikacją.

Pakiet Android: `pl.whisperfiles2`, instalowalny równolegle z pierwszą aplikacją Whisper Captions.

**Uwaga dotycząca przejścia z v2.2.0:** starsze APK mogą być podpisane tymczasowym kluczem debugowym. Android nie zaktualizuje ich w miejscu do wersji podpisanej kluczem developerskim. Przed ewentualnym odinstalowaniem skopiuj swój tekst oraz ustawienia, bo dane lokalne zostaną usunięte.

Baza `whisper.cpp` jest pobierana podczas kompilacji z przypiętego commitu.
