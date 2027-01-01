package com.regalapples;

import com.mojang.logging.LogUtils;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import org.slf4j.Logger;

@Mod(RegalApples.MODID)
public class RegalApples {
    public static final String MODID = "regalapples";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RegalApples(IEventBus modEventBus, ModContainer modContainer) {
        ModItems.ITEMS.register(modEventBus);
        InfusionEffects.EFFECTS.register(modEventBus);
        ModEffects.EFFECTS.register(modEventBus);
        ModRecipes.SERIALIZERS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);

        modEventBus.addListener(this::modifyDefaultComponents);
        modContainer.registerConfig(ModConfig.Type.LOCAL, RegalConfig.SPEC, "regalapples-fishing.toml");

        NeoForge.EVENT_BUS.register(AnvilEvents.class);
        NeoForge.EVENT_BUS.register(BlockLootInfusions.class);
        NeoForge.EVENT_BUS.register(CombatEvents.class);
        NeoForge.EVENT_BUS.register(CurseEvents.class);
        NeoForge.EVENT_BUS.register(DensityInfusion.class);
        NeoForge.EVENT_BUS.register(DepthStriderInfusion.class);
        NeoForge.EVENT_BUS.register(ImmortalEvents.class);
        NeoForge.EVENT_BUS.register(LoyaltyEvents.class);
        NeoForge.EVENT_BUS.register(MendingEvents.class);
        NeoForge.EVENT_BUS.register(ProtectionInfusions.class);
        NeoForge.EVENT_BUS.register(RegalPresenceEvents.class);
        NeoForge.EVENT_BUS.register(VirtualEnchantmentEvents.class);
    }

    /**
     * Makes both vanilla golden apples valid enchanting-table inputs. The mod's
     * own apples get the same component directly from their item properties.
     */
    private void modifyDefaultComponents(ModifyDefaultComponentsEvent event) {
        event.modify(Items.GOLDEN_APPLE, (components, context, item) -> components.set(
                DataComponents.ENCHANTABLE, new Enchantable(AppleEnchanting.ENCHANTMENT_VALUE)));
        event.modify(Items.ENCHANTED_GOLDEN_APPLE, (components, context, item) -> components.set(
                DataComponents.ENCHANTABLE, new Enchantable(AppleEnchanting.ENCHANTMENT_VALUE)));
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
