package toni.easydisenchanting.platform.fabric;

//? fabric {
import toni.easydisenchanting.EasyDisenchantingClient;
import net.fabricmc.api.ClientModInitializer;

public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EasyDisenchantingClient.init();
    }
}
//?}
