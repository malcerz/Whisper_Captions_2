package pl.whisperfiles;

final class ReleaseVersion {
    private ReleaseVersion() {}

    static boolean isNewer(String remote, String installed) {
        int[] a = parse(remote);
        int[] b = parse(installed);
        if (a == null || b == null) return false;
        for (int i = 0; i < a.length; i++) {
            if (a[i] != b[i]) return a[i] > b[i];
        }
        return false;
    }

    private static int[] parse(String version) {
        if (version == null) return null;
        String cleaned = version.trim().replaceFirst("^[vV]", "").split("[-+]", 2)[0];
        if (!cleaned.matches("[0-9]+(\\.[0-9]+){1,3}")) return null;
        String[] parts = cleaned.split("\\.");
        int[] values = new int[4];
        try {
            for (int i = 0; i < parts.length; i++) values[i] = Integer.parseInt(parts[i]);
        } catch (NumberFormatException e) {
            return null;
        }
        return values;
    }
}
