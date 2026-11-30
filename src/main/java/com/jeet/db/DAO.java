package com.jeet.db;

import com.jeet.api.Devices;
import com.jeet.api.Logins;
import com.jeet.api.Tokens;
import com.jeet.broadcasting.eventModel.AddMovie;
import com.jeet.broadcasting.eventModel.EventState;
import com.jeet.broadcasting.eventModel.NewsSettings;
import com.jeet.logging.LogLevel;
import com.jeet.logging.ObservedLog;
import com.jeet.rest.responserecord.newsevents.NewsEventSummary;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import org.hibernate.Session;
import org.hibernate.query.Query;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@ApplicationScoped
public class DAO {

    static final String STATE_UNREAD = "unread";
    static final String STATE_READ = "read";
    private static final List<String> READ_OR_UNREAD = List.of(STATE_UNREAD, STATE_READ);
    // Stored createdAt is UTC; expose it as an ISO-8601 instant with a Z suffix (second precision).
    private static final DateTimeFormatter EVENT_CREATED_AT = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss'Z'");

    @Inject
    Session session;  // Quarkus-managed Hibernate session

    // includeArgs intentionally omitted (default false): sole param is uuid — SEC-001
    @ObservedLog(category = "LOG-ENTITY", level = LogLevel.INFO)
    @Transactional
    public List<Devices> getDevices(String uuid) {
        String hql = "from Devices where uuid = :mUuid";
        List<Devices> list = session.createQuery(hql, Devices.class)
                .setParameter("mUuid", uuid)
                .getResultList();

        if (list.isEmpty()) {
            Devices dev = new Devices();
            dev.setDevice("The user does not have devices");
            dev.setId(0);
            dev.setUuid(uuid);
            list.add(dev);
        }
        return list;
    }

    @ObservedLog(category = "LOG-ENTITY", level = LogLevel.INFO, includeArgs = true)
    @Transactional
    public Logins getUser(String user) {
        String hql = "from Logins where user = :mUser";
        Logins result = session.createQuery(hql, Logins.class)
                .setParameter("mUser", user)
                .uniqueResult();

        if (result == null) {
            Logins ls = new Logins();
            ls.setId(0);
            ls.setUser(user);
            ls.setUuid("no UUID");
            ls.setEmail("no email");
            return ls;
        }
        return result;
    }

    @ObservedLog(category = "LOG-ENTITY", level = LogLevel.DEBUG)
    @Transactional
    public int getNewUser(String newuser) {
        String hql = "from Logins where user like :mUser";
        List<Logins> list = session.createQuery(hql, Logins.class)
                .setParameter("mUser", newuser + "%")
                .getResultList();
        return list.size();
    }

    @ObservedLog(category = "LOG-ENTITY", level = LogLevel.DEBUG)
    @Transactional
    public int getNewEmail(String newemail) {
        String hql = "from Logins where email like :mEmail";
        List<Logins> list = session.createQuery(hql, Logins.class)
                .setParameter("mEmail", newemail + "%")
                .getResultList();
        return list.size();
    }

    // includeArgs intentionally omitted (default false): sole param is uuid — SEC-001
    @ObservedLog(category = "LOG-ENTITY", level = LogLevel.DEBUG)
    @Transactional
    public Logins getUuid(String uuid) {
        String hql = "from Logins where uuid = :mUuid";
        return session.createQuery(hql, Logins.class)
                .setParameter("mUuid", uuid)
                .uniqueResult();
    }

    // includeArgs intentionally omitted (default false): sole param is a token — SEC-001
    @ObservedLog(category = "LOG-ENTITY", level = LogLevel.DEBUG)
    @Transactional
    public Tokens getToken(String token1) {
        String hql = "from Tokens where token1 = :mToken1";
        return session.createQuery(hql, Tokens.class)
                .setParameter("mToken1", token1)
                .uniqueResult();
    }

    // includeArgs intentionally omitted (default false): sole param is a token — SEC-001
    @ObservedLog(category = "LOG-ENTITY", level = LogLevel.DEBUG)
    @Transactional
    public Tokens getToken2(String token1) {
        String hql = "from Tokens where token1 = :mToken1";
        return session.createQuery(hql, Tokens.class)
                .setParameter("mToken1", token1)
                .uniqueResult();
    }

    @ObservedLog(category = "LOG-HIBERNATE-TX", level = LogLevel.INFO)
    @Transactional
    public void saveNewEvent(AddMovie newMovie) {
        // Load every settings row (not only "yes") so a duplicate owner cannot be hidden by the filter.
        List<NewsSettings> settings = session.createQuery(
                "select n from NewsSettings n join fetch n.user", NewsSettings.class
        ).getResultList();

        session.persist(newMovie);
        Set<Integer> owners = new HashSet<>();
        for (NewsSettings setting : settings) {
            Logins owner = setting.getUser(); // managed existing login
            if (!owners.add(owner.getId())) {
                throw new IllegalStateException("Duplicate news-settings owner");
            }
            if ("yes".equals(setting.getNewsScreening())) {
                EventState state = new EventState();
                state.setEvent(newMovie);
                state.setLogins(owner);
                state.setState(STATE_UNREAD);
                session.persist(state);
            }
        }
    }

