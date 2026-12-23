package gtnhqol.anextratouch.logic;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/** The "which sound shakes the camera" rules: sound=..;trauma=..;radius=..;frequency=..;duration=.. */
public final class SoundShakeRules {

    public record Rule(float trauma, float radius, float frequency, float duration) {
    }

    private final Map<String, Rule> rules = new HashMap<>();

    public SoundShakeRules(String[] entries, Consumer<String> warn) {
        for (String entry : entries) {
            String sound = null;
            float trauma = -1, radius = 16, frequency = 1, duration = 0.3f;
            for (String token : entry.split(";")) {
                int eq = token.indexOf('=');
                if (eq < 0) continue;
                String key = token.substring(0, eq).trim().toLowerCase(Locale.ROOT);
                String value = token.substring(eq + 1).trim();
                // a number that can't be read leaves that key at its default
                try {
                    switch (key) {
                        case "sound" -> sound = value;
                        case "trauma" -> trauma = Float.parseFloat(value);
                        case "radius" -> radius = Float.parseFloat(value);
                        case "frequency" -> frequency = Float.parseFloat(value);
                        case "duration" -> duration = Float.parseFloat(value);
                        default -> warn.accept("Unknown key " + key + " in camera sound rule: " + entry);
                    }
                } catch (NumberFormatException e) {
                    warn.accept("Invalid " + key + " in camera sound rule: " + entry);
                }
            }
            if (sound == null || sound.isEmpty() || trauma < 0) {
                warn.accept("Ignoring camera sound rule without sound and trauma: " + entry);
                continue;
            }
            rules.put(sound, new Rule(trauma, radius, frequency, duration));
        }
    }

    public boolean isEmpty() {
        return rules.isEmpty();
    }

    /** The rule for a sound id, tried with its namespace and then without. */
    public Rule find(String namespace, String path) {
        Rule r = rules.get(namespace + ":" + path);
        return r != null ? r : rules.get(path);
    }
}
