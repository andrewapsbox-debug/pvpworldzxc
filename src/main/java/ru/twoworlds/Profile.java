package ru.twoworlds;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Всё, что принадлежит игроку в том мире, где его сейчас нет. */
public record Profile(List<ItemStack> inventory, List<ItemStack> ender,
                      int xpLevel, float xpProgress, int xpTotal,
                      float health, int food, float saturation,
                      List<MobEffectInstance> effects,
                      ResourceKey<Level> dimension, Vec3 pos, float yaw, float pitch,
                      Optional<ServerPlayer.RespawnConfig> respawn) {

    public static final Codec<Profile> CODEC = RecordCodecBuilder.create(i -> i.group(
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("inventory").forGetter(Profile::inventory),
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("ender").forGetter(Profile::ender),
            Codec.INT.fieldOf("xp_level").forGetter(Profile::xpLevel),
            Codec.FLOAT.fieldOf("xp_progress").forGetter(Profile::xpProgress),
            Codec.INT.fieldOf("xp_total").forGetter(Profile::xpTotal),
            Codec.FLOAT.fieldOf("health").forGetter(Profile::health),
            Codec.INT.fieldOf("food").forGetter(Profile::food),
            Codec.FLOAT.fieldOf("saturation").forGetter(Profile::saturation),
            MobEffectInstance.CODEC.listOf().fieldOf("effects").forGetter(Profile::effects),
            Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(Profile::dimension),
            Vec3.CODEC.fieldOf("pos").forGetter(Profile::pos),
            Codec.FLOAT.fieldOf("yaw").forGetter(Profile::yaw),
            Codec.FLOAT.fieldOf("pitch").forGetter(Profile::pitch),
            ServerPlayer.RespawnConfig.CODEC.optionalFieldOf("respawn").forGetter(Profile::respawn)
    ).apply(i, Profile::new));

    public static Profile capture(ServerPlayer p) {
        List<ItemStack> inv = new ArrayList<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            inv.add(p.getInventory().getItem(i).copy());
        }
        List<ItemStack> ender = new ArrayList<>();
        for (int i = 0; i < p.getEnderChestInventory().getContainerSize(); i++) {
            ender.add(p.getEnderChestInventory().getItem(i).copy());
        }
        List<MobEffectInstance> effects = new ArrayList<>();
        for (MobEffectInstance e : p.getActiveEffects()) {
            effects.add(new MobEffectInstance(e));
        }
        return new Profile(inv, ender,
                p.experienceLevel, p.experienceProgress, p.totalExperience,
                p.getHealth(), p.getFoodData().getFoodLevel(), p.getFoodData().getSaturationLevel(),
                effects,
                p.level().dimension(), p.position(), p.getYRot(), p.getXRot(),
                Optional.ofNullable(p.getRespawnConfig()));
    }
}
