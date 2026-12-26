package io.github.suhass3106.civilizations.worldgen;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.BundlePacket;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundChunkBatchFinishedPacket;
import net.minecraft.network.protocol.game.GameProtocols;

final class SentBytes extends ChannelOutboundHandlerAdapter {
	private final ExecutorService encoder = Executors.newSingleThreadExecutor(work -> {
		Thread thread = new Thread(work, "bench-encoder");
		thread.setDaemon(true);
		return thread;
	});
	private final StreamCodec<ByteBuf, Packet<? super ClientGamePacketListener>> codec;
	private final AtomicLong bytes = new AtomicLong();
	private final AtomicInteger failures = new AtomicInteger();
	private final AtomicBoolean batchFinished = new AtomicBoolean();
	private final Map<String, Long> byType = new HashMap<>();

	SentBytes(RegistryAccess registries) {
		codec = GameProtocols.CLIENTBOUND_TEMPLATE.bind(RegistryFriendlyByteBuf.decorator(registries)).codec();
	}

	@Override
	public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
		if (message instanceof Packet<?> packet) {
			encoder.execute(() -> count(packet));
		}
		promise.trySuccess();
	}

	@SuppressWarnings("unchecked")
	private void count(Packet<?> packet) {
		if (packet instanceof ClientboundChunkBatchFinishedPacket) {
			batchFinished.set(true);
		}
		if (packet instanceof BundlePacket<?> bundle) {
			bundle.subPackets().forEach(this::count);
			return;
		}
		ByteBuf buffer = Unpooled.buffer();
		try {
			codec.encode(buffer, (Packet<? super ClientGamePacketListener>) packet);
			int size = buffer.readableBytes();
			bytes.addAndGet(size);
			byType.merge(labelOf(packet), (long) size, Long::sum);
		} catch (RuntimeException e) {
			failures.incrementAndGet();
		} finally {
			buffer.release();
		}
	}

	private static String labelOf(Packet<?> packet) {
		if (packet instanceof ClientboundCustomPayloadPacket custom) {
			return "custom:" + custom.payload().type().id();
		}
		return packet.getClass().getSimpleName();
	}

	boolean takeBatchFinished() {
		return batchFinished.getAndSet(false);
	}

	int failures() {
		return failures.get();
	}

	long total() {
		try {
			encoder.submit(() -> {
			}).get(1, TimeUnit.MINUTES);
		} catch (Exception e) {
			throw new IllegalStateException("The encoder did not finish", e);
		}
		return bytes.get();
	}

	Map<String, Long> totalsByType() {
		try {
			return encoder.submit(() -> Map.copyOf(byType)).get(1, TimeUnit.MINUTES);
		} catch (Exception e) {
			throw new IllegalStateException("The encoder did not finish", e);
		}
	}

	void close() {
		encoder.shutdown();
	}
}
