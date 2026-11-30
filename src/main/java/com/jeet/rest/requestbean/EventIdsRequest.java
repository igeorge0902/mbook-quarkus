package com.jeet.rest.requestbean;

import java.util.List;

/**
 * Shared body of {@code POST /rest/news-events/details} and {@code /mark-read}: the IDs of the
 * caller's news events; the {@code eventIds} array is required.
 */
public record EventIdsRequest(List<Integer> eventIds) {
}
