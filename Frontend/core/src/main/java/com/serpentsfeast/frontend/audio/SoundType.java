package com.serpentsfeast.frontend.audio;

/**
 * Enum jenis sound effects di dalam permainan Serpent's Feast.
 */
public enum SoundType {
    MOVE(AudioKey.SFX_MOVE),
    EAT(AudioKey.SFX_EAT),
    BOMB(AudioKey.SFX_BOMB),
    HIT_STONE(AudioKey.SFX_HIT_STONE),
    HIT_SELF(AudioKey.SFX_HIT_SELF),
    GET_ITEM(AudioKey.SFX_GET_ITEM);

    private final String key;

    SoundType(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }
}
