package de.beierlein.hibiscusrevolut;

import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.datasource.rmi.DBService;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.messaging.ImportMessage;
import de.willuhn.jameica.hbci.messaging.SaldoMessage;
import de.willuhn.jameica.messaging.MessagingFactory;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.Umsatz;
import de.willuhn.logging.Logger;

import de.beierlein.hibiscusrevolut.api.RevolutAccount;
import de.beierlein.hibiscusrevolut.api.RevolutApiClient;
import de.beierlein.hibiscusrevolut.api.RevolutToken;
import de.beierlein.hibiscusrevolut.api.RevolutTransaction;

import java.awt.Desktop;
import java.net.URI;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;

class RevolutSyncService {

    private final Konto konto;

    RevolutSyncService(Konto konto) {
        this.konto = konto;
    }

    void sync() throws Exception {
        String clientId     = konto.getMeta("client_id", "");
        String clientSecret = konto.getMeta("client_secret", "");
        String redirectUri  = konto.getMeta("redirect_uri", "http://localhost");
        boolean sandbox     = "true".equalsIgnoreCase(konto.getMeta("sandbox", "false"));

        if (clientId.isEmpty() || clientSecret.isEmpty()) {
            throw new Exception(
                "Revolut-Konfiguration unvollständig. Bitte 'client_id' und 'client_secret' " +
                "in den Kontoeinstellungen unter 'Revolut Business' eintragen."
            );
        }

        RevolutApiClient api = new RevolutApiClient(sandbox);

        // ---- Step 1: exchange authorization code if present ----
        String authCode = konto.getMeta("auth_code", "");
        if (!authCode.isEmpty()) {
            Logger.info("Revolut: Tausche Autorisierungscode...");
            RevolutToken token = api.exchangeCode(clientId, clientSecret, authCode, redirectUri);
            storeToken(token);
            konto.setMeta("auth_code", "");
        }

        // ---- Step 2: ensure we have a token ----
        String accessToken  = konto.getMeta("revolut.access_token", "");
        String refreshToken = konto.getMeta("revolut.refresh_token", "");
        long   expiryTime   = parseLong(konto.getMeta("revolut.token_expiry", "0"));

        if (accessToken.isEmpty()) {
            openAuthorizationUrl(clientId, redirectUri);
            return;
        }

        // ---- Step 3: refresh token if expired ----
        if (expiryTime > 0 && System.currentTimeMillis() >= expiryTime - 60_000L) {
            if (refreshToken.isEmpty()) {
                konto.setMeta("revolut.access_token", "");
                throw new Exception(
                    "Revolut Access Token abgelaufen. Bitte Synchronisation erneut starten, " +
                    "um die Autorisierung zu erneuern."
                );
            }
            Logger.info("Revolut: Erneuere Access Token...");
            RevolutToken token = api.refreshToken(clientId, clientSecret, refreshToken);
            storeToken(token);
            accessToken = token.getAccessToken();
        }

        // ---- Step 4: resolve account ID ----
        String revolutAccountId = konto.getMeta("revolut_account_id", "");
        if (revolutAccountId.isEmpty()) {
            Logger.info("Revolut: Rufe Kontoliste ab...");
            List<RevolutAccount> accounts = api.getAccounts(accessToken);
            if (accounts.isEmpty()) {
                throw new Exception("Keine Revolut Business-Konten gefunden.");
            }
            RevolutAccount first = accounts.stream()
                .filter(RevolutAccount::isActive)
                .findFirst()
                .orElse(accounts.get(0));
            revolutAccountId = first.getId();
            konto.setMeta("revolut_account_id", revolutAccountId);
            Logger.info("Revolut: verwende Konto '" + first.getName() + "' (" + revolutAccountId + ")");
        }

        // ---- Step 5: fetch transactions ----
        Date fromDate = determineFromDate();
        Date toDate   = new Date();

        Logger.info("Revolut: Lade Transaktionen seit " + isoFormat().format(fromDate) + "...");
        List<RevolutTransaction> transactions = api.getTransactions(accessToken, revolutAccountId, fromDate, toDate);

        // ---- Step 6: import new transactions ----
        Set<String> existingGvCodes = loadExistingGvCodes(fromDate, toDate);
        DBService dbService = Settings.getDBService();

        int imported = 0;
        for (RevolutTransaction rt : transactions) {
            if (!rt.isCompleted())              continue;
            if (rt.getId() == null)             continue;
            if (existingGvCodes.contains(rt.getId())) continue;

            Umsatz umsatz = (Umsatz) dbService.createObject(Umsatz.class, null);
            umsatz.setKonto(konto);
            umsatz.setBetrag(rt.getAmount());
            umsatz.setDatum(rt.getCompletedAt());
            umsatz.setValuta(rt.getCompletedAt());
            umsatz.setZweck(rt.getDescription());
            if (!rt.getMerchantName().isEmpty()) {
                umsatz.setGegenkontoName(rt.getMerchantName());
            }
            umsatz.setGvCode(rt.getId());
            umsatz.store();

            MessagingFactory.getInstance().sendMessage(new ImportMessage(umsatz));
            imported++;
        }

        Logger.info("Revolut: " + imported + " neue Transaktionen importiert.");

        // ---- Step 7: update balance ----
        List<RevolutAccount> accounts = api.getAccounts(accessToken);
        for (RevolutAccount acc : accounts) {
            if (acc.getId().equals(revolutAccountId)) {
                konto.setSaldo(acc.getBalance());
                MessagingFactory.getInstance().sendMessage(new SaldoMessage(konto));
                break;
            }
        }

        // ---- Step 8: persist last-sync date ----
        konto.setMeta("revolut.last_sync_date", isoFormat().format(toDate));
    }

