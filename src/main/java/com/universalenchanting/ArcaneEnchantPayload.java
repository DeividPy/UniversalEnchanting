package com.universalenchanting;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.enchantment.Enchantment;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = ExampleMod.MODID)
public record ArcaneEnchantPayload(
        int containerId,
        Map<ResourceKey<Enchantment>, Integer> enchantments)
        implements CustomPacketPayload {

    public ArcaneEnchantPayload {
        enchantments = Map.copyOf(enchantments);
    }

    public ArcaneEnchantPayload(
            int containerId,
            ResourceKey<Enchantment> enchantment,
            int level) {

        this(containerId, Map.of(enchantment, level));
    }

    public static final Type<ArcaneEnchantPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(
                    ExampleMod.MODID,
                    "apply_enchantment"));

    public static final StreamCodec<
            RegistryFriendlyByteBuf,
            Map<ResourceKey<Enchantment>, Integer>> ENCHANTMENTS_CODEC =
            ByteBufCodecs.map(
                    HashMap::new,
                    ResourceKey.streamCodec(Registries.ENCHANTMENT),
                    ByteBufCodecs.VAR_INT,
                    256);

    public static final StreamCodec<
            RegistryFriendlyByteBuf,
            ArcaneEnchantPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    ArcaneEnchantPayload::containerId,

                    ENCHANTMENTS_CODEC,
                    ArcaneEnchantPayload::enchantments,

                    ArcaneEnchantPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @SubscribeEvent
    public static void registerPayloads(
            RegisterPayloadHandlersEvent event) {

        event.registrar("2").playToServer(
                TYPE,
                STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {

                    if (context.player() instanceof ServerPlayer player
                            && player.containerMenu instanceof ArcaneEnchantingMenu menu
                            && menu.containerId == payload.containerId()) {

                        menu.applyEnchantments(
                                player,
                                payload.enchantments());
                    }
                }));
    }
}