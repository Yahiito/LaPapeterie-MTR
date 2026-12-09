package fr.lapapeterie.mtr;

import fr.lapapeterie.mtr.block.ModBlocks;
import fr.lapapeterie.mtr.item.FastRailConnector;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import fr.lapapeterie.mtr.reg.DeferredRegister;
import fr.lapapeterie.mtr.reg.RegistryObject;
import org.mtr.mapping.holder.ItemSettings;

import java.util.ArrayList;
import java.util.List;

public final class LaPapeterieMTR implements net.fabricmc.api.ModInitializer {
    public static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("lapapeterie_mtr");

    public static final String MOD_ID = "lapapeterie_mtr";

    /** Vitesses des connecteurs ajoutes (MTR s'arrete a 300 km/h avec le rail diamant). */
    public static final int[] SPEEDS = {350, 400, 500, 600, 800, 1000};

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.ITEM, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final List<RegistryObject<Item>> RAIL_CONNECTORS = new ArrayList<>();

    static {
        for (int speed : SPEEDS) {
            RAIL_CONNECTORS.add(ITEMS.register("rail_connector_" + speed,
                    () -> new FastRailConnector(speed, false, new ItemSettings(new Item.Properties()))));
            RAIL_CONNECTORS.add(ITEMS.register("rail_connector_" + speed + "_one_way",
                    () -> new FastRailConnector(speed, true, new ItemSettings(new Item.Properties()))));
        }
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup.builder()
            .title(Component.translatable("itemGroup.lapapeterie_mtr"))
            .icon(() -> new ItemStack(RAIL_CONNECTORS.get(RAIL_CONNECTORS.size() - 2).get()))
            .displayItems((params, output) -> {
                RAIL_CONNECTORS.forEach(item -> output.accept(item.get()));
                ModBlocks.ALL.forEach(block -> output.accept(block.get()));
            })
            .build());

    @Override
    public void onInitialize() {
        fr.lapapeterie.mtr.station.StationContent.init();
        fr.lapapeterie.mtr.station.StationNetwork.register();
        ModBlocks.BLOCKS.register();
        fr.lapapeterie.mtr.station.StationContent.BLOCK_ENTITIES.register();
        fr.lapapeterie.mtr.station.StationContent.ENTITIES.register();
        ITEMS.register();
        TABS.register();
    }
}
