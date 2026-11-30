package com.jeet.rest.responserecord.newsevents;

import java.util.List;

/** {@code POST /rest/news-events/details} response, one detail per collected event, by {@code eventId}. */
public record NewsEventDetailsResponse(List<NewsEventDetails> eventDetails) {
}
