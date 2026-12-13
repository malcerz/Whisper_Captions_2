package pl.whisperfiles;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Locale;

/** Aktualizacje z oficjalnych GitHub Releases. Instalacja wyłącznie za zgodą użytkownika. */
final class UpdateManager {
    static final int REQUEST_ALLOW_INSTALL = 2901;
    private static final String API =
            "https://api.github.com/repos/malcerz/Whisper_Captions_2/releases/latest";
    private static final String RELEASES =
            "https://github.com/malcerz/Whisper_Captions_2/releases/latest";
    private static final String ASSET_PREFIX =
            "https://github.com/malcerz/Whisper_Captions_2/releases/download/";
    private static final String PREFS = "whisper_captions_2_updates";
    private static final String ID = "download_id";
    private static final String TAG = "download_tag";
    private static final String DIGEST = "download_digest";

    private final Activity activity;
    private final DownloadManager manager;
    private final SharedPreferences preferences;

    private BroadcastReceiver receiver;
    private boolean closed;
    private boolean checking;
    private boolean awaitingInstallPermission;
    private File readyApk;

    UpdateManager(Activity activity) {
        this.activity = activity;
        this.manager = (DownloadManager) activity.getSystemService(Context.DOWNLOAD_SERVICE);
        this.preferences = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    void start() {
        receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (!DownloadManager.ACTION_DOWNLOAD_COMPLETE.equals(intent.getAction())) return;
                long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L);
                if (id > 0 && id == preferences.getLong(ID, -1L)) {
                    inspectCompletedDownload(id);
                }
            }
        };
        // Broadcast systemowy. Nie eksportujemy własnego interfejsu do innych aplikacji.
        activity.registerReceiver(receiver, new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE));
        checkForUpdates(false);
    }

    void close() {
        closed = true;
        if (receiver != null) {
            try { activity.unregisterReceiver(receiver); }
            catch (IllegalArgumentException ignored) {}
            receiver = null;
        }
    }

    void checkForUpdates(boolean userRequested) {
        if (closed) return;
        if (checking) {
            if (userRequested) toast("Sprawdzanie aktualizacji już trwa.");
            return;
        }
        checking = true;

        new Thread(() -> {
            ReleaseInfo info = null;
            String error = null;
            try {
                info = fetchLatestRelease();
            } catch (Exception e) {
                error = e.getMessage();
            }
            ReleaseInfo result = info;
            String failure = error;
            activity.runOnUiThread(() -> {
                checking = false;
                if (closed || activity.isFinishing() || activity.isDestroyed()) return;
                if (failure != null) {
                    if (userRequested) new AlertDialog.Builder(activity)
                            .setTitle("Aktualizacje")
                            .setMessage("Nie można sprawdzić GitHub Releases: " + failure)
                            .setPositiveButton("Otwórz GitHub", (d, w) -> openReleases())
                            .setNegativeButton("Zamknij", null)
                            .show();
                    return;
                }
                if (result == null || !ReleaseVersion.isNewer(result.tag, installedVersion())) {
                    if (userRequested) toast("Masz najnowszą wersję: " + installedVersion());
                    return;
                }

                String message = "Dostępna wersja: " + result.tag
                        + "\nZainstalowana: " + installedVersion()
                        + "\n\nPobrać APK z oficjalnego GitHub Release?";
                new AlertDialog.Builder(activity)
                        .setTitle("Nowa wersja Whisper Captions 2")
                        .setMessage(message)
                        .setPositiveButton("Pobierz", (d, w) -> downloadOrInstall(result))
                        .setNegativeButton("Później", null)
                        .show();
            });
        }, "whisper-captions-update-check").start();
    }

    void onInstallPermissionResult(int requestCode) {
        if (requestCode != REQUEST_ALLOW_INSTALL || !awaitingInstallPermission) return;
        awaitingInstallPermission = false;
        if (readyApk == null || !readyApk.exists()) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !activity.getPackageManager().canRequestPackageInstalls()) {
            toast("Zezwól na instalowanie aplikacji, aby dokończyć aktualizację.");
            return;
        }
        launchInstaller(readyApk);
    }

    private ReleaseInfo fetchLatestRelease() throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(API).openConnection();
        conn.setConnectTimeout(7000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("Accept", "application/vnd.github+json");
        conn.setRequestProperty("User-Agent", "Whisper-Captions-2-Android-Updater");
        try {
            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IllegalStateException("HTTP " + conn.getResponseCode());
            }
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (InputStream stream = conn.getInputStream()) {
                byte[] buffer = new byte[8192];
                int n;
                while ((n = stream.read(buffer)) != -1) {
                    if (bytes.size() > 200000) throw new IllegalStateException("Zbyt duża odpowiedź API");
                    bytes.write(buffer, 0, n);
                }
            }
            JSONObject json = new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
            String tag = json.optString("tag_name", "");
            JSONArray assets = json.optJSONArray("assets");
            if (assets == null || tag.isEmpty()) throw new IllegalStateException("Brak Release APK");
            for (int i = 0; i < assets.length(); i++) {
                JSONObject asset = assets.getJSONObject(i);
                String name = asset.optString("name", "");
                String url = asset.optString("browser_download_url", "");
                String digest = asset.optString("digest", "").toLowerCase(Locale.ROOT);
                if (name.endsWith("-arm64-release.apk") && url.startsWith(ASSET_PREFIX)
                        && digest.matches("sha256:[0-9a-f]{64}")) {
                    return new ReleaseInfo(tag, url, digest.substring(7));
                }
            }
            throw new IllegalStateException("Nie znaleziono APK ARM64 z sumą SHA-256");
        } finally {
            conn.disconnect();
        }
    }

    private void downloadOrInstall(ReleaseInfo release) {
        File destination = apkFile(release.tag);
        if (destination == null) {
            toast("Brak miejsca na zapis aktualizacji.");
            return;
        }
        long previous = preferences.getLong(ID, -1);
        if (previous != -1 && release.tag.equals(preferences.getString(TAG, ""))) {
            if (isDownloadActive(previous)) {
                toast("Pobieranie aktualizacji już trwa.");
                return;
            }
        }

        // DownloadManager tworzy plik przed zakończeniem pobierania.
        // Nie weryfikuj ani nie kasuj częściowego APK.
        if (destination.isFile()) {
            validateAndOffer(destination, release.digest);
            return;
        }

        try {
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(release.url))
                    .setTitle("Whisper Captions 2 " + release.tag)
                    .setDescription("Pobieranie aktualizacji APK")
                    .setMimeType("application/vnd.android.package-archive")
                    .setNotificationVisibility(
                            DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setAllowedOverMetered(true)
                    .setAllowedOverRoaming(false)
                    .setDestinationInExternalFilesDir(
                            activity, Environment.DIRECTORY_DOWNLOADS, destination.getName());

            long id = manager.enqueue(request);
            preferences.edit().putLong(ID, id).putString(TAG, release.tag)
                    .putString(DIGEST, release.digest).apply();
            toast("Trwa pobieranie APK.");
        } catch (Exception e) {
            new AlertDialog.Builder(activity).setTitle("Nie można pobrać aktualizacji")
                    .setMessage(e.getMessage())
                    .setPositiveButton("Otwórz GitHub", (d, w) -> openReleases())
                    .setNegativeButton("Zamknij", null).show();
        }
    }

    private boolean isDownloadActive(long id) {
        try (android.database.Cursor c = manager.query(
                new DownloadManager.Query().setFilterById(id))) {
            if (c != null && c.moveToFirst()) {
                int status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                return status == DownloadManager.STATUS_PENDING
                        || status == DownloadManager.STATUS_RUNNING
                        || status == DownloadManager.STATUS_PAUSED;
            }
        } catch (Exception ignored) {}
        return false;
    }

    private void inspectCompletedDownload(long id) {
        try (android.database.Cursor c = manager.query(
                new DownloadManager.Query().setFilterById(id))) {
            if (c == null || !c.moveToFirst()) return;
            int status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
            if (status != DownloadManager.STATUS_SUCCESSFUL) {
                toast("Pobieranie aktualizacji nie powiodło się.");
                return;
            }
        } catch (Exception e) {
            toast("Nie można odczytać pobranego APK.");
            return;
        }

        String tag = preferences.getString(TAG, "");
        String digest = preferences.getString(DIGEST, "");
        File apk = apkFile(tag);
        if (apk != null && apk.isFile()) validateAndOffer(apk, digest);
    }

    private void validateAndOffer(File apk, String digest) {
        new Thread(() -> {
            boolean valid = checksumMatches(apk, digest);
            activity.runOnUiThread(() -> {
                if (closed || activity.isDestroyed() || activity.isFinishing()) return;
                if (!valid) {
                    // Nie proponuj instalacji niezweryfikowanego pliku.
                    if (apk.exists()) apk.delete();
                    toast("Błąd weryfikacji SHA-256 pobranego APK.");
                    return;
                }
                PackageCheck check = checkPackage(apk);
                if (check == PackageCheck.WRONG_PACKAGE) {
                    toast("Pobrany APK ma nieprawidłowy identyfikator aplikacji.");
                    return;
                }
                if (check == PackageCheck.DIFFERENT_SIGNATURE) {
                    new AlertDialog.Builder(activity)
                            .setTitle("Inny podpis APK")
                            .setMessage("Obecnie zainstalowana aplikacja jest podpisana innym kluczem "
                                    + "(np. starszym kluczem debug). Android nie pozwoli na aktualizację "
                                    + "bez odinstalowania starej wersji. Przed odinstalowaniem skopiuj "
                                    + "tekst telepromptera i ustawienia — dane aplikacji zostaną usunięte.")
                            .setPositiveButton("Zamknij", null)
                            .setNeutralButton("Otwórz Release", (d, w) -> openReleases())
                            .show();
                    return;
                }

                readyApk = apk;
                new AlertDialog.Builder(activity)
                        .setTitle("Aktualizacja pobrana")
                        .setMessage("Plik APK został zweryfikowany (SHA-256). "
                                + "Zainstalować aktualizację? Android poprosi o potwierdzenie.")
                        .setPositiveButton("Zainstaluj", (d, w) -> requestInstall(apk))
                        .setNegativeButton("Później", null)
                        .show();
            });
        }, "whisper-update-checksum").start();
    }

    private File apkFile(String tag) {
        File dir = activity.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        if (dir == null || tag == null || tag.isEmpty()) return null;
        String cleaned = tag.replaceAll("[^A-Za-z0-9._-]", "_");
        return new File(dir, "WhisperCaptions2-update-" + cleaned + ".apk");
    }

    private static boolean checksumMatches(File file, String hexDigest) {
        if (hexDigest == null || !hexDigest.matches("[0-9a-f]{64}")) return false;
        try (InputStream stream = new FileInputStream(file)) {
            MessageDigest hash = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[32768];
            int n;
            while ((n = stream.read(buf)) >= 0) hash.update(buf, 0, n);
            StringBuilder output = new StringBuilder(64);
            for (byte b : hash.digest()) {
                output.append(Character.forDigit((b & 255) >>> 4, 16));
                output.append(Character.forDigit(b & 15, 16));
            }
            return hexDigest.equals(output.toString());
        } catch (Exception ignored) {
            return false;
        }
    }

    private PackageCheck checkPackage(File apk) {
        try {
            PackageManager pm = activity.getPackageManager();
            PackageInfo incoming = pm.getPackageArchiveInfo(
                    apk.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);
            if (incoming == null || !activity.getPackageName().equals(incoming.packageName)) {
                return PackageCheck.WRONG_PACKAGE;
            }
            PackageInfo installed = pm.getPackageInfo(
                    activity.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);

            if (Build.VERSION.SDK_INT >= 28 && incoming.signingInfo != null
                    && installed.signingInfo != null) {
                Signature[] a = incoming.signingInfo.getApkContentsSigners();
                Signature[] b = installed.signingInfo.getApkContentsSigners();
                if (a != null && b != null && a.length == 1 && b.length == 1
                        && !Arrays.equals(a[0].toByteArray(), b[0].toByteArray())) {
                    return PackageCheck.DIFFERENT_SIGNATURE;
                }
            }
            return PackageCheck.OK;
        } catch (Exception e) {
            // Systemowy instalator weryfikuje to ponownie przed podmianą pakietu.
            return PackageCheck.OK;
        }
    }

    private void requestInstall(File apk) {
        if (!apk.isFile()) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !activity.getPackageManager().canRequestPackageInstalls()) {
            awaitingInstallPermission = true;
            readyApk = apk;
            try {
                Intent settings = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + activity.getPackageName()));
                activity.startActivityForResult(settings, REQUEST_ALLOW_INSTALL);
            } catch (Exception e) {
                toast("Zezwól aplikacji na instalowanie aktualizacji w ustawieniach Androida.");
            }
            return;
        }
        launchInstaller(apk);
    }

    private void launchInstaller(File apk) {
        try {
            Uri uri = FileProvider.getUriForFile(
                    activity, activity.getPackageName() + ".updates.provider", apk);
            Intent install = new Intent(Intent.ACTION_INSTALL_PACKAGE);
            install.setData(uri);
            install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            install.setClipData(ClipData.newRawUri("Whisper Captions 2 APK", uri));
            activity.startActivity(install);
        } catch (Exception e) {
            toast("Nie można uruchomić instalatora: " + e.getMessage());
        }
    }

    private String installedVersion() {
        try {
            return activity.getPackageManager().getPackageInfo(
                    activity.getPackageName(), 0).versionName;
        } catch (Exception ignored) {
            return "0.0.0";
        }
    }

    private void openReleases() {
        try {
            activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES)));
        } catch (Exception e) {
            toast("Nie można otworzyć GitHub Releases.");
        }
    }

    private void toast(String message) {
        if (!closed) Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
    }

    private enum PackageCheck {
        OK, WRONG_PACKAGE, DIFFERENT_SIGNATURE
    }

    private static final class ReleaseInfo {
        final String tag;
        final String url;
        final String digest;

        ReleaseInfo(String tag, String url, String digest) {
            this.tag = tag;
            this.url = url;
            this.digest = digest;
        }
    }
}
