package it.axonos.keybinds.profile;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ProfileLockTest {

    private static KeybindProfile defaults(String version, boolean reapply) {
        return new KeybindProfile("Pack", version, reapply, Map.of("key.jump", "key.keyboard.space"));
    }

    private static AppliedState applied(String version) {
        return new AppliedState(version, "Pack", "", "");
    }

    @Test
    void nothingToApplyWithoutDefaults() {
        assertFalse(ProfileLock.shouldApply(null, null));
    }

    @Test
    void firstLaunchApplies() {
        assertTrue(ProfileLock.shouldApply(defaults("1.0.0", false), null));
    }

    @Test
    void sameVersionNeverOverwritesPlayer() {
        assertFalse(ProfileLock.shouldApply(defaults("1.0.0", false), applied("1.0.0")));
        assertFalse(ProfileLock.shouldApply(defaults("1.0.0", true), applied("1.0.0")));
    }

    @Test
    void versionBumpOnlyReappliesWhenEnabled() {
        assertFalse(ProfileLock.shouldApply(defaults("1.1.0", false), applied("1.0.0")));
        assertTrue(ProfileLock.shouldApply(defaults("1.1.0", true), applied("1.0.0")));
        assertFalse(ProfileLock.shouldApply(defaults("0.9.0", true), applied("1.0.0")), "downgrades never re-apply");
    }

    @Test
    void comparesVersionsNumerically() {
        assertTrue(ProfileLock.compareVersions("1.10.0", "1.9.2") > 0);
        assertEquals(0, ProfileLock.compareVersions("1.0", "1.0.0"));
        assertTrue(ProfileLock.compareVersions("2", "1.99") > 0);
    }

    @Test
    void slugIsFileSafe() {
        assertEquals("pvp-layout", ProfileManager.slug("  PvP Layout! "));
        assertEquals("preset", ProfileManager.slug("???"));
    }
}
