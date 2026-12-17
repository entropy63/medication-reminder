package io.github.entropy63.medreminder.data;

/** A dose log joined with its medication, for the History screen. */
public class HistoryEntry {
    public long id;
    public long scheduledAt;
    public long loggedAt;
    public String status;
    public String name;
    public String dose;
    public String unit;
}
