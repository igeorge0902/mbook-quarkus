package com.jeet.rest.requestbean;

import java.util.List;

/** Body of the internal mbooks lookup: distinct {@code screeningDatesId} values as strings. */
public record NewsEventLookupRequest(List<String> screeningDateIds) {
}
