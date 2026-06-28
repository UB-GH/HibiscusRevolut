package de.beierlein.hibiscusrevolut.api;

import org.json.JSONObject;

public class RevolutToken {

    private final String accessToken;
    private final String refreshToken;
    private final long expiryTime; // System.currentTimeMillis() + expires_in * 1000

    public RevolutToken(String accessToken, String refreshToken, long expiresIn) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiryTime = System.currentTimeMillis() + (expiresIn * 1000L);
    }

    public static RevolutToken fromJson(JSONObject json) {
        String access = json.getString("access_token");
        String refresh = json.optString("refresh_token", "");
        long expiresIn = json.optLong("expires_in", 2592000L);
        return new RevolutToken(access, refresh, expiresIn);
    }

    public String getAccessToken()  { return accessToken; }
    public String getRefreshToken() { return refreshToken; }
    public long   getExpiryTime()   { return expiryTime; }

    public boolean isExpired() {
        return System.currentTimeMillis() >= expiryTime - 60_000L; // 1 minute buffer
    }
}