    // -------------------------------------------------------------------------

    private void storeToken(RevolutToken token) throws Exception {
        konto.setMeta("revolut.access_token",  token.getAccessToken());
        konto.setMeta("revolut.refresh_token", token.getRefreshToken());
        konto.setMeta("revolut.token_expiry",  String.valueOf(token.getExpiryTime()));
    }

    private void openAuthorizationUrl(String clientId, String redirectUri) throws Exception {
        String authUrl = RevolutApiClient.buildAuthorizationUrl(clientId, redirectUri);
        Logger.info("Revolut OAuth URL: " + authUrl);
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(authUrl));
            }
        } catch (Exception e) {
            Logger.warn("Browser konnte nicht geöffnet werden: " + e.getMessage());
        }
        throw new Exception(
            "Revolut-Autorisierung erforderlich!\n\n" +
            "1. Ein Browser-Fenster wurde geöffnet. Falls nicht, bitte manuell öffnen:\n   " + authUrl + "\n\n" +
            "2. Autorisieren Sie den Zugriff in Revolut Business.\n" +
            "3. Kopieren Sie den 'code'-Parameter aus der Redirect-URL.\n" +
            "4. Tragen Sie diesen Code in das Feld 'auth_code' in den Kontoeinstellungen ein.\n" +
            "5. Synchronisation erneut starten."
        );
    }

    private Date determineFromDate() throws Exception {
        String lastSync = konto.getMeta("revolut.last_sync_date", "");
        if (!lastSync.isEmpty()) {
            try { return isoFormat().parse(lastSync); }
            catch (Exception e) {
                Logger.warn("Ungültiges last_sync_date, verwende 90 Tage: " + e.getMessage());
            }
        }
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, -90);
        return cal.getTime();
    }

    @SuppressWarnings("unchecked")
    private Set<String> loadExistingGvCodes(Date from, Date to) throws Exception {
        Set<String> codes = new HashSet<>();
        DBIterator iter = konto.getUmsaetze(from, to);
        while (iter.hasNext()) {
            String gvCode = ((Umsatz) iter.next()).getGvCode();
            if (gvCode != null && !gvCode.isEmpty()) codes.add(gvCode);
        }
        return codes;
    }

    private static SimpleDateFormat isoFormat() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        return sdf;
    }

    private static long parseLong(String s) {
        try { return Long.parseLong(s); } catch (NumberFormatException e) { return 0L; }
    }
}
