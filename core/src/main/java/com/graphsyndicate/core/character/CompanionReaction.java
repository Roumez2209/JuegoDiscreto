package com.graphsyndicate.core.character;

/** A cosmetic reaction for the current character's companion. */
public sealed interface CompanionReaction permits CatReaction, TatoReaction {}
