package com.deathbelow.shincolle.entity;

/**
 * Per-ship combat settings. Numbers are a fresh starting point, not the original mod's balance.
 *
 * @param attackInterval ticks between cannon shots
 * @param attackRange    blocks
 * @param heavyGuns      battleship-class guns (heavier sound/effects)
 * @param voiced         plays ship-girl voice lines (idle/hurt/death)
 */
public record ShipStats(int attackInterval, float attackRange, boolean heavyGuns, boolean voiced) {
}
