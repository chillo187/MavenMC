package net.mavenmc.weapons;

import net.minecraft.resources.Identifier;

/**
 * The eight melee weapon types (spec section 2). Each names the True Combat weapon type that gives it its combos
 * and its stats relative to the vanilla sword of the same material (spec section 2.3, balancing at the end).
 *
 * @param damageOffset damage compared to the vanilla sword of the material (iron sword: 6)
 * @param attackSpeed  attacks per second; equals the weapon type's {@code attack_speed}, so the animations play at
 *                     Epic Fight's speed
 */
public enum WeaponKind {
    DAGGER("dagger", "true_combat", -2, 2.4F),
    KATANA("katana", "true_combat", 0, 2.0F),
    TACHI("tachi", "true_combat", 1, 1.2F),
    LONGSWORD("longsword", "true_combat", 1, 1.2F),
    GREATSWORD("greatsword", "true_combat", 4, 1.0F),
    // New types of this mod (data/true_weapons/true_combat/weapon_type): Epic Fight's axe combos, one-handed.
    BATTLE_AXE("battle_axe", TrueWeapons.MOD_ID, 2, 1.0F),
    HAMMER("hammer", TrueWeapons.MOD_ID, 3, 0.9F),
    CLUB("club", TrueWeapons.MOD_ID, 1, 1.1F);

    /** Vanilla sword: 3 damage on top of the player's 1 and the material's bonus. */
    private static final float SWORD_DAMAGE = 3.0F;
    /** Players attack 4 times per second without an item; items modify that. */
    private static final float PLAYER_ATTACK_SPEED = 4.0F;

    private final String id;
    private final Identifier weaponType;
    private final int damageOffset;
    private final float attackSpeed;

    WeaponKind(String id, String typeNamespace, int damageOffset, float attackSpeed) {
        this.id = id;
        this.weaponType = Identifier.fromNamespaceAndPath(typeNamespace, id);
        this.damageOffset = damageOffset;
        this.attackSpeed = attackSpeed;
    }

    public String id() {
        return id;
    }

    /** True Combat weapon type id, e.g. {@code true_combat:katana} or {@code true_weapons:hammer}. */
    public Identifier weaponType() {
        return weaponType;
    }

    public int damageOffset() {
        return damageOffset;
    }

    public float attackSpeed() {
        return attackSpeed;
    }

    /** Damage argument of {@code Item.Properties#sword} (added to the player's 1 and the material's bonus). */
    float swordDamage() {
        return SWORD_DAMAGE + damageOffset;
    }

    /** Attack speed argument of {@code Item.Properties#sword} (added to the player's base speed). */
    float swordSpeed() {
        return attackSpeed - PLAYER_ATTACK_SPEED;
    }
}
