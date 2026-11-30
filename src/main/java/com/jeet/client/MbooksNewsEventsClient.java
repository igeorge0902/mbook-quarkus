package com.jeet.client;

import com.jeet.rest.requestbean.NewsEventLookupRequest;
import com.jeet.rest.responserecord.newsevents.NewsEventLookupResponse;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

/**
 * Blocking client for the internal mbooks News Events lookup. The base URL
 * ({@code MBOOKS_BASE_URL}) includes the {@code /mbooks-1} root, so this resolves to
 * {@code /mbooks-1/rest/book/news-events-lookup}.
 */
@Path("/rest/book")
@RegisterRestClient(configKey = "mbooks-news-events")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public interface MbooksNewsEventsClient {
    @POST
    @Path("/news-events-lookup")
    NewsEventLookupResponse findMoviesForScreeningDates(NewsEventLookupRequest request);
}
