package toni.easydisenchanting.foundation.config;

import toni.easydisenchanting.EasyDisenchanting;
import toni.lib.config.ConfigBase;
import toni.lib.config.ConfigType;

/** config/easydisenchanting-common.toml, read and written by TxniLib's ConfigBase. */
public class AllConfigs {
    private static CCommon common;

    public static CCommon common() {
        return common;
    }

    public static void register() {
        if (common == null) common = ConfigBase.register(EasyDisenchanting.MOD_ID, ConfigType.COMMON, CCommon::new);
    }
}
