package toni.easydisenchanting;

import toni.easydisenchanting.platform.Platform;

/** Client-only setup, called by each loader's client entry after {@link EasyDisenchanting#init}. Never runs on a dedicated server. */
public final class EasyDisenchantingClient {
    private EasyDisenchantingClient() {
    }

    public static void init() {
        EasyDisenchanting.LOG.info("{} client ready", EasyDisenchanting.NAME);
    }

}
