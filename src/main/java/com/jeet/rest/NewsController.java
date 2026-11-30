package com.jeet.rest;

import com.jeet.broadcasting.eventModel.EventState;
import com.jeet.rest.requestbean.EventIdsRequest;
import com.jeet.rest.responserecord.news.ErrorResponse;
import com.jeet.rest.responserecord.news.InfoResponse;
import com.jeet.rest.responserecord.newsevents.NewsEventDetailsResponse;
import com.jeet.rest.responserecord.newsevents.NewsEventSummary;
import com.jeet.service.AccountService;
import com.jeet.service.NewsService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;

import java.util.List;
import java.util.function.IntFunction;

@RequestScoped
@Path("/rest")
public class NewsController {
    private static final Logger LOG = Logger.getLogger(NewsController.class);

    @Inject
    NewsService newsService;

    @Inject
    AccountService accounts;

    @Inject
    ApiResponseFactory responseFactory;

    @GET
    @Path("/news/{user}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getNewEventsForUser(@PathParam("user") String user) {
        List<EventState> events = newsService.getNewEventsForUser(user);

        if (events == null || events.isEmpty()) {
            return responseFactory.ok(new InfoResponse("No new event"));
        }
        return responseFactory.ok(events);
    }

    // ── News Events. The user always comes from the gateway-forwarded "user" header, never
    //    from the query or body. The details path must not run inside an outer transaction. ──

    @GET
    @Path("/news-events/summary")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getNewsEventsSummary(@HeaderParam("user") String user,
                                         @QueryParam("includeRead") boolean includeRead) {
        // Unread only unless includeRead=true.
        return withNewsUser(user, loginId -> responseFactory.ok(newsService.summary(loginId, includeRead)));
    }

    @POST
    @Path("/news-events/details")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response getNewsEventsDetails(@HeaderParam("user") String user, EventIdsRequest request) {
        if (request == null || request.eventIds() == null) {
            return invalid("invalid_body");
        }
        return withNewsUser(user, loginId -> {
            List<NewsEventSummary> events = newsService.findEventsForDetails(loginId, request.eventIds());
            NewsEventDetailsResponse details;
            try {
                details = newsService.details(events);
            } catch (RuntimeException e) {
                LOG.error("News event movie lookup failed", e);
                return responseFactory.error(Response.Status.BAD_GATEWAY, new ErrorResponse("lookup_failed"));
            }
            return responseFactory.ok(details);
        });
    }

    @POST
    @Path("/news-events/mark-read")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response markNewsEventsRead(@HeaderParam("user") String user, EventIdsRequest request) {
        if (request == null || request.eventIds() == null) {
            return invalid("invalid_body");
        }
        return withNewsUser(user, loginId -> responseFactory.ok(newsService.markRead(loginId, request.eventIds())));
    }

    @DELETE
    @Path("/news-events")
    @Produces(MediaType.APPLICATION_JSON)
    public Response deleteNewsEventMessage(@HeaderParam("user") String user,
                                           @QueryParam("eventId") int eventId) {
        // Idempotent: a missing or unknown eventId deletes nothing and is still 204.
        return withNewsUser(user, loginId -> {
            newsService.deleteMessage(loginId, eventId);
            return responseFactory.ok(null, Response.Status.NO_CONTENT);
        });
    }

    private Response withNewsUser(String user, IntFunction<Response> action) {
        try {
            int loginId = accounts.getUser(user).getId();
            if (loginId == 0) {
                return responseFactory.error(Response.Status.NOT_FOUND, new ErrorResponse("user_not_found"));
            }
            return action.apply(loginId);
        } catch (RuntimeException e) {
            LOG.error("News events database operation failed", e);
            return responseFactory.error(Response.Status.INTERNAL_SERVER_ERROR, new ErrorResponse("db_error"));
        }
    }

    private Response invalid(String code) {
        return responseFactory.error(Response.Status.BAD_REQUEST, new ErrorResponse(code));
    }
}
