package com.jeet.rest.requestbean;

/** Body of {@code PUT /rest/news-settings/screen}: {@code enabled} is required. */
public record ScreenNewsRequest(Boolean enabled) {
}
