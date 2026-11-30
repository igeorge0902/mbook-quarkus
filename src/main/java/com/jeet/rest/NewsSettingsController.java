package com.jeet.rest;

import com.jeet.rest.requestbean.ScreenNewsRequest;
import com.jeet.rest.responserecord.news.ErrorResponse;
import com.jeet.service.AccountService;
import com.jeet.service.NewsSettingsService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;

import java.util.function.IntFunction;

@RequestScoped
@Path("/rest/news-settings/screen")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class NewsSettingsController {
    private static final Logger LOG = Logger.getLogger(NewsSettingsController.class);

    @Inject
    AccountService accounts;

    @Inject
    NewsSettingsService settings;

    @Inject
    ApiResponseFactory responses;

    @GET
    public Response get(@HeaderParam("user") String user) {
        return withUser(user, loginId -> responses.ok(settings.get(loginId)));
    }

    @PUT
    public Response put(@HeaderParam("user") String user, ScreenNewsRequest request) {
        if (request == null || request.enabled() == null) {
            return invalidBody();
        }
        // Ownership fields in the body are intentionally ignored.
        return withUser(user, loginId -> responses.ok(settings.put(loginId, request.enabled())));
    }

    private Response invalidBody() {
        return responses.error(Response.Status.BAD_REQUEST, new ErrorResponse("invalid_body"));
    }

    private Response withUser(String user, IntFunction<Response> action) {
        try {
            int loginId = accounts.getUser(user).getId();
            if (loginId == 0) {
                return responses.error(Response.Status.NOT_FOUND, new ErrorResponse("user_not_found"));
            }
            return action.apply(loginId);
        } catch (RuntimeException e) {
            LOG.error("News settings lookup failed", e);
            return responses.error(Response.Status.INTERNAL_SERVER_ERROR, new ErrorResponse("db_error"));
        }
    }
}
