package de.beierlein.hibiscusrevolut.api;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.TimeZone;

public class RevolutTransaction {

    private final String id;
    private final String type;
    private final String state;
    private final Date createdAt;
    private final Date completedAt;

    // From the first matching leg
    private final double amount;
    private final String currency;
    private final String description;
    private final String merchantName;

    private RevolutTransaction(String id, String type, String state,
                                Date createdAt, Date completedAt,
                                double amount, String currency,
                                String description, String merchantName) {
        this.id           = id;
        this.type         = type;
        this.state        = state;
        this.createdAt    = createdAt;
        this.completedAt  = completedAt;
        this.amount       = amount;
        this.currency     = currency;
        this.description  = description;
        this.merchantName = merchantName;
    }

    public static RevolutTransaction fromJson(JSONObject json, String accountId) {
        SimpleDateFormat sdf = isoFormat();

        Date createdAt   = parseDate(sdf, json.optString("created_at"));
        Date completedAt = parseDate(sdf, json.optString("completed_at"));

        double amount      = 0;
        String currency    = "";
        String description = json.optString("reference", "");
        String merchant    = "";

        JSONArray legs = json.optJSONArray("legs");
        if (legs != null) {
            for (int i = 0; i < legs.length(); i++) {
                JSONObject leg = legs.getJSONObject(i);
                String legAccountId = leg.optString("account_id");
                // If accountId is empty, use the first leg; otherwise match it
                if (accountId == null || accountId.isEmpty() || accountId.equals(legAccountId)) {
                    amount      = leg.optDouble("amount", 0);
                    currency    = leg.optString("currency");
                    description = leg.optString("description", description);
                    JSONObject cpty = leg.optJSONObject("counterparty");
                    if (cpty != null) {
                        merchant = cpty.optString("name", "");
                    }
                    break;
                }
            }
        }

        return new RevolutTransaction(
            json.optString("id"),
            json.optString("type"),
            json.optString("state"),
            createdAt, completedAt,
            amount, currency, description, merchant
        );
    }

    private static SimpleDateFormat isoFormat() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        return sdf;
    }

    private static Date parseDate(SimpleDateFormat sdf, String raw) {
        if (raw == null || raw.isEmpty()) return null;
        try {
            // Handle both millisecond and second precision
            String normalised = raw.length() == 20
                ? raw.replace("Z", ".000Z")
                : raw;
            return sdf.parse(normalised);
        } catch (ParseException e) {
            return null;
        }
    }

    public String getId()           { return id; }
    public String getType()         { return type; }
    public String getState()        { return state; }
    public Date   getCreatedAt()    { return createdAt; }
    public Date   getCompletedAt()  { return completedAt != null ? completedAt : createdAt; }
    public double getAmount()       { return amount; }
    public String getCurrency()     { return currency; }
    public String getDescription()  { return description; }
    public String getMerchantName() { return merchantName; }

    public boolean isCompleted() {
        return "completed".equalsIgnoreCase(state);
    }
}
