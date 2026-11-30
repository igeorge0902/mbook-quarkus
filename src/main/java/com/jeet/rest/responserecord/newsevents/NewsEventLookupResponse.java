package com.jeet.rest.responserecord.newsevents;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Response of the internal mbooks {@code POST /rest/book/news-events-lookup}. */
public record NewsEventLookupResponse(List<NewsEventScreeningDetails> screeningMatches) {
    /**
     * Matches keyed by {@code screeningDateId}. A duplicate ID or a null list/element throws;
     * {@code NewsController} turns any lookup failure into 502 {@code lookup_failed}.
     */
    public Map<String, NewsEventScreeningDetails> matchesById() {
        return screeningMatches.stream()
                .collect(Collectors.toMap(NewsEventScreeningDetails::screeningDateId, Function.identity()));
    }
}
