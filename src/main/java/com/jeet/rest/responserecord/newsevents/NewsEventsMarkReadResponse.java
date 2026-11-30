package com.jeet.rest.responserecord.newsevents;

/** {@code POST /rest/news-events/mark-read} response: number of unread → read transitions. */
public record NewsEventsMarkReadResponse(int markedReadCount) {
}
