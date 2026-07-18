/*
 * MiniGamesBox - Library box with massive content that could be seen as minigames core.
 * Copyright (C) 2026 Plugily Projects - maintained by Tigerpanzer_02 and contributors
 *
 * Genesiverse Club patch: correctly map year-based Paper versions (26.1.2 → minor=26, patch=1)
 * so the plugin does not fall back to v0_0_0 and refuse to start.
 */

package plugily.projects.murdermystery.minigamesbox.classic.utils.version;

import org.bukkit.Bukkit;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ServerVersion {

    public Version getVersion() {
        return Version.getCurrent();
    }

    public enum Version {
        v0_0_0(0, 0),
        v1_8_8(8, 4),
        v1_9(9, 4),
        v1_10(10, 2),
        v1_11(11, 0),
        v1_12(12, 0),
        v1_13(13, 1),
        v1_14(14, 0),
        v1_15(15, 0),
        v1_16(16, 0),
        v1_17(17, 0),
        v1_18(18, 0),
        v1_19(19, 0),
        v1_20(20, 0),
        v1_21(21, 0),
        v26_1(26, 0);

        private static Version current;
        private final int minor;
        private final int minPatch;

        Version(int minor, int minPatch) {
            this.minor = minor;
            this.minPatch = minPatch;
        }

        public int getMinor() {
            return this.minor;
        }

        public int getMinPatch() {
            return this.minPatch;
        }

        public static Version getCurrent() {
            if (current != null) {
                return current;
            }

            String bukkitVersion = Bukkit.getBukkitVersion();
            Matcher serverVersion = Pattern.compile("^(?<major>\\d+)\\.(?<minor>\\d+)(?:\\.(?<patch>\\d+))?")
                    .matcher(bukkitVersion);
            if (serverVersion.find()) {
                int serverMajor = Integer.parseInt(serverVersion.group("major"));
                int serverMinor = Integer.parseInt(serverVersion.group("minor"));
                String patch = serverVersion.group("patch");
                int serverPatch = Integer.parseInt((patch == null || patch.isEmpty()) ? "0" : patch);

                if (serverMajor != 1) {
                    // Year-based MC: 26.1.2 → treat year as "minor" bucket (26), drop as patch (1).
                    int drop = serverMinor;
                    serverMinor = serverMajor;
                    serverPatch = drop;
                }

                for (Version value : values()) {
                    if (value.getMinor() == serverMinor && serverPatch >= value.getMinPatch()) {
                        current = value;
                        break;
                    }
                }
            } else {
                throw new IllegalStateException("Cannot parse server version: \"" + bukkitVersion + '"');
            }

            if (current == null) {
                // Prefer newest known year bucket over v0_0_0 (which disables the plugin).
                if (bukkitVersion.startsWith("26.")) {
                    current = v26_1;
                } else {
                    current = Version.v0_0_0;
                }
            }

            return current;
        }

        public boolean isLower(Version version) {
            return this.minor < version.getMinor();
        }

        public boolean isHigher(Version version) {
            return this.minor > version.getMinor();
        }

        public boolean isEqual(Version version) {
            return this.minor == version.getMinor();
        }

        public boolean isEqualOrLower(Version version) {
            return this.minor <= version.getMinor();
        }

        public boolean isEqualOrHigher(Version version) {
            return this.minor >= version.getMinor();
        }

        public static boolean isCurrentEqualOrHigher(Version fixedVersion) {
            return getCurrent().getMinor() >= fixedVersion.getMinor();
        }

        public static boolean isCurrentHigher(Version fixedVersion) {
            return getCurrent().getMinor() > fixedVersion.getMinor();
        }

        public static boolean isCurrentLower(Version fixedVersion) {
            return getCurrent().getMinor() < fixedVersion.getMinor();
        }

        public static boolean isCurrentEqualOrLower(Version fixedVersion) {
            return getCurrent().getMinor() <= fixedVersion.getMinor();
        }

        public static boolean isCurrentEqual(Version fixedVersion) {
            return getCurrent().getMinor() == fixedVersion.getMinor();
        }
    }
}
