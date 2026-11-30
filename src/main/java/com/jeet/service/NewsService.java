package com.jeet.service;

import com.jeet.broadcasting.eventModel.AddMovie;
import com.jeet.broadcasting.eventModel.EventState;
import com.jeet.client.MbooksNewsEventsClient;
import com.jeet.db.DAO;
import com.jeet.rest.requestbean.NewsEventLookupRequest;
import com.jeet.rest.responserecord.newsevents.NewsEventDetails;
import com.jeet.rest.responserecord.newsevents.NewsEventDetailsResponse;
import com.jeet.rest.responserecord.newsevents.NewsEventScreeningDetails;
import com.jeet.rest.responserecord.newsevents.NewsEventSummariesResponse;
import com.jeet.rest.responserecord.newsevents.NewsEventSummary;
import com.jeet.rest.responserecord.newsevents.NewsEventsMarkReadResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.util.List;
import java.util.Map;

@ApplicationScoped
public class NewsService {
    @Inject
    DAO dao;

    @Inject
    @RestClient
    MbooksNewsEventsClient mbooksClient;

    public List<EventState> getNewEventsForUser(String user) {
        return dao.getNewEventsForUser(user);
    }

    @Transactional
    public void saveNewEvent(AddMovie event) {
        dao.saveNewEvent(event); // event + subscriber states; no network call here
    }

    // Each DAO call owns its transaction; no transaction spans the mbooks lookup.

    public NewsEventSummariesResponse summary(int loginId, boolean includeRead) {
        return new NewsEventSummariesResponse(dao.findNewsEventSummariesForUser(loginId, includeRead));
    }

    public List<NewsEventSummary> findEventsForDetails(int loginId, List<Integer> eventIds) {
        return dao.findNewsEventsForUser(loginId, eventIds);
    }

    public NewsEventDetailsResponse details(List<NewsEventSummary> events) {
        // Only the lookup IDs are filtered; "deleted" events are never looked up.
        List<String> screeningDateIds = events.stream()
                .filter(event -> !"deleted".equals(event.eventType()))
                .map(NewsEventSummary::screeningDatesId)
                .distinct()
                .toList();

        Map<String, NewsEventScreeningDetails> matchesById = screeningDateIds.isEmpty()
                ? Map.of()
                : mbooksClient.findMoviesForScreeningDates(new NewsEventLookupRequest(screeningDateIds))
                        .matchesById();

        List<NewsEventDetails> eventDetails = events.stream()
                .map(event -> {
                    NewsEventScreeningDetails item = "deleted".equals(event.eventType())
                            ? null : matchesById.get(event.screeningDatesId());
                    return new NewsEventDetails(event.eventId(), event.movie(), event.date(), event.venue(),
                            event.screeningId(), event.screeningDatesId(), event.eventType(),
                            item == null ? null : item.movieDetails());
                })
                .toList();
        return new NewsEventDetailsResponse(eventDetails);
    }

    public NewsEventsMarkReadResponse markRead(int loginId, List<Integer> eventIds) {
        return new NewsEventsMarkReadResponse(dao.markNewsEventsRead(loginId, eventIds));
    }

    public void deleteMessage(int loginId, int eventId) {
        dao.deleteMessageForUser(loginId, eventId);
    }
}
