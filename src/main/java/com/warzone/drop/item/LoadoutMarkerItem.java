package com.warzone.drop.item;

import com.warzone.drop.entity.LoadoutCrateEntity;
import com.warzone.drop.entity.ModEntities;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class LoadoutMarkerItem extends Item {
    public LoadoutMarkerItem() {
        super(new Properties().stacksTo(4).rarity(Rarity.EPIC));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            ServerLevel sl = sp.serverLevel();
            HitResult hit = sp.pick(22.0D, 0.0F, false);
            Vec3 dropSpot = hit.getType() != HitResult.Type.MISS ? hit.getLocation() : sp.position().add(sp.getLookAngle().scale(4.0));

            LoadoutCrateEntity crate = ModEntities.LOADOUT_CRATE.get().create(sl);
            if (crate != null) {
                double spawnY = Math.min(sl.getMaxBuildHeight() - 6, dropSpot.y + 52.0);
                crate.setPos(dropSpot.x, spawnY, dropSpot.z);
                sl.addFreshEntity(crate);
                sl.sendParticles(ParticleTypes.FLAME, dropSpot.x, dropSpot.y + 0.5, dropSpot.z, 18, 0.4, 0.4, 0.4, 0.04);
                sl.playSound(null, dropSpot.x, dropSpot.y, dropSpot.z,
                        ModSounds.GREEN_HORN.get(), SoundSource.PLAYERS, 0.9F, 1.3F);

                if (!sp.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                sp.displayClientMessage(Component.literal("§c[ЯЩИК СНАБЖЕНИЯ] §fСброс с воздуха уже в пути!"), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("[ПКМ] Вызвать Ящик снабжения на парашюте").withStyle(ChatFormatting.RED));
        tooltip.add(Component.literal("Внутри: фильтры, бронепластины, БПЛА и припасы").withStyle(ChatFormatting.GRAY));
    }
}
