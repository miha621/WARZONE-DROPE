package com.warzone.drop.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.Locale;

/**
 * Кастомный 3D Босс-Охранник ГУЛАГа (Warzone v3.5.5):
 * - Поддержка настраиваемого ХП от 0 до бесконечности (∞) из пульта ГУЛАГа!
 * - Обходит ванильный потолок Minecraft (1024 HP) через точный перехват финального урона
 *   (полная совместимость с бронёй, критическими попаданиями и модом TaCZ).
 */
public class GulagBossEntity extends Monster {
    private double customMaxHp = 120.0D;
    private double customHp = 120.0D;
    private boolean customHpActive = false;
    private boolean infiniteHp = false;
    private boolean zeroHpBoss = false;

    private transient boolean capturingDamage = false;
    private transient float capturedDamage = 0.0F;

    public GulagBossEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 120.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.295D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.45D)
                .add(Attributes.FOLLOW_RANGE, 42.0D);
    }

    /**
     * Задаёт боссу любое здоровье от 0 до бесконечности (включая значения > 1024 и режим ∞).
     */
    public void configureBossHealth(double maxHp, boolean infinite) {
        AttributeInstance attr = this.getAttribute(Attributes.MAX_HEALTH);

        if (infinite || Double.isInfinite(maxHp)) {
            this.infiniteHp = true;
            this.customHpActive = false;
            this.zeroHpBoss = false;
            this.customMaxHp = Double.POSITIVE_INFINITY;
            this.customHp = Double.POSITIVE_INFINITY;
            if (attr != null) attr.setBaseValue(1024.0D);
            super.setHealth(1024.0F);
            return;
        }

        double safeHp = (Double.isNaN(maxHp) || maxHp < 0.0D) ? 0.0D : maxHp;
        if (safeHp <= 0.0D) {
            this.infiniteHp = false;
            this.customHpActive = false;
            this.zeroHpBoss = true;
            this.customMaxHp = 0.0D;
            this.customHp = 0.0D;
            if (attr != null) attr.setBaseValue(1.0D);
            super.setHealth(0.01F); // Умирает мгновенно при открытии ворот (чтобы не ломать кат-сцену)
            return;
        }

        this.infiniteHp = false;
        this.zeroHpBoss = false;
        this.customMaxHp = safeHp;
        this.customHp = safeHp;

        if (safeHp <= 1024.0D) {
            this.customHpActive = false;
            if (attr != null) attr.setBaseValue(Math.max(1.0D, safeHp));
            super.setHealth((float) Math.max(0.01D, safeHp));
        } else {
            // Значения > 1024 HP: держим ванильный атрибут на 1024 и ведём точный учёт double HP!
            this.customHpActive = true;
            if (attr != null) attr.setBaseValue(1024.0D);
            super.setHealth(1024.0F);
        }
    }

    public boolean isInfiniteHp() { return this.infiniteHp; }
    public boolean isZeroHpBoss() { return this.zeroHpBoss; }

    public double getEffectiveHp() {
        if (this.infiniteHp) return Double.POSITIVE_INFINITY;
        if (this.zeroHpBoss) return 0.0D;
        if (this.customHpActive) return Math.max(0.0D, this.customHp);
        return Math.max(0.0D, this.getHealth());
    }

    public double getEffectiveMaxHp() {
        if (this.infiniteHp) return Double.POSITIVE_INFINITY;
        if (this.zeroHpBoss) return 0.0D;
        if (this.customHpActive) return this.customMaxHp;
        return this.customMaxHp > 0.0D ? this.customMaxHp : this.getMaxHealth();
    }

    public float getBossBarProgress() {
        if (this.infiniteHp) return 1.0F;
        if (this.zeroHpBoss) return 0.0F;
        double max = getEffectiveMaxHp();
        if (max <= 0.0D) return 0.0F;
        return Mth.clamp((float) (getEffectiveHp() / max), 0.0F, 1.0F);
    }

    public static String formatHp(double hp) {
        if (Double.isInfinite(hp)) return "∞";
        if (Double.isNaN(hp) || hp <= 0.0D) return "0";
        if (hp < 10.0D && Math.abs(hp - Math.rint(hp)) > 0.05D) {
            return String.format(Locale.ROOT, "%.1f", hp);
        }
        if (hp < 1_000_000_000.0D) {
            return String.valueOf((long) Math.ceil(hp));
        }
        if (hp < 1_000_000_000_000.0D) {
            return String.format(Locale.ROOT, "%.2fB", hp / 1_000_000_000.0D);
        }
        return String.format(Locale.ROOT, "%.2e", hp);
    }

    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        if (this.isInvulnerableTo(source)) return;

        // /kill и пустота всегда могут убрать даже бессмертного босса
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            this.infiniteHp = false;
            this.customHpActive = false;
            this.zeroHpBoss = false;
            this.customHp = 0.0D;
            super.actuallyHurt(source, amount);
            return;
        }

        if (this.infiniteHp) {
            // Хитмаркеры и анимация попадания работают, но ХП бесконечно и не убывает!
            super.setHealth(this.getMaxHealth());
            return;
        }

        if (this.customHpActive) {
            float baseHp = this.getMaxHealth();
            super.setHealth(baseHp);
            this.capturingDamage = true;
            this.capturedDamage = 0.0F;
            try {
                super.actuallyHurt(source, amount);
            } finally {
                this.capturingDamage = false;
            }
            if (this.capturedDamage > 0.0F) {
                this.customHp = Math.max(0.0D, this.customHp - this.capturedDamage);
            }
            if (this.customHp <= 0.0D) {
                super.setHealth(0.0F);
            } else {
                float ratio = (float) Mth.clamp(this.customHp / Math.max(1.0D, this.customMaxHp), 0.001D, 1.0D);
                super.setHealth(Math.max(1.0F, ratio * baseHp));
            }
            return;
        }

        super.actuallyHurt(source, amount);
    }

    @Override
    public void setHealth(float health) {
        if (this.capturingDamage) {
            float dmg = this.getMaxHealth() - health;
            if (dmg > 0.0F) {
                this.capturedDamage += dmg;
            }
            return;
        }
        super.setHealth(health);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putDouble("WzCustomMaxHp", this.customMaxHp);
        tag.putDouble("WzCustomHp", this.customHp);
        tag.putBoolean("WzCustomHpActive", this.customHpActive);
        tag.putBoolean("WzInfiniteHp", this.infiniteHp);
        tag.putBoolean("WzZeroHpBoss", this.zeroHpBoss);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("WzCustomMaxHp")) this.customMaxHp = tag.getDouble("WzCustomMaxHp");
        if (tag.contains("WzCustomHp")) this.customHp = tag.getDouble("WzCustomHp");
        if (tag.contains("WzCustomHpActive")) this.customHpActive = tag.getBoolean("WzCustomHpActive");
        if (tag.contains("WzInfiniteHp")) this.infiniteHp = tag.getBoolean("WzInfiniteHp");
        if (tag.contains("WzZeroHpBoss")) this.zeroHpBoss = tag.getBoolean("WzZeroHpBoss");
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15D, true));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.VINDICATOR_AMBIENT; }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.VINDICATOR_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.VINDICATOR_DEATH; }

    @Override
    protected boolean shouldDespawnInPeaceful() { return false; }

    @Override
    public boolean removeWhenFarAway(double distSq) { return false; }
}
