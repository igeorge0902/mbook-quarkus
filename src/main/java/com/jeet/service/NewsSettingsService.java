package com.jeet.service;

import com.jeet.broadcasting.eventModel.NewsSettings;
import com.jeet.db.DAO;
import com.jeet.rest.responserecord.news.ScreenNewsResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class NewsSettingsService {
    @Inject
    DAO dao;

    public ScreenNewsResponse get(int loginId) {
        return new ScreenNewsResponse(isScreenNewsEnabled(loginId));
    }

    public ScreenNewsResponse put(int loginId, boolean enabled) {
        dao.upsertNewsScreening(loginId, enabled ? "yes" : "no");
        return new ScreenNewsResponse(enabled);
    }

    public boolean isScreenNewsEnabled(int loginsId) {
        NewsSettings settings = dao.findNewsSettings(loginsId);
        return settings != null && "yes".equals(settings.getNewsScreening());
    }
}
