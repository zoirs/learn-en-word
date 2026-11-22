package com.zoirs.learn_en_word.req;

public record InitSessionReq(
        String userId, String fireBaseToken, Integer timezoneOffset, Integer dailyNotifications,
        String languageLearning, String languageNative, String languageLevel
) {
    public InitSessionReq(String userId, String fireBaseToken, Integer timezoneOffset, Integer dailyNotifications) {
        this(userId, fireBaseToken, timezoneOffset, dailyNotifications, null, null, null);
    }
}
