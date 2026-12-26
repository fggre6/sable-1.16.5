package dev.ryanhcode.sable;

import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.index.SableTags;
import dev.ryanhcode.sable.network.tcp.SableTCPPackets;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

public final class Sable {

    public static final String MOD_NAME = "Sable";
    public static final String MOD_ID = "sable";

    public static final String ISSUE_TRACKER_URL = "https://github.com/ryanhcode/sable/issues";

    public static final Logger LOGGER = LogManager.getLogger(MOD_NAME);

    public static SableCompanion HELPER = new ActiveSableCompanion();

    public static void init() {
        // Register network packets before any sub-level code tries to send them
        SableTCPPackets.init();
        // Initialize tags (triggers static initialization of SableTags class)
        SableTags.register();
        LOGGER.info("{} loaded!", MOD_NAME);
        // 双保险：确保即使 log4j 级别不对也能看到输出
        System.out.println("[SABLE] Sable mod init() called! Version=" + MOD_NAME);
        dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("INIT", "Sable.init() called");
    }

    /**
     * Initializes default settings for a sub-level container.
     * Called when a new container is created for a level.
     *
     * @param level The level the container is for
     * @param container The container to initialize
     */
    public static void defaultSubLevelContainerInitializer(final World level, final SubLevelContainer container) {
        // Default initialization - can be extended by platform-specific code
        LOGGER.debug("Initializing sub-level container for {}", level.dimension().location());

        if (container instanceof ServerSubLevelContainer) {
            final ServerSubLevelContainer serverContainer = (ServerSubLevelContainer) container;
            final ServerWorld serverLevel = serverContainer.getLevel();

            // Give the container a physics system
            final SubLevelPhysicsSystem physicsSystem = new SubLevelPhysicsSystem(serverLevel);
            physicsSystem.initialize();
            serverContainer.takePhysicsSystem(physicsSystem);
            serverContainer.addObserver(physicsSystem);

            // Give the container a tracking system for syncing sub-levels to clients
            final dev.ryanhcode.sable.sublevel.system.SubLevelTrackingSystem trackingSystem = new dev.ryanhcode.sable.sublevel.system.SubLevelTrackingSystem(serverLevel);
            serverContainer.addObserver(trackingSystem);
            dev.ryanhcode.sable.sublevel.debug.SubLevelDebugLog.log("INIT", "SubLevelTrackingSystem registered for %s", serverLevel.dimension().location());
        }
    }

    /**
     * @param path the path to the resource
     * @return a {@link ResourceLocation} with a {@link Sable#MOD_ID} namespace
     */
    public static ResourceLocation sablePath(final String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    private static final List<String> WITTIER_COMMENTS = Arrays.asList(
            "Hi. I'm Sable and I dislike float casts",
            "*plays dead*",
            "It wasn't me (it probably was)",
            "Lets see if this is repro or cosmic radiation",
            "What did you do",
            "ooprs",
            "dude... thats so mossed up...",
            "What is this thing",
            "I am capable of so much more than being a crash log. There has to be more to this world.",
            "tfw no sable gf",
            "someone please advice devs that pancakes are serve"
    );

    private static String getWittierComment() {
        try {
            long millis = System.currentTimeMillis();
            if (LocalDate.now().getDayOfWeek() == DayOfWeek.SUNDAY && millis % 2 == 0) {
                return "It's sable sunday";
            }
            return WITTIER_COMMENTS.get((int) (millis % WITTIER_COMMENTS.size()));
        } catch (final Throwable t) {
            return "Wittier comment unavailable :(";
        }
    }

    public static String getCrashHeader() {
        return "\n// " + getWittierComment() +
                "\nPlease make sure this issue is not caused by Sable before reporting it to other mod authors." +
                "\nIf you cannot reproduce it without Sable, file a report on the issue tracker" +
                "\n" + ISSUE_TRACKER_URL +
                "\n";
    }
}
