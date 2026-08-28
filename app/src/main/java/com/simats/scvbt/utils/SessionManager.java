package com.simats.scvbt.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.simats.scvbt.models.UserRole;
import com.simats.scvbt.network.AuthSession;

public final class SessionManager {
    private static final String PREF = "scvbt_session";
    private static final String ACCESS = "access_token";
    private static final String REFRESH = "refresh_token";
    private static final String EXPIRES = "expires_at";

    public static synchronized void save(Context context, AuthSession session) {
        SecureTokenStore secure = new SecureTokenStore(context);
        secure.put(ACCESS, session.accessToken);
        secure.put(REFRESH, session.refreshToken);
        preferences(context).edit()
                .putLong(EXPIRES, session.expiresAtEpochSeconds)
                .putString("user_id", session.userId)
                .putString("full_name", session.fullName)
                .putString("email", session.email)
                .putString("role", session.role.name())
                .commit();
    }

    public static String accessToken(Context context) { return new SecureTokenStore(context).get(ACCESS); }
    public static String refreshToken(Context context) { return new SecureTokenStore(context).get(REFRESH); }
    public static boolean hasSession(Context context) {
        if (refreshToken(context) == null) return false;
        String value = preferences(context).getString("role", null);
        try { UserRole.valueOf(value == null ? "" : value); return true; }
        catch (IllegalArgumentException exception) { clear(context); return false; }
    }
    public static boolean accessTokenFresh(Context context) {
        return accessToken(context) != null
                && preferences(context).getLong(EXPIRES, 0) > System.currentTimeMillis() / 1000L + 30;
    }
    public static UserRole role(Context context) {
        try { return UserRole.valueOf(preferences(context).getString("role", UserRole.STUDENT.name())); }
        catch (IllegalArgumentException exception) { return UserRole.STUDENT; }
    }
    public static String fullName(Context context) { return preferences(context).getString("full_name", ""); }
    public static boolean onboardingComplete(Context context) { return preferences(context).getBoolean("onboarding_complete", false); }
    public static void setOnboardingComplete(Context context) { preferences(context).edit().putBoolean("onboarding_complete", true).apply(); }
    public static synchronized void clear(Context context) {
        boolean onboarding = onboardingComplete(context);
        new SecureTokenStore(context).clear();
        preferences(context).edit().clear().putBoolean("onboarding_complete", onboarding).commit();
    }
    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }
    private SessionManager() {}
}
