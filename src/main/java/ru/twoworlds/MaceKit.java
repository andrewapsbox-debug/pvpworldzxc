package ru.twoworlds;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

public final class MaceKit {

    public static void give(ServerPlayer p) {
        armor(p, EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
        armor(p, EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        armor(p, EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
        armor(p, EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));

        ItemStack spear = new ItemStack(Items.NETHERITE_SPEAR);
        spear.enchant(p.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.LUNGE), 2);

        // порядок как на панели быстрого доступа
        ItemStack[] hotbar = {
                new ItemStack(Items.OBSIDIAN, 64),
                new ItemStack(Items.MACE),
                new ItemStack(Items.NETHERITE_AXE),
                spear,
                new ItemStack(Items.GOLDEN_APPLE, 64),
                new ItemStack(Items.GOLDEN_APPLE, 64),
                new ItemStack(Items.NETHERITE_SWORD),
                new ItemStack(Items.WIND_CHARGE, 64),
                new ItemStack(Items.WIND_CHARGE, 64)
        };
        for (int slot = 0; slot < hotbar.length; slot++) {
            if (p.getInventory().getItem(slot).isEmpty()) p.getInventory().setItem(slot, hotbar[slot]);
            else add(p, hotbar[slot]);
        }
    }

    /** Простой алмазный набор без чар. */
    public static void giveDiamond(ServerPlayer p) {
        armor(p, EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        armor(p, EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        armor(p, EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
        armor(p, EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        armor(p, EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));

        add(p, new ItemStack(Items.DIAMOND_SWORD));
        add(p, new ItemStack(Items.DIAMOND_AXE));
        add(p, new ItemStack(Items.BOW));
        add(p, new ItemStack(Items.GOLDEN_APPLE, 16));
        add(p, new ItemStack(Items.COOKED_BEEF, 64));
        add(p, new ItemStack(Items.ARROW, 64));
    }

    private static void armor(ServerPlayer p, EquipmentSlot slot, ItemStack stack) {
        if (p.getItemBySlot(slot).isEmpty()) p.setItemSlot(slot, stack);
        else add(p, stack);
    }

    private static void add(ServerPlayer p, ItemStack stack) {
        if (!p.getInventory().add(stack)) p.drop(stack, false, Prediction.SERVER_ONLY);
    }
}
