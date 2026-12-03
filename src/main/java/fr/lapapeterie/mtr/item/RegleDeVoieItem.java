package fr.lapapeterie.mtr.item;

import fr.lapapeterie.mtr.rail.StraightRail;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;
import org.mtr.core.data.Position;
import org.mtr.core.data.Rail;
import org.mtr.core.tool.Angle;
import org.mtr.libraries.it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.mtr.mod.block.BlockNode;
import org.mtr.mod.packet.PacketUpdateData;
import org.mtr.mod.packet.PacketUpdateLastRailStyles;

import java.util.List;

/**
 * Regle de voie : pose des rails MTR parfaitement droits, a la pente exacte.
 * <ul>
 *     <li>Clic droit sur un noeud MTR : noeud de depart.</li>
 *     <li>Clic droit sur un autre noeud : rail droit entre les deux, quel que soit le decalage.</li>
 *     <li>Clic droit sur un bloc : pose un noeud au bon endroit pour respecter le rapport choisi
 *     (ex. 5:1 = 5 blocs en avant pour 1 sur le cote), puis le relie.</li>
 *     <li>Accroupi + molette : rapport (libre, 1:1 ... 20:1). Accroupi + clic droit dans le vide : vitesse.</li>
 * </ul>
 */
public class RegleDeVoieItem extends Item {

    private static final String TAG_START = "start";
    private static final String TAG_RATIO = "ratio";
    private static final String TAG_SPEED = "speed";
    private static final int MAX_RATIO = 20;
    private static final int[] SPEEDS = {20, 40, 60, 80, 100, 120, 140, 160, 200, 250, 300, 350, 400, 450, 500, 600, 800, 1000};
    private static final int DEFAULT_SPEED = 160;

    public RegleDeVoieItem(Properties properties) {
        super(properties);
    }

    // ---------------------------------------------------------------- reglages

    public static int getRatio(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt(TAG_RATIO) : 0;
    }

    public static int getSpeed(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains(TAG_SPEED) ? stack.getTag().getInt(TAG_SPEED) : DEFAULT_SPEED;
    }

    public static Component ratioText(int ratio) {
        return ratio <= 0
                ? Component.translatable("lapapeterie_mtr.ratio.free")
                : Component.translatable("lapapeterie_mtr.ratio.value", ratio, String.format("%.1f", Math.toDegrees(Math.atan2(1, ratio))));
    }

    public static void scrollSpeed(ServerPlayer player, ItemStack stack, int delta) {
        int current = getSpeed(stack);
        int index = 0;
        for (int i = 0; i < SPEEDS.length; i++) {
            if (SPEEDS[i] <= current) {
                index = i;
            }
        }
        int next = SPEEDS[Mth.clamp(index + delta, 0, SPEEDS.length - 1)];
        stack.getOrCreateTag().putInt(TAG_SPEED, next);
        player.displayClientMessage(Component.translatable("lapapeterie_mtr.speed", next).withStyle(ChatFormatting.GOLD), true);
    }

    public static void scrollRatio(ServerPlayer player, ItemStack stack, int delta) {
        int ratio = Mth.clamp(getRatio(stack) + delta, 0, MAX_RATIO);
        stack.getOrCreateTag().putInt(TAG_RATIO, ratio);
        player.displayClientMessage(Component.translatable("lapapeterie_mtr.ratio", ratioText(ratio)).withStyle(ChatFormatting.GOLD), true);
    }

