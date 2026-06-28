package de.beierlein.hibiscusrevolut;

import de.willuhn.annotation.Lifecycle;
import de.willuhn.annotation.Lifecycle.Type;
import de.willuhn.jameica.hbci.SynchronizeOptions;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.synchronize.jobs.SynchronizeJob;
import de.willuhn.logging.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Lifecycle(Type.CONTEXT)
public class RevolutSynchronizeJobProviderKontoauszug implements RevolutSynchronizeJobProvider {

    @Override
    public List<SynchronizeJob> getSynchronizeJobs(Konto konto) {
        List<SynchronizeJob> jobs = new ArrayList<>();
        try {
            SynchronizeOptions options = new SynchronizeOptions(konto);
            if (options.getSyncKontoauszuege()) {
                RevolutSynchronizeJobKontoauszug job = new RevolutSynchronizeJobKontoauszug();
                job.setKonto(konto);
                jobs.add(job);
            }
        } catch (Exception e) {
            Logger.error("Fehler beim Erstellen des Revolut-Synchronisationsjobs", e);
        }
        return jobs;
    }

    @Override
    public List<Class<? extends SynchronizeJob>> getJobTypes() {
        return Collections.singletonList(RevolutSynchronizeJobKontoauszug.class);
    }

    @Override
    public boolean supports(Class<? extends SynchronizeJob> type, Konto konto) {
        return RevolutSynchronizeJobKontoauszug.class.isAssignableFrom(type);
    }

    @Override
    public int compareTo(Object other) {
        return 0;
    }
}
