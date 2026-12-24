package ru.twoworlds;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/** Хранится прямо в файле игрока, вместе с его инвентарём. */
public record State(int world, Optional<Profile> other) {

    public static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("world").forGetter(State::world),
            Profile.CODEC.optionalFieldOf("other").forGetter(State::other)
    ).apply(i, State::new));
}
