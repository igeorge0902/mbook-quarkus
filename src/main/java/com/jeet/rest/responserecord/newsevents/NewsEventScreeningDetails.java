package com.jeet.rest.responserecord.newsevents;

/** One mbooks lookup match keyed by the {@code ScreeningDates} row ID string. */
public record NewsEventScreeningDetails(String screeningDateId, NewsEventMovieDetails movieDetails) {
}
