package de.beierlein.hibiscusrevolut;

import de.willuhn.annotation.Lifecycle;
import de.willuhn.annotation.Lifecycle.Type;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.synchronize.AbstractSynchronizeBackend;
import de.willuhn.logging.Logger;

import java.util.Arrays;
import java.util.List;

@Lifecycle(Type.CONTEXT)
public class RevolutSynchronizeBackend extends AbstractSynchronizeBackend<RevolutSynchronizeJobProvider> {

    @Override
    public String getName() {
        return "Revolut Business";
    }

    @Override
    protected Class<RevolutSynchronizeJobProvider> getJobProviderInterface() {
        return RevolutSynchronizeJobProvider.class;
    }

    @Override
    protected JobGroup createJobGroup(Konto konto) {
        return new RevolutJobGroup(konto);
    }

    @Override
    public List<String> getPropertyNames(Konto konto) {
        return Arrays.asList(
            "client_id",
            "client_secret",
            "redirect_uri",
            "revolut_account_id",
            "auth_code",
            "sandbox"
        );
    }

    // -------------------------------------------------------------------------
    // Inner JobGroup — sync() is called by the framework for each account
    // -------------------------------------------------------------------------

    private class RevolutJobGroup extends JobGroup {

        RevolutJobGroup(Konto konto) {
            super(konto);
        }

        @Override
        protected void sync() throws Exception {
            if (jobs == null || jobs.isEmpty()) return;

            boolean hasKontoauszug = jobs.stream()
                .anyMatch(j -> j instanceof RevolutSynchronizeJobKontoauszug);

            if (!hasKontoauszug) return;

            checkInterrupted();

            Konto konto = getKonto();
            Logger.info("Revolut: Synchronisierung von Konto '" + konto.getBezeichnung() + "'");
            new RevolutSyncService(konto).sync();
        }
    }
}
