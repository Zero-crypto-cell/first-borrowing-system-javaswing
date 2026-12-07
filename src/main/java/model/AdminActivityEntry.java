package model;

public record AdminActivityEntry(
        int id,
        String timestamp,
        String adminUsername,
        String action,
        Integer requestId,
        String details
) {
}
