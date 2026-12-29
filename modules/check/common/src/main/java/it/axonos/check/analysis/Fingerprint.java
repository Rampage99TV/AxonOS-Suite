package it.axonos.check.analysis;

import java.nio.charset.StandardCharsets;
import java.util.UUID;


final class Fingerprint {

    private Fingerprint() {
    }

    static String of(String text) {
        return UUID.nameUUIDFromBytes(text.getBytes(StandardCharsets.UTF_8)).toString();
    }
}
