package de.beierlein.hibiscusrevolut;

import de.willuhn.jameica.hbci.synchronize.jobs.SynchronizeJobKontoauszug;

public class RevolutSynchronizeJobKontoauszug
    extends SynchronizeJobKontoauszug
    implements RevolutSynchronizeJob {
    // All required methods are inherited from SynchronizeJobKontoauszug / AbstractSynchronizeJob.
    // The actual synchronisation logic lives in RevolutSyncService, invoked via RevolutJobGroup.
}
