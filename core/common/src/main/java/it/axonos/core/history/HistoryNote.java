package it.axonos.core.history;


public record HistoryNote(Action action, String subject, String icon, int count) {

    public enum Action {
        SAVED,
        DELETED,
        DISABLED,
        ENABLED,
        RESET,
        CHANGED,
        OPTIONS,
        IGNORED,
        RESTORED
    }

    public static HistoryNote of(Action action, String subject, String icon) {
        return new HistoryNote(action, subject, icon, 1);
    }

    public static HistoryNote many(Action action, int count, String icon) {
        return new HistoryNote(action, "", icon, count);
    }
}
