package ru.twoworlds;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class TwoWorlds implements ModInitializer {

    public static final ResourceKey<Level> WORLD2 = ResourceKey.create(
            Registries.DIMENSION, Identifier.fromNamespaceAndPath("twoworlds", "world2"));

    private static final AttachmentType<State> STATE = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath("twoworlds", "state"),
            b -> b.persistent(State.CODEC).copyOnDeath());

    static final Map<ServerPlayer, Integer> PENDING = new HashMap<>();
    private static final Map<UUID, Integer> MENU_DELAY = new HashMap<>();
    private static final Map<UUID, Vec3> LAST_POS = new HashMap<>();
    private static final Map<UUID, ResourceKey<Level>> LAST_DIM = new HashMap<>();

    @Override
    public void onInitialize() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                MENU_DELAY.put(handler.player.getUUID(), 40));

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUUID();
            MENU_DELAY.remove(id);
            LAST_POS.remove(id);
            LAST_DIM.remove(id);
        });

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            LAST_POS.remove(newPlayer.getUUID());
            LAST_DIM.remove(newPlayer.getUUID());
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
            dispatcher.register(Commands.literal("world").executes(ctx -> {
                openMenu(ctx.getSource().getPlayerOrException());
                return 1;
            }));
            dispatcher.register(Commands.literal("macekit").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                if (p.level().dimension() != WORLD2 || world(p) != 2) {
                    ctx.getSource().sendFailure(Component.literal("Команда работает только во 2 мире"));
                    return 0;
                }
                MaceKit.give(p);
                return 1;
            }));
            dispatcher.register(Commands.literal("diamondkit").executes(ctx -> {
                ServerPlayer p = ctx.getSource().getPlayerOrException();
                if (p.level().dimension() != WORLD2 || world(p) != 2) {
                    ctx.getSource().sendFailure(Component.literal("Команда работает только во 2 мире"));
                    return 0;
                }
                MaceKit.giveDiamond(p);
                return 1;
            }));
        });

        ServerTickEvents.END_SERVER_TICK.register(this::tick);
    }

    private static int world(ServerPlayer p) {
        State s = p.getAttached(STATE);
        return s == null ? 1 : s.world();
    }

    private static void openMenu(ServerPlayer p) {
        p.openMenu(new SimpleMenuProvider(
                (id, inventory, player) -> new SelectMenu(id, inventory),
                Component.literal("Выбери мир")));
    }

    private void tick(MinecraftServer server) {
        for (var choice : new ArrayList<>(PENDING.entrySet())) {
            switchTo(server, choice.getKey(), choice.getValue());
        }
        PENDING.clear();

        for (ServerPlayer p : new ArrayList<>(server.getPlayerList().getPlayers())) {
            UUID id = p.getUUID();

            Integer delay = MENU_DELAY.get(id);
            if (delay != null) {
                if (delay > 0) MENU_DELAY.put(id, delay - 1);
                else {
                    MENU_DELAY.remove(id);
                    openMenu(p);
                }
            }

            if (!p.isAlive()) continue;
            boolean inWorld2 = p.level().dimension() == WORLD2;
            if (inWorld2 == (world(p) == 2)) {
                LAST_POS.put(id, p.position());
                LAST_DIM.put(id, p.level().dimension());
                continue;
            }
            // игрок оказался не в своём мире (смерть, жемчуг, /tp): возвращаем
            ServerLevel level = LAST_DIM.containsKey(id) ? server.getLevel(LAST_DIM.get(id))
                    : world(p) == 2 ? server.getLevel(WORLD2) : server.overworld();
            if (level == null) continue;
            Vec3 pos = LAST_POS.containsKey(id) ? LAST_POS.get(id) : surface(level);
            p.stopRiding();
            teleport(p, level, pos, p.getYRot(), p.getXRot());
        }
    }

    private static void switchTo(MinecraftServer server, ServerPlayer p, int target) {
        if (!p.isAlive() || p.hasDisconnected()) return;

        // сначала закрываем окна, чтобы предмет на курсоре вернулся в инвентарь
        p.closeContainer();
        if (world(p) == target) return;

        State state = p.getAttached(STATE);
        Optional<Profile> saved = state == null ? Optional.empty() : state.other();

        ServerLevel level = server.getLevel(
                saved.map(Profile::dimension).orElse(target == 2 ? WORLD2 : Level.OVERWORLD));
        if (level == null) {
            p.sendSystemMessage(Component.literal("Мир не загружен, проверьте лог сервера"));
            return;
        }

        p.stopRiding();
        Profile current = Profile.capture(p);
        p.setAttached(STATE, new State(target, Optional.of(current)));

        apply(p, saved.orElse(null));
        LAST_POS.remove(p.getUUID());
        LAST_DIM.remove(p.getUUID());

        Vec3 pos = saved.map(Profile::pos).orElseGet(() -> surface(level));
        teleport(p, level, pos,
                saved.map(Profile::yaw).orElse(0f), saved.map(Profile::pitch).orElse(0f));
    }

    /** saved == null означает первый заход в мир: всё с нуля. */
    private static void apply(ServerPlayer p, Profile saved) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack stack = saved != null && i < saved.inventory().size()
                    ? saved.inventory().get(i).copy() : ItemStack.EMPTY;
            p.getInventory().setItem(i, stack);
        }
        for (int i = 0; i < p.getEnderChestInventory().getContainerSize(); i++) {
            ItemStack stack = saved != null && i < saved.ender().size()
                    ? saved.ender().get(i).copy() : ItemStack.EMPTY;
            p.getEnderChestInventory().setItem(i, stack);
        }

        p.removeAllEffects();
        if (saved != null) {
            for (MobEffectInstance e : saved.effects()) p.addEffect(new MobEffectInstance(e));
        }

        p.setExperienceLevels(saved == null ? 0 : saved.xpLevel());
        p.experienceProgress = saved == null ? 0 : saved.xpProgress();
        p.totalExperience = saved == null ? 0 : saved.xpTotal();
        p.setHealth(saved == null ? p.getMaxHealth() : saved.health());
        p.getFoodData().setFoodLevel(saved == null ? 20 : saved.food());
        p.getFoodData().setSaturation(saved == null ? 5 : saved.saturation());
        p.setRespawnPosition(saved == null ? null : saved.respawn().orElse(null), false);
        p.clearFire();
        p.inventoryMenu.sendAllDataToRemote();
    }

    private static Vec3 surface(ServerLevel level) {
        level.getChunk(0, 0);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
        return new Vec3(0.5, y, 0.5);
    }

    private static void teleport(ServerPlayer p, ServerLevel level, Vec3 pos, float yaw, float pitch) {
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
        p.teleportTo(level, pos.x, pos.y, pos.z, Set.of(), yaw, pitch, true);
    }
}
