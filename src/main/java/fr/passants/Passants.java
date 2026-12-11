package fr.passants;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(Passants.MODID)
public class Passants {
    public static final String MODID = "passants";

    private static final DeferredRegister<EntityType<?>> ENTITES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    private static final DeferredRegister<Item> OBJETS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    // MISC : les passants ne comptent pas dans les quotas d'apparition vanilla.
    public static final RegistryObject<EntityType<PassantEntity>> PASSANT = ENTITES.register("passant",
            () -> EntityType.Builder.of(PassantEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build(MODID + ":passant"));

    public static final RegistryObject<Item> OEUF = OBJETS.register("passant_spawn_egg",
            () -> new ForgeSpawnEggItem(PASSANT, 0x3A7BD5, 0xC68E6A, new Item.Properties()));

    public Passants() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITES.register(bus);
        OBJETS.register(bus);
        bus.addListener(this::attributs);
        bus.addListener(this::ongletCreatif);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void attributs(EntityAttributeCreationEvent event) {
        event.put(PASSANT.get(), PassantEntity.createAttributes().build());
    }

    private void ongletCreatif(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(OEUF.get());
        }
    }
}
