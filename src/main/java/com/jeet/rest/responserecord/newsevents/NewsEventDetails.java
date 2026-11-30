package com.jeet.rest.responserecord.newsevents;

/**
 * HTTP detail for one stored event snapshot (not a Kafka event). {@code movieDetails} is only
 * attached to {@code created}/{@code updated} events whose screening currently resolves a movie.
 */
public record NewsEventDetails(
        int eventId,
        String movie,
        String date,
        String venue,
        String screeningId,
        String screeningDatesId,
        String eventType,
        NewsEventMovieDetails movieDetails) {
}
