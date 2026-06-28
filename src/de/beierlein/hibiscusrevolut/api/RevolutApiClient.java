package de.beierlein.hibiscusrevolut.api;

import de.willuhn.logging.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;

public class RevolutApiClient {

    private static final String PRODUCTION_BASE = "https://b2b.revolut.com/api/1.0";
    private static final String SANDBOX_BASE    = "https://sandbox-b2b.revolut.com/api/1.0";
    private static final String AUTH_URL_BASE   = "https://business.revolut.com/app-confirm";

    private final String baseUrl;
    private final HttpClient http;

    public RevolutApiClient(boolean sandbox) {
        this.baseUrl = sandbox ? SANDBOX_BASE : PRODUCTION_BASE;
        this.http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();
    }

    public RevolutApiClient() {
        this(false);
    }

    // -------------------------------------------------------------------------
    // OAuth helpers
    // -------------------------------------------------------------------------

    public static String buildAuthorizationUrl(String clientId, String redirectUri) {
        return AUTH_URL_BASE
            + "?client_id=" + encode(clientId)
            + "&redirect_uri=" + encode(redirectUri)
            + "&response_type=code"
            + "&scope=READ";
    }

    public RevolutToken exchangeCode(String clientId, String clientSecret,
                                     String code, String redirectUri) throws Exception {
        String body = "grant_type=authorization_code"
            + "&code=" + encode(code)
            + "&client_id=" + encode(clientId)
            + "&client_secret=" + encode(clientSecret)
            + "&redirect_uri=" + encode(redirectUri);
        return requestToken(body);
    }

    public RevolutToken refreshToken(String clientId, String clientSecret,
                                     String refreshToken) throws Exception {
        String body = "grant_type=refresh_token"
            + "&refresh_token=" + encode(refreshToken)
            + "&client_id=" + encode(clientId)
            + "&client_secret=" + encode(clientSecret);
        return requestToken(body);
    }

    private RevolutToken requestToken(String formBody) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + "/auth/token"))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(formBody))
            .timeout(Duration.ofSeconds(30))
            .build();

        String responseBody = send(req);
        JSONObject json = new JSONObject(responseBody);
        return RevolutToken.fromJson(json);
    }

    // -------------------------------------------------------------------------
    // Account Information
    // -------------------------------------------------------------------------

    public List<RevolutAccount> getAccounts(String accessToken) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + "/accounts"))
            .header("Authorization", "Bearer " + accessToken)
            .GET()
            .timeout(Duration.ofSeconds(30))
            .build();

        String responseBody = send(req);
        JSONArray arr = new JSONArray(responseBody);
        List<RevolutAccount> accounts = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            accounts.add(RevolutAccount.fromJson(arr.getJSONObject(i)));
        }
        return accounts;
    }

    // -------------------------------------------------------------------------
    // Transactions
    // -------------------------------------------------------------------------

    public List<RevolutTransaction> getTransactions(String accessToken, String accountId,
                                                     Date from, Date to) throws Exception {
        SimpleDateFormat sdf = isoFormat();
        String fromStr = sdf.format(from);
        String toStr   = sdf.format(to);

        String url = baseUrl + "/transactions"
            + "?from=" + encode(fromStr)
            + "&to=" + encode(toStr)
            + "&count=1000";

        HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .header("Authorization", "Bearer " + accessToken)
            .GET()
            .timeout(Duration.ofSeconds(30))
            .build();

        String responseBody = send(req);
        JSONArray arr = new JSONArray(responseBody);
        List<RevolutTransaction> txns = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            txns.add(RevolutTransaction.fromJson(arr.getJSONObject(i), accountId));
        }
        return txns;
    }

    // -------------------------------------------------------------------------
    // HTTP helper
    // -------------------------------------------------------------------------

    private String send(HttpRequest req) throws Exception {
        Logger.debug("Revolut API: " + req.method() + " " + req.uri());
        HttpResponse<String> resp;
        try {
            resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        } catch (IOException | InterruptedException e) {
            throw new Exception("HTTP request failed: " + e.getMessage(), e);
        }
        int status = resp.statusCode();
        if (status < 200 || status >= 300) {
            throw new Exception("Revolut API error " + status + ": " + resp.body());
        }
        return resp.body();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static SimpleDateFormat isoFormat() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        return sdf;
    }
}
