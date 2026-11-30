package com.jeet.rest.responserecord.newsevents;

/**
 * Current movie details from the mbooks lookup (same wire keys as mbooks). mbooks supplies
 * {@code movieId} and {@code title} and mbook does not re-check them; the remaining values are nullable.
 */
public record NewsEventMovieDetails(
        String movieId,
        String title,
        String description,
        String thumbnailImage,
        String largeImage,
        String imdbUrl,
        String category) {
}
