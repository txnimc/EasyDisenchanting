package toni.easydisenchanting;

import toni.easydisenchanting.foundation.config.AllConfigs;
import toni.easydisenchanting.platform.Platform;
import toni.easydisenchanting.playtest.PlaytestBoot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entry point. Every loader's entry class (platform/<loader>) calls {@link #init} first, on the client and on
 * a dedicated server. Keep loader-specific code out of here: ask {@link Platform#get()} for what differs.
 */
public final class EasyDisenchanting {
    public static final String MOD_ID = "easydisenchanting";
    public static final String NAME = "Easy Disenchanting";
    public static final Logger LOG = LoggerFactory.getLogger(NAME);

    private EasyDisenchanting() {
    }

    public static void init(Platform platform) {
        Platform.set(platform);
        PlaytestBoot.init();
        AllConfigs.register();
        LOG.info("{} loaded on {}", NAME, platform.loader());
    }
}
