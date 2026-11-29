# Whisper Captions 2

Osobne repozytorium aplikacji Android **Whisper Captions 2**, z nagrywaniem filmów MP4, teleprompterem sterowanym aktywnością mowy i edycją/wypalaniem napisów na podstawie Whisper.

Źródła aplikacji zostaną umieszczone w katalogu `overlay/app` podczas inicjalizacji GitHub Actions. Zależność `whisper.cpp` jest pobierana do kompilacji z przypiętego commitu.

## Kompilacja

GitHub Actions → **Build Whisper Captions 2 APK** → Run workflow (gałąź `main`). Wynik jest publikowany w sekcji Releases.

Pakiet Android: `pl.whisperfiles2`, instalowalny równolegle z pierwszą aplikacją Whisper Captions.
