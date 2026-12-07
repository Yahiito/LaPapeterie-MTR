package fr.lapapeterie.mtr.mixin;

import fr.lapapeterie.economie.bank.EconomyAPI;
import fr.lapapeterie.economie.money.CashHelper;
import fr.lapapeterie.economie.money.MoneyFormat;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.mtr.mapping.holder.MinecraftServer;
import org.mtr.mapping.holder.PlayerEntity;
import org.mtr.mapping.holder.ServerPlayerEntity;
import org.mtr.mapping.holder.World;
import org.mtr.mod.data.TicketSystem;
import org.mtr.mod.packet.PacketAddBalance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Distributeur de billets MTR : la recharge du solde se paie en euros (La Papeterie - Economie) au lieu d'emeraudes.
 * 1 unite de solde MTR = 1 euro. Paiement par le compte bancaire si le joueur porte une carte valide, sinon en especes.
 */
@Mixin(value = PacketAddBalance.class, remap = false)
public abstract class PacketAddBalanceMixin {

    @Shadow @Final private int index;

    @Inject(method = "runServer", at = @At("HEAD"), cancellable = true)
    private void lapapeterie$payWithEuros(MinecraftServer server, ServerPlayerEntity serverPlayerEntity, CallbackInfo ci) {
        ci.cancel();
        ServerPlayer player = (ServerPlayer) serverPlayerEntity.data;
        int amount = PacketAddBalance.getAddAmount(index);
        long cents = amount * 100L;
        String label = "Titre de transport (+" + amount + " de solde)";

        boolean paid = false;
        String means = null;
        if (EconomyAPI.hasValidCard(player) && EconomyAPI.withdraw(player.getUUID(), cents, label)) {
            paid = true;
            means = "carte bancaire";
        } else if (CashHelper.takeCash(player, cents)) {
            paid = true;
            means = "espèces";
        }

        if (!paid) {
            player.displayClientMessage(Component.translatable("lapapeterie_mtr.ticket.refused", MoneyFormat.format(cents))
                    .withStyle(ChatFormatting.RED), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 1, 1);
            return;
        }
        TicketSystem.addBalance(new World(player.level()), new PlayerEntity(player), amount);
        player.displayClientMessage(Component.translatable("lapapeterie_mtr.ticket.paid", MoneyFormat.format(cents), means)
                .withStyle(ChatFormatting.GREEN), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 1, 1);
    }
}
