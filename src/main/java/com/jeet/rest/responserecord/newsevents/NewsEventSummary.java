package com.jeet.rest.responserecord.newsevents;

/**
 * One user-scoped News Events summary row: {@code readStatus} is the user's state and the
 * remaining fields are the stored event snapshot. {@code eventCreatedAt} is UTC with a {@code Z}.
 */
public record NewsEventSummary(
        int eventId,
        String readStatus,
        String eventType,
        String eventCreatedAt,
        String movie,
        String venue,
        String screeningId,
        String screeningDatesId,
        String date) {
}
