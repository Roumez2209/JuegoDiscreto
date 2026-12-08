package com.graphsyndicate.core.character;

public enum CharacterEmotion {
    NEUTRAL("neutral"), HAPPY("feliz"), VERY_HAPPY("muy-feliz"), CONFIDENT("confiado"),
    FOCUSED("concentrado"), THOUGHTFUL("pensativo"), BORED("aburrido"), NERVOUS("nervioso"),
    SURPRISED("sorprendido"), FRUSTRATED("frustrado"), SAD("triste"), VICTORIOUS("victorioso"),
    DEFEATED("derrotado"), WORRIED("preocupado"), CELEBRATING("celebrando"), BLINK("parpadeo");

    private final String region;

    CharacterEmotion(String region) {
        this.region = region;
    }

    public String region() {
        return region;
    }
}
