package pl.whisperfiles;

import org.junit.Test;
import static org.junit.Assert.*;

public final class ReleaseVersionTest {
    @Test public void recognizesNewerPatch() {
        assertTrue(ReleaseVersion.isNewer("v2.3.1", "2.3.0"));
    }
    @Test public void recognizesNewerMinorAndMajor() {
        assertTrue(ReleaseVersion.isNewer("v2.10.0", "2.9.9"));
        assertTrue(ReleaseVersion.isNewer("v3.0.0", "2.99.99"));
    }
    @Test public void ignoresSameOrOlderVersions() {
        assertFalse(ReleaseVersion.isNewer("v2.3.0", "2.3.0"));
        assertFalse(ReleaseVersion.isNewer("v2.2.9", "2.3.0"));
    }
    @Test public void ignoresInvalidVersions() {
        assertFalse(ReleaseVersion.isNewer("my-update", "2.3.0"));
        assertFalse(ReleaseVersion.isNewer(null, "2.3.0"));
    }
    @Test public void acceptsSignedReleaseTagSuffix() {
        assertTrue(ReleaseVersion.isNewer("v2.4.0-signed", "2.3.0"));
    }
}
