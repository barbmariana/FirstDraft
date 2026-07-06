package org.example.model;

public enum ElementType {
    SCENE_HEADING,
    ACTION,
    CHARACTER,
    DIALOGUE,
    PARENTHETICAL,
    TRANSITION,
    SUBHEADER;

    /** Tab key cycles through element types in this order. */
    public ElementType next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /**
     * Final Draft Enter logic: what element type comes after pressing Enter on this type.
     * SCENE_HEADING→ACTION, ACTION→ACTION, CHARACTER→DIALOGUE,
     * DIALOGUE→ACTION, PARENTHETICAL→DIALOGUE, TRANSITION→SCENE_HEADING
     */
    public ElementType defaultAfter() {
        return switch (this) {
            case SCENE_HEADING  -> ACTION;
            case ACTION         -> ACTION;
            case CHARACTER      -> DIALOGUE;
            case DIALOGUE       -> ACTION;
            case PARENTHETICAL  -> DIALOGUE;
            case TRANSITION     -> SCENE_HEADING;
            case SUBHEADER      -> ACTION;
        };
    }

    /**
     * Final Draft Tab logic: context-aware jump to the next logical element.
     * SCENE_HEADING/ACTION→CHARACTER, CHARACTER→PARENTHETICAL,
     * DIALOGUE→CHARACTER, PARENTHETICAL→DIALOGUE, TRANSITION→SCENE_HEADING
     */
    public ElementType tabAfter() {
        return switch (this) {
            case SCENE_HEADING  -> CHARACTER;
            case ACTION         -> CHARACTER;
            case CHARACTER      -> PARENTHETICAL;
            case DIALOGUE       -> CHARACTER;
            case PARENTHETICAL  -> DIALOGUE;
            case TRANSITION     -> SCENE_HEADING;
            case SUBHEADER      -> CHARACTER;
        };
    }

    /** CSS class name applied to the paragraph box. */
    public String cssClass() {
        return name().toLowerCase().replace('_', '-');
    }

    /** Human-readable label for toolbar/menu. */
    public String displayName() {
        return switch (this) {
            case SCENE_HEADING -> "Scene Heading";
            case ACTION        -> "Action";
            case CHARACTER     -> "Character";
            case DIALOGUE      -> "Dialogue";
            case PARENTHETICAL -> "Parenthetical";
            case TRANSITION    -> "Transition";
            case SUBHEADER     -> "Subheader";
        };
    }

    /** Final Draft XML "Type" attribute value. */
    public String fdxType() {
        return switch (this) {
            case SCENE_HEADING -> "Scene Heading";
            case ACTION        -> "Action";
            case CHARACTER     -> "Character";
            case DIALOGUE      -> "Dialogue";
            case PARENTHETICAL -> "Parenthetical";
            case TRANSITION    -> "Transition";
            case SUBHEADER     -> "Shot";
        };
    }

    public static ElementType fromCssClass(String cssClass) {
        for (ElementType et : values()) {
            if (et.cssClass().equals(cssClass)) return et;
        }
        return ACTION;
    }

    public static ElementType fromFdxType(String fdxType) {
        for (ElementType et : values()) {
            if (et.fdxType().equalsIgnoreCase(fdxType)) return et;
        }
        return ACTION;
    }

    /** True for element types that should be forced to uppercase automatically. */
    public boolean isUpperCase() {
        return this == SCENE_HEADING || this == CHARACTER || this == TRANSITION || this == SUBHEADER;
    }
}