    // ---------------------------------------------------------------- interactions

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            CompoundTag tag = stack.getOrCreateTag();
            if (tag.contains(TAG_START)) {
                tag.remove(TAG_START);
                player.displayClientMessage(Component.translatable("lapapeterie_mtr.cancelled").withStyle(ChatFormatting.GRAY), true);
            } else {
                int current = getSpeed(stack);
                int step = 1;
                int next = SPEEDS[0];
                for (int i = 0; i < SPEEDS.length; i++) {
                    if (SPEEDS[i] == current) {
                        next = SPEEDS[(i + step + SPEEDS.length) % SPEEDS.length];
                    }
                }
                tag.putInt(TAG_SPEED, next);
                player.displayClientMessage(Component.translatable("lapapeterie_mtr.speed", next).withStyle(ChatFormatting.GOLD), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        ServerLevel serverLevel = (ServerLevel) level;
        ServerPlayer serverPlayer = (ServerPlayer) player;
        ItemStack stack = context.getItemInHand();
        CompoundTag tag = stack.getOrCreateTag();
        BlockPos clicked = context.getClickedPos();
        BlockState clickedState = level.getBlockState(clicked);
        boolean clickedNode = isRailNode(clickedState);

        if (!tag.contains(TAG_START)) {
            if (!clickedNode) {
                player.displayClientMessage(Component.translatable("lapapeterie_mtr.need_node").withStyle(ChatFormatting.RED), true);
                return InteractionResult.FAIL;
            }
            tag.putLong(TAG_START, clicked.asLong());
            player.displayClientMessage(Component.translatable("lapapeterie_mtr.start_selected", ratioText(getRatio(stack))).withStyle(ChatFormatting.GREEN), true);
            return InteractionResult.SUCCESS;
        }

        BlockPos start = BlockPos.of(tag.getLong(TAG_START));
        BlockState startState = level.getBlockState(start);
        if (!isRailNode(startState)) {
            tag.remove(TAG_START);
            player.displayClientMessage(Component.translatable("lapapeterie_mtr.start_lost").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        if (clicked.equals(start)) {
            tag.remove(TAG_START);
            player.displayClientMessage(Component.translatable("lapapeterie_mtr.cancelled").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.SUCCESS;
        }

        BlockPos end;
        if (clickedNode) {
            end = clicked;
        } else {
            BlockPos target = clicked.relative(context.getClickedFace());
            end = snapToRatio(start, target, getRatio(stack));
            if (end.equals(start)) {
                return InteractionResult.FAIL;
            }
            BlockState existing = level.getBlockState(end);
            if (!isRailNode(existing)) {
                boolean water = level.getFluidState(end).isSourceOfType(net.minecraft.world.level.material.Fluids.WATER);
                if (!existing.canBeReplaced() && !water) {
                    player.displayClientMessage(Component.translatable("lapapeterie_mtr.blocked", end.getX(), end.getY(), end.getZ()).withStyle(ChatFormatting.RED), true);
                    return InteractionResult.FAIL;
                }
                BlockState newNode = startState.getBlock().defaultBlockState();
                if (newNode.hasProperty(BlockStateProperties.WATERLOGGED)) {
                    newNode = newNode.setValue(BlockStateProperties.WATERLOGGED, water);
                }
                level.setBlockAndUpdate(end, newNode);
                if (!player.getAbilities().instabuild) {
                    // Le noeud est pris dans l'inventaire comme avec le connecteur MTR (accroupi + clic).
                    if (!consumeNode(player, newNode)) {
                        level.removeBlock(end, false);
                        player.displayClientMessage(Component.translatable("lapapeterie_mtr.no_node_item").withStyle(ChatFormatting.RED), true);
                        return InteractionResult.FAIL;
                    }
                }
            }
        }

        if (connect(serverLevel, serverPlayer, start, end, getSpeed(stack))) {
            tag.remove(TAG_START);
            // Enchainement : le noeud d'arrivee devient le prochain depart.
            tag.putLong(TAG_START, end.asLong());
            int dx = end.getX() - start.getX();
            int dz = end.getZ() - start.getZ();
            player.displayClientMessage(Component.translatable("lapapeterie_mtr.connected", describeOffset(dx, dz), getSpeed(stack)).withStyle(ChatFormatting.GREEN), true);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.FAIL;
    }

    // ---------------------------------------------------------------- logique

    public static boolean isRailNode(BlockState state) {
        return state.getBlock() instanceof BlockNode && !(state.getBlock() instanceof BlockNode.BlockContinuousMovementNode);
    }

    /**
     * Ramene la cible sur la droite de pente N:1 issue du depart, dans la direction ou se trouve la cible
     * (axe principal = celui ou l'ecart est le plus grand). Rapport 0 = position libre.
     */
    static BlockPos snapToRatio(BlockPos start, BlockPos target, int ratio) {
        if (ratio <= 0) {
            return target;
        }
        int dx = target.getX() - start.getX();
        int dz = target.getZ() - start.getZ();
        boolean alongX = Math.abs(dx) >= Math.abs(dz);
        int major = alongX ? dx : dz;
        int minor = alongX ? dz : dx;
        int steps = Math.max(1, Math.round(Math.abs(major) / (float) ratio));
        int newMajor = Integer.signum(major == 0 ? 1 : major) * steps * ratio;
        int newMinor = (minor < 0 ? -1 : 1) * steps;
        return alongX
                ? new BlockPos(start.getX() + newMajor, target.getY(), start.getZ() + newMinor)
                : new BlockPos(start.getX() + newMinor, target.getY(), start.getZ() + newMajor);
    }

    private static boolean consumeNode(Player player, BlockState node) {
        Item item = node.getBlock().asItem();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(item)) {
                s.shrink(1);
                return true;
            }
        }
        return false;
    }

    /** Cree (ou remplace) un rail MTR droit entre deux noeuds. */
    public static boolean connect(ServerLevel level, ServerPlayer player, BlockPos start, BlockPos end, int speed) {
        BlockState startState = level.getBlockState(start);
        BlockState endState = level.getBlockState(end);
        if (!isRailNode(startState) || !isRailNode(endState)) {
            return false;
        }
        BlockNode startNode = (BlockNode) startState.getBlock();
        BlockNode endNode = (BlockNode) endState.getBlock();
        if (startNode.transportMode != endNode.transportMode) {
            player.displayClientMessage(Component.translatable("lapapeterie_mtr.mode_mismatch").withStyle(ChatFormatting.RED), true);
            return false;
        }
        long dx = end.getX() - start.getX();
        long dz = end.getZ() - start.getZ();
        if (dx == 0 && dz == 0) {
            return false;
        }

        float lineDegrees = StraightRail.lineAngleDegrees(dx, dz);
        Angle angleStart = Angle.fromAngle(lineDegrees);
        Angle angleEnd = angleStart.getOpposite();

        ObjectArrayList<String> styles = new ObjectArrayList<>();
        styles.add("default");
        Rail rail = Rail.newRail(new Position(start.getX(), start.getY(), start.getZ()), angleStart,
                new Position(end.getX(), end.getY(), end.getZ()), angleEnd,
                Rail.Shape.QUADRATIC, 0, styles, speed, speed, false, false, true, false, true, startNode.transportMode);
        // Styles de rail choisis en dernier par le joueur dans MTR, plus le marqueur "droit".
        Rail withStyles = PacketUpdateLastRailStyles.SERVER_CACHE.getRailWithLastStyles(player.getUUID(), rail);
        ObjectArrayList<String> finalStyles = new ObjectArrayList<>(withStyles.getStyles());
        if (finalStyles.isEmpty()) {
            finalStyles.add("default");
        }
        finalStyles.add(StraightRail.TAG);
        Rail straight = Rail.copy(withStyles, finalStyles);
        if (!straight.isValid()) {
            player.displayClientMessage(Component.translatable("lapapeterie_mtr.invalid").withStyle(ChatFormatting.RED), true);
            return false;
        }

        level.setBlockAndUpdate(start, orient(startState, lineDegrees));
        level.setBlockAndUpdate(end, orient(endState, lineDegrees));
        PacketUpdateData.sendDirectlyToServerRail(new org.mtr.mapping.holder.ServerWorld(level), straight);
        return true;
    }

    /** Oriente le noeud vers la direction MTR la plus proche de la pente et le marque comme relie. */
    private static BlockState orient(BlockState state, float lineDegrees) {
        // Les noeuds MTR sont orientes selon l'angle du joueur, perpendiculaire a la voie (+90).
        BlockState oriented = BlockNode.getStateWithAngle(new org.mtr.mapping.holder.BlockState(state), lineDegrees + 90).data;
        return oriented.setValue(BlockNode.IS_CONNECTED.data, true);
    }

    private static String describeOffset(int dx, int dz) {
        int major = Math.max(Math.abs(dx), Math.abs(dz));
        int minor = Math.min(Math.abs(dx), Math.abs(dz));
        if (minor == 0) {
            return major + " / 0";
        }
        int g = gcd(major, minor);
        return (major / g) + ":" + (minor / g) + " (" + major + " / " + minor + ")";
    }

    private static int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("lapapeterie_mtr.ratio", ratioText(getRatio(stack))).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("lapapeterie_mtr.speed", getSpeed(stack)).withStyle(ChatFormatting.GOLD));
        for (int i = 1; i <= 4; i++) {
            tooltip.add(Component.translatable("lapapeterie_mtr.regle_de_voie.help" + i).withStyle(ChatFormatting.GRAY));
        }
    }
}
