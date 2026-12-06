package com.warzone.drop.entity;

import com.warzone.drop.item.GasMaskItem;
import com.warzone.drop.item.ModItems;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Ящик снабжения (Loadout Drop) из Warzone:
 * Спускается с неба на парашюте с красным сигнальным дымом.
 * После приземления каждый игрок может нажать ПКМ и забрать тактический комплект:
 * противогаз (если нет), 2 фильтра, 3 бронепластины, БПЛА и $200.
 */
public class LoadoutCrateEntity extends Entity {
    private static final DustParticleOptions RED_SMOKE =
            new DustParticleOptions(new Vector3f(0.95F, 0.16F, 0.18F), 1.8F);

    private static final EntityDataAccessor<Boolean> LANDED =
            SynchedEntityData.defineId(LoadoutCrateEntity.class, EntityDataSerializers.BOOLEAN);

    private final Set<UUID> claimedPlayers = new HashSet<>();
    private int lifeTicks = 0;

    public LoadoutCrateEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(LANDED, false);
    }

    public boolean isLanded() {
        return this.entityData.get(LANDED);
    }

    @Override
    public void tick() {
        super.tick();
        lifeTicks++;

        if (!isLanded()) {
            this.setDeltaMovement(0.0, -0.26, 0.0);
            this.move(MoverType.SELF, this.getDeltaMovement());
            if (!this.level().isClientSide) {
                ServerLevel sl = (ServerLevel) this.level();
                if (this.tickCount % 3 == 0) {
                    sl.sendParticles(RED_SMOKE, this.getX(), this.getY() + 0.6, this.getZ(), 2, 0.25, 0.25, 0.25, 0.01);
                }
                if (this.onGround() || this.isInWater()) {
                    this.entityData.set(LANDED, true);
                    sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.2, this.getZ(), 14, 0.6, 0.15, 0.6, 0.04);
                    sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                            ModSounds.PLATE_INSERT.get(), SoundSource.BLOCKS, 1.2F, 0.7F);
                }
            }
        } else if (!this.level().isClientSide) {
            ServerLevel sl = (ServerLevel) this.level();
            if (this.tickCount % 6 == 0) {
                sl.sendParticles(RED_SMOKE, this.getX(), this.getY() + 1.4, this.getZ(), 2, 0.2, 0.4, 0.2, 0.02);
            }
            if (lifeTicks > 2400) { // Исчезает через 2 минуты
                this.discard();
            }
        }
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!this.level().isClientSide && player instanceof ServerPlayer sp) {
            if (!claimedPlayers.add(sp.getUUID())) {
                sp.displayClientMessage(Component.literal("§7Вы уже забрали комплект из этого ящика снабжения."), true);
                return InteractionResult.SUCCESS;
            }
            // Выдаём тактический комплект Warzone
            boolean hasMask = false;
            for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
                if (sp.getInventory().getItem(i).is(ModItems.GAS_MASK.get())) {
                    hasMask = true;
                    break;
                }
            }
            if (!hasMask) giveOrDrop(sp, GasMaskItem.createFreshMask());
            giveOrDrop(sp, new ItemStack(ModItems.GAS_FILTER.get(), 2));
            giveOrDrop(sp, new ItemStack(ModItems.ARMOR_PLATE.get(), 3));
            giveOrDrop(sp, new ItemStack(ModItems.UAV_TABLET.get(), 1));
            giveOrDrop(sp, new ItemStack(ModItems.WARZONE_CASH.get(), 2));

            sp.serverLevel().playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.BUY_CONFIRM.get(), SoundSource.PLAYERS, 1.0F, 1.1F);
            sp.displayClientMessage(Component.literal("§a[СНАБЖЕНИЕ ПОЛУЧЕНО] §fФильтры x2, Пластины x3, БПЛА и $200!"), true);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    private static void giveOrDrop(ServerPlayer sp, ItemStack stack) {
        if (!sp.getInventory().add(stack)) sp.drop(stack, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(LANDED, tag.getBoolean("Landed"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("Landed", isLanded());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
