package ru.twoworlds;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Окно выбора мира: обычный сундук, из которого ничего нельзя взять. */
public class SelectMenu extends ChestMenu {

    public SelectMenu(int id, Inventory inventory) {
        super(MenuType.GENERIC_9x3, id, inventory, buttons(), 3);
    }

    private static SimpleContainer buttons() {
        SimpleContainer c = new SimpleContainer(27);
        c.setItem(11, button(Items.GRASS_BLOCK, "Мир 1"));
        c.setItem(15, button(Items.MACE, "Мир 2"));
        return c;
    }

    private static ItemStack button(Item item, String name) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput input, Player player) {
        if (player instanceof ServerPlayer p) {
            if (slotId == 11) TwoWorlds.PENDING.put(p, 1);
            if (slotId == 15) TwoWorlds.PENDING.put(p, 2);
            sendAllDataToRemote();
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }
}
