package de.beierlein.hibiscusrevolut.api;

import org.json.JSONObject;

public class RevolutAccount {

    private final String id;
    private final String name;
    private final double balance;
    private final String currency;
    private final String state;

    private RevolutAccount(String id, String name, double balance, String currency, String state) {
        this.id       = id;
        this.name     = name;
        this.balance  = balance;
        this.currency = currency;
        this.state    = state;
    }

    public static RevolutAccount fromJson(JSONObject json) {
        return new RevolutAccount(
            json.optString("id"),
            json.optString("name"),
            json.optDouble("balance", 0.0),
            json.optString("currency"),
            json.optString("state")
        );
    }

    public String getId()       { return id; }
    public String getName()     { return name; }
    public double getBalance()  { return balance; }
    public String getCurrency() { return currency; }
    public String getState()    { return state; }

    public boolean isActive() {
        return "active".equalsIgnoreCase(state);
    }
}
