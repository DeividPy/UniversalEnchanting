package com.universalenchanting;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(
        modid = ExampleMod.MODID,
        value = Dist.CLIENT)
public class ExampleModClient {

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {

        event.register(
                ExampleMod.BASIC_MENU.get(),
                ArcaneEnchantingScreen::new);

        event.register(
                ExampleMod.ADVANCED_MENU.get(),
                ArcaneEnchantingScreen::new);
    }
}