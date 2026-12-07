package fr.lapapeterie.mtr.item;

import org.jetbrains.annotations.Nullable;
import org.mtr.core.data.Rail;
import org.mtr.core.data.TransportMode;
import org.mtr.core.tool.Angle;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.mapping.holder.BlockPos;
import org.mtr.mapping.holder.BlockState;
import org.mtr.mapping.holder.ItemSettings;
import org.mtr.mapping.holder.ItemStack;
import org.mtr.mapping.holder.TextFormatting;
import org.mtr.mapping.holder.TooltipContext;
import org.mtr.mapping.holder.World;
import org.mtr.mapping.mapper.TextHelper;
import org.mtr.mod.Init;
import org.mtr.mod.data.RailType;
import org.mtr.mod.item.ItemRailModifier;

import java.util.List;
import java.util.UUID;

/**
 * Connecteur de rail MTR plus rapide que le diamant (300 km/h) : s'utilise exactement comme ceux de MTR
 * (clic sur un noeud, puis sur l'autre ; accroupi + clic pour poser et relier un nouveau noeud).
 */
public class FastRailConnector extends ItemRailModifier {

    public final int speed;
    private final boolean oneWay;

    public FastRailConnector(int speed, boolean oneWay, ItemSettings settings) {
        super(true, false, true, oneWay, RailType.DIAMOND, settings);
        this.speed = speed;
        this.oneWay = oneWay;
    }

    @Nullable
    @Override
    public Rail createRail(@Nullable UUID uuid, TransportMode transportMode, BlockState stateStart, BlockState stateEnd,
                           BlockPos posStart, BlockPos posEnd, Angle facingStart, Angle facingEnd) {
        // MTR valide l'orientation et applique les derniers styles du joueur ; on remplace ensuite la vitesse.
        Rail base = super.createRail(uuid, transportMode, stateStart, stateEnd, posStart, posEnd, facingStart, facingEnd);
        if (base == null) {
            return null;
        }
        Rail rail = Rail.newRail(Init.blockPosToPosition(posStart), facingStart, Init.blockPosToPosition(posEnd), facingEnd,
                Rail.Shape.QUADRATIC, 0, new ObjectArrayList<>(base.getStyles()),
                oneWay ? 0 : speed, speed, false, false, true, false, true, transportMode);
        return rail.isValid() ? rail : null;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void addTooltips(ItemStack stack, @Nullable World world, List tooltip, TooltipContext options) {
        int before = tooltip.size();
        super.addTooltips(stack, world, tooltip, options);
        // La premiere ligne ajoutee par MTR est la vitesse du rail diamant : on la remplace.
        if (tooltip.size() > before) {
            tooltip.set(before, TextHelper.translatable("tooltip.mtr.rail_speed_limit", speed).formatted(TextFormatting.GRAY));
        }
    }
}
