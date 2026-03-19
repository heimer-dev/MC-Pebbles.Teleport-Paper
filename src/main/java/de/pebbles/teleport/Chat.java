package de.pebbles.teleport;

public final class Chat {

    private static final String PREFIX = "§8[§bPebbles§8] §r";

    private Chat() {}

    public static String prefix(String message) {
        return PREFIX + message;
    }
}
