package de.rolandsw.schedulemc.towing;

import de.rolandsw.schedulemc.player.ServiceContact;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Registry for towing service contacts and NPCs
 * Manages predefined towing service contacts that appear in player's contact apps
 */
public class TowingServiceRegistry {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final List<ServiceContact> REGISTERED_SERVICES = new CopyOnWriteArrayList<>();

    /**
     * Initialize default towing service contacts
     * Call this during server startup
     */
    public static void initializeDefaultServices() {
        // ADAC-style towing service (Pannenhilfe)
        ServiceContact adac = new ServiceContact(
            "towing_adac",
            "ADAC Pannenhilfe",
            ServiceContact.ServiceType.TOWING
        );
        REGISTERED_SERVICES.add(adac);

        // Alternative towing service
        ServiceContact cityTow = new ServiceContact(
            "towing_city",
            "Stadtabschleppdienst",
            ServiceContact.ServiceType.TOWING
        );
        REGISTERED_SERVICES.add(cityTow);

        LOGGER.info("Initialized {} towing service contacts", REGISTERED_SERVICES.size());
    }

}
