package com.jeet.rest.responserecord.newsevents;

import java.util.List;

/** {@code GET /rest/news-events/summary} response, ordered by {@code eventId}. */
public record NewsEventSummariesResponse(List<NewsEventSummary> eventSummaries) {
}
