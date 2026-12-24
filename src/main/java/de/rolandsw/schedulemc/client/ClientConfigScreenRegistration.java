package de.rolandsw.schedulemc.client;

import de.rolandsw.schedulemc.client.gui.ConfigScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

/**
 * Meldet das Einstellungsfenster an. Eigene Klasse, weil die Hauptklasse der Mod auch auf einem
 * dedizierten Server geladen wird: dort darf sie keine Fensterklassen beruehren.
 */
@OnlyIn(Dist.CLIENT)
public final class ClientConfigScreenRegistration {

    private ClientConfigScreenRegistration() {
    }

    public static void register(ModLoadingContext context) {
        context.registerExtensionPoint(
            ConfigScreenHandler.ConfigScreenFactory.class,
            () -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, screen) -> new ConfigScreen(screen)));
    }
}
