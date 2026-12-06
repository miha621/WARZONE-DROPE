package com.corvo.abilities.client;

import com.corvo.abilities.CorvoAbilitiesMod;
import com.corvo.abilities.data.CorvoData;
import com.corvo.abilities.network.BlinkC2SPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = CorvoAbilitiesMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class MorphAndInvisibilityRenderer {
    private static final Map<UUID, LivingEntity> MORPH_CACHE = new HashMap<>();
    private static final Map<UUID, String> MORPH_ID_CACHE = new HashMap<>();

    public static void invalidateCache(UUID playerUuid) {
        MORPH_CACHE.remove(playerUuid);
        MORPH_ID_CACHE.remove(playerUuid);
    }

    public static void clearAllCache() {
        MORPH_CACHE.clear();
        MORPH_ID_CACHE.clear();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        for (Player player : mc.level.players()) {
            // Небольшой след дыма + немного синих частичек в момент телепортации
            if (ClientAbilityState.isBlinkShadow(player.getId())) {
                double ox = (mc.level.random.nextDouble() - 0.5) * 0.42;
                double oy = 0.25 + mc.level.random.nextDouble() * 1.15;
                double oz = (mc.level.random.nextDouble() - 0.5) * 0.42;
                mc.level.addParticle(ParticleTypes.SMOKE, player.getX() + ox, player.getY() + oy, player.getZ() + oz, 0.0, 0.008, 0.0);

                double bx = (mc.level.random.nextDouble() - 0.5) * 0.46;
                double by = 0.25 + mc.level.random.nextDouble() * 1.15;
                double bz = (mc.level.random.nextDouble() - 0.5) * 0.46;
                mc.level.addParticle(BlinkC2SPacket.BLUE_BLINK_PARTICLE, player.getX() + bx, player.getY() + by, player.getZ() + bz, 0.0, 0.01, 0.0);
            }

            String morphId = CorvoData.getMorphId(player);
            if (morphId == null || morphId.isEmpty()) continue;

            LivingEntity dummy = getOrCreateMorphEntity(player, morphId);
            if (dummy != null) {
                dummy.tickCount = player.tickCount;
                dummy.xo = player.xo;
                dummy.yo = player.yo;
                dummy.zo = player.zo;
                dummy.setPosRaw(player.getX(), player.getY(), player.getZ());
                float horizontalSpeed = (float) Math.hypot(player.getX() - player.xo, player.getZ() - player.zo) * 4.0F;
                dummy.walkAnimation.update(Math.min(horizontalSpeed, 1.0F), 0.4F);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        Minecraft mc = Minecraft.getInstance();

        // 0. В момент телепортации персонаж становится полностью невидимым (после телепорта — снова нормальный)
        if (ClientAbilityState.isBlinkShadow(player.getId())) {
            event.setCanceled(true);
            return;
        }

        // 1. Невидимость (C): для других игроков полностью невидим, для себя от 3-го лица — призрачный силуэт
        if (CorvoData.isInvisible(player)) {
            event.setCanceled(true);
            if (player == mc.player && player instanceof AbstractClientPlayer acp) {
                renderTintedSilhouette(event, acp, 0.55F, 0.88F, 1.0F, 0.34F, 1.0F);
            }
            return;
        }

        // 2. Превращение в выбранное мирное животное
        String morphId = CorvoData.getMorphId(player);
        if (morphId == null || morphId.isEmpty()) return;

        LivingEntity dummy = getOrCreateMorphEntity(player, morphId);
        if (dummy == null) return;

        event.setCanceled(true);

        dummy.yBodyRot = player.yBodyRot;
        dummy.yBodyRotO = player.yBodyRotO;
        dummy.yHeadRot = player.yHeadRot;
        dummy.yHeadRotO = player.yHeadRotO;
        dummy.setYRot(player.getYRot());
        dummy.yRotO = player.yRotO;
        dummy.setXRot(player.getXRot());
        dummy.xRotO = player.xRotO;
        dummy.hurtTime = player.hurtTime;
        dummy.deathTime = player.deathTime;
        dummy.setOnGround(player.onGround());
        dummy.setShiftKeyDown(player.isShiftKeyDown());

        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        dispatcher.render(
                dummy,
                0.0D, 0.0D, 0.0D,
                player.getYRot(),
                event.getPartialTick(),
                event.getPoseStack(),
                event.getMultiBufferSource(),
                event.getPackedLight()
        );
    }

    private static void renderTintedSilhouette(RenderPlayerEvent.Pre event, AbstractClientPlayer player,
                                               float r, float g, float b, float alpha, float scaleMult) {
        float pt = event.getPartialTick();
        PoseStack poseStack = event.getPoseStack();
        PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();

        model.setAllVisible(true);
        model.crouching = player.isCrouching();
        model.attackTime = player.getAttackAnim(pt);
        model.riding = player.isPassenger();
        model.young = player.isBaby();

        float bodyRot = Mth.rotLerp(pt, player.yBodyRotO, player.yBodyRot);
        float headRot = Mth.rotLerp(pt, player.yHeadRotO, player.yHeadRot);
        float netHeadYaw = Mth.wrapDegrees(headRot - bodyRot);
        float headPitch = Mth.lerp(pt, player.xRotO, player.getXRot());
        float ageInTicks = player.tickCount + pt;
        float walkSpeed = Math.min(1.0F, player.walkAnimation.speed(pt));
        float walkPos = player.walkAnimation.position(pt);

        poseStack.pushPose();
        if (player.isCrouching()) {
            poseStack.translate(0.0D, -0.125D, 0.0D);
        }
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyRot));
        poseStack.scale(-scaleMult, -scaleMult, scaleMult);
        poseStack.scale(0.9375F, 0.9375F, 0.9375F);
        poseStack.translate(0.0F, -1.501F, 0.0F);

        model.prepareMobModel(player, walkPos, walkSpeed, pt);
        model.setupAnim(player, walkPos, walkSpeed, ageInTicks, netHeadYaw, headPitch);

        RenderType ghostType = RenderType.entityTranslucent(player.getSkinTextureLocation());
        VertexConsumer vc = event.getMultiBufferSource().getBuffer(ghostType);
        model.renderToBuffer(poseStack, vc, event.getPackedLight(), OverlayTexture.NO_OVERLAY, r, g, b, alpha);

        poseStack.popPose();
    }

    private static LivingEntity getOrCreateMorphEntity(Player player, String morphId) {
        UUID uuid = player.getUUID();
        String cachedId = MORPH_ID_CACHE.get(uuid);
        LivingEntity cached = MORPH_CACHE.get(uuid);

        if (cached != null && morphId.equals(cachedId) && cached.level() == player.level()) {
            return cached;
        }

        ResourceLocation rl = ResourceLocation.tryParse(morphId);
        if (rl == null) return null;

        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(rl);
        if (type == null) return null;

        try {
            Entity created = type.create(player.level());
            if (created instanceof LivingEntity living) {
                MORPH_CACHE.put(uuid, living);
                MORPH_ID_CACHE.put(uuid, morphId);
                return living;
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
