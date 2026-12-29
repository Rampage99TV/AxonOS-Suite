package it.axonos.keybinds.profile;

import org.jetbrains.annotations.Nullable;

 
public final class ProfileLock {

    private ProfileLock() {
    }

     
    public static boolean shouldApply(@Nullable KeybindProfile defaults, @Nullable AppliedState state) {
        if (defaults == null) {
            return false;
        }
        if (state == null) {
            return true;
        }
        return defaults.reapplyOnVersionBump
            && compareVersions(defaults.version(), state.appliedVersion == null ? "" : state.appliedVersion) > 0;
    }

     
    public static int compareVersions(String a, String b) {
        String[] pa = a.trim().split("[.\\-+]");
        String[] pb = b.trim().split("[.\\-+]");
        int length = Math.max(pa.length, pb.length);
        for (int i = 0; i < length; i++) {
            String sa = i < pa.length ? pa[i] : "0";
            String sb = i < pb.length ? pb[i] : "0";
            int cmp;
            if (sa.matches("\\d+") && sb.matches("\\d+")) {
                cmp = new java.math.BigInteger(sa).compareTo(new java.math.BigInteger(sb));
            } else {
                cmp = sa.compareTo(sb);
            }
            if (cmp != 0) {
                return Integer.signum(cmp);
            }
        }
        return 0;
    }
}
