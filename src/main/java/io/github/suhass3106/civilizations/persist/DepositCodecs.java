package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.world.DepositType;
import io.github.suhass3106.civilizations.sim.world.Deposits.Kind;

public final class DepositCodecs {
	public static final Codec<DepositType> TYPE = RecordCodecBuilder.create(i -> i.group(
		Limits.oneOf(Kind.class).fieldOf("kind").forGetter(DepositType::kind),
		Codec.STRING.fieldOf("era").forGetter(DepositType::era)
	).apply(i, DepositType::new));

	private DepositCodecs() {
	}
}
