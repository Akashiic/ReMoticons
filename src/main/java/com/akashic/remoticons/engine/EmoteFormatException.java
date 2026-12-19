package com.akashic.remoticons.engine;

/** An emote file that cannot be played, with what is wrong in it. */
public final class EmoteFormatException extends Exception {

    public EmoteFormatException(String message) {
        super(message);
    }
}
