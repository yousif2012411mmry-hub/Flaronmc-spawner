package com.donutspawners.models;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;

import java.util.List;

public enum SpawnerType {
    PIG("Pig", EntityType.PIG, Material.PIG_SPAWN_EGG, List.of(Material.PORKCHOP)),
    COW("Cow", EntityType.COW, Material.COW_SPAWN_EGG, List.of(Material.BEEF, Material.LEATHER)),
    ZOMBIE("Zombie", EntityType.ZOMBIE, Material.ZOMBIE_HEAD, List.of(Material.ROTTEN_FLESH)),
    SKELETON("Skeleton", EntityType.SKELETON, Material.SKELETON_SKULL, List.of(Material.BONE, Material.ARROW)),
    BLAZE("Blaze", EntityType.BLAZE, Material.BLAZE_SPAWN_EGG, List.of(Material.BLAZE_ROD)),
    IRON_GOLEM("Iron Golem", EntityType.IRON_GOLEM, Material.IRON_BLOCK, List.of(Material.IRON_INGOT, Material.POPPY));

    private final String displayName;
    private final EntityType entityType;
    private final Material iconMaterial;
    private final List<Material> drops;

    SpawnerType(String displayName, EntityType entityType, Material iconMaterial, List<Material> drops) {
        this.displayName = displayName;
        this.entityType = entityType;
        this.iconMaterial = iconMaterial;
        this.drops = drops;
    }

    public String getDisplayName() { return displayName; }
    public EntityType getEntityType() { return entityType; }
    public Material getIconMaterial() { return iconMaterial; }
    public List<Material> getDrops() { return drops; }

    public static SpawnerType fromEntityType(EntityType type) {
        if (type == null) return null;
        for (SpawnerType st : values()) {
            if (st.entityType == type) return st;
        }
        return null;
    }

    public static SpawnerType fromString(String name) {
        for (SpawnerType st : values()) {
            if (st.name().equalsIgnoreCase(name) || st.displayName.equalsIgnoreCase(name)) {
                return st;
            }
        }
        return null;
    }
}
