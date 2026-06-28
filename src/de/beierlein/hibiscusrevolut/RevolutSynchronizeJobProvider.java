package de.beierlein.hibiscusrevolut;

import de.willuhn.jameica.hbci.synchronize.SynchronizeJobProvider;

/**
 * Marker interface that scopes SynchronizeJobProvider discovery to this plugin.
 * AbstractSynchronizeBackend uses this type to find only our providers.
 */
public interface RevolutSynchronizeJobProvider extends SynchronizeJobProvider {
}