    @ObservedLog(category = "LOG-HIBERNATE-TX", level = LogLevel.INFO)
    @Transactional
    public void saveNewEventState(AddMovie newMovie) {
        session.persist(newMovie);
    }

    @ObservedLog(category = "LOG-ENTITY", level = LogLevel.INFO)
    @Transactional
    public List<EventState> getNewEventsForUser(String user) {
        String hql = "select es from EventState es join es.logins lo " +
                "where lo.user = :mUser and es.state = 'unread'";
        return session.createQuery(hql, EventState.class)
                .setParameter("mUser", user)
                .getResultList();
    }

    // ── News Events (HTTP): user-scoped, materialized DTOs, ordered by eventId ──

    private static final String NEWS_EVENTS_FOR_USER_HQL =
            "select es from EventState es join fetch es.event e join es.logins lo "
                    + "where lo.id = :loginId and es.state in :states ";

    /**
     * Summary collection for the session-derived login. {@code includeRead=false} selects only
     * {@code unread} states; {@code true} selects both {@code unread} and {@code read}.
     */
    @ObservedLog(category = "LOG-ENTITY", level = LogLevel.INFO)
    @Transactional
    public List<NewsEventSummary> findNewsEventSummariesForUser(int loginId, boolean includeRead) {
        return session.createQuery(NEWS_EVENTS_FOR_USER_HQL + "order by e.id", EventState.class)
                .setParameter("loginId", loginId)
                .setParameter("states", includeRead ? READ_OR_UNREAD : List.of(STATE_UNREAD))
                .getResultList().stream()
                .map(this::mapToNewsEventSummary)
                .toList();
    }

    /**
     * Details collection: the requested events for which the login still has a read or unread
     * state, as one ordered list materialized inside this transaction.
     */
    @ObservedLog(category = "LOG-ENTITY", level = LogLevel.INFO)
    @Transactional
    public List<NewsEventSummary> findNewsEventsForUser(int loginId, List<Integer> eventIds) {
        return session.createQuery(
                        NEWS_EVENTS_FOR_USER_HQL + "and e.id in :eventIds order by e.id", EventState.class)
                .setParameter("loginId", loginId)
                .setParameter("states", READ_OR_UNREAD)
                .setParameter("eventIds", eventIds)
                .getResultList().stream()
                .map(this::mapToNewsEventSummary)
                .toList();
    }

    /** Marks only this login's matching unread states read; returns the unread → read transitions. */
    @ObservedLog(category = "LOG-HIBERNATE-TX", level = LogLevel.INFO)
    @Transactional
    public int markNewsEventsRead(int loginId, List<Integer> eventIds) {
        return session.createMutationQuery(
                        "update EventState es set es.state = :read "
                                + "where es.logins.id = :loginId and es.event.id in :eventIds "
                                + "and es.state = :unread")
                .setParameter("read", STATE_READ)
                .setParameter("unread", STATE_UNREAD)
                .setParameter("loginId", loginId)
                .setParameter("eventIds", eventIds)
                .executeUpdate();
    }

    /** Removes only this login's state for the event; the shared event row is never deleted. */
    @ObservedLog(category = "LOG-HIBERNATE-TX", level = LogLevel.INFO)
    @Transactional
    public int deleteMessageForUser(int loginId, int eventId) {
        return session.createMutationQuery(
                        "delete from EventState es "
                                + "where es.logins.id = :loginId and es.event.id = :eventId")
                .setParameter("loginId", loginId)
                .setParameter("eventId", eventId)
                .executeUpdate();
    }

    private NewsEventSummary mapToNewsEventSummary(EventState state) {
        AddMovie event = state.getEvent();
        return new NewsEventSummary(
                event.getId(),
                state.getState(),
                event.eventType,
                EVENT_CREATED_AT.format(event.createdAt.atOffset(ZoneOffset.UTC)),
                event.getMovie(),
                event.getVenue(),
                event.getScreeningId(),
                event.getScreeningDatesId(),
                event.getDate());
    }

    @Transactional
    public NewsSettings findNewsSettings(int loginsId) {
        return session.createQuery(
                        "from NewsSettings n where n.user.id = :id", NewsSettings.class)
                .setParameter("id", loginsId)
                .uniqueResult();
    }

    // A separate DAO transaction completes before the service reports success.
    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public void upsertNewsScreening(int loginsId, String yesNo) {
        // Lock the owner even when no settings row exists, serializing first upserts.
        Logins owner = session.find(Logins.class, loginsId, LockModeType.PESSIMISTIC_WRITE);
        NewsSettings settings = session.createQuery(
                        "from NewsSettings n where n.user.id = :id", NewsSettings.class)
                .setParameter("id", loginsId)
                .uniqueResult();
        if (settings == null) {
            settings = new NewsSettings();
            settings.setUser(owner);
            settings.newsScreening = yesNo;
            session.persist(settings);
        } else {
            settings.newsScreening = yesNo;
        }
        // Flush/commit errors propagate through the transaction interceptor.
        session.flush();
    }
}
