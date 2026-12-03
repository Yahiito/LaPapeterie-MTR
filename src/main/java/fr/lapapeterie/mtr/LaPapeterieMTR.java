package fr.lapapeterie.mtr;

import fr.lapapeterie.mtr.item.RegleDeVoieItem;
import fr.lapapeterie.mtr.network.Network;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(LaPapeterieMTR.MOD_ID)
public final class LaPapeterieMTR {

    public static final String MOD_ID = "lapapeterie_mtr";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final RegistryObject<Item> REGLE_DE_VOIE = ITEMS.register("regle_de_voie",
            () -> new RegleDeVoieItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.lapapeterie_mtr"))
            .icon(() -> new ItemStack(REGLE_DE_VOIE.get()))
            .displayItems((params, output) -> output.accept(REGLE_DE_VOIE.get()))
            .build());

    public LaPapeterieMTR() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        TABS.register(modBus);
        Network.register();
    }
}
