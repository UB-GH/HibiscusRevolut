package de.beierlein.hibiscusrevolut;

import de.willuhn.jameica.plugin.AbstractPlugin;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;

public class Plugin extends AbstractPlugin {

    @Override
    public void init() throws ApplicationException {
        Logger.info("HibiscusRevolut " + Version.VERSION + " initialized");
    }

    @Override
    public void shutDown() {
        Logger.info("HibiscusRevolut shut down");
    }
}
