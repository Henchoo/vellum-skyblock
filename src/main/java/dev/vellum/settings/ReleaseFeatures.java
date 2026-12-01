package dev.vellum.settings;

import dev.vellum.chatcopy.ChatCopyOption;
import java.util.Set;

final class ReleaseFeatures {
    private static final Set<ChatCopyOption> M7_FEATURES = Set.of(ChatCopyOption.GLOWING_DRAGONS,
            ChatCopyOption.DRAGON_AIM_WAYPOINTS, ChatCopyOption.ARROW_STACK_WAYPOINTS);

    private ReleaseFeatures() {}

    static boolean includes(String version, Enum<?> option) {
        return version.equals("0.1.1") && (M7_FEATURES.contains(option) || option == ChatCopyOption.ALWAYS_NIGHT);
    }
}
