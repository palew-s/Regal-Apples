package com.regalapples;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import com.regalapples.mixin.AbstractArrowAccessor;
import com.regalapples.mixin.ThrownTridentAccessor;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Loyalty infusion's recall system, plus the Piercing infusion's arrow target
 * budget and retention rule.
 *
 * <p>Loyalty tridents use vanilla's return movement, unlocked by setting the
 * trident's loyalty acceleration when the owner has the infusion. Returning
 * arrows are moved by this class. In both cases the return path hits each
 * entity once for 20/30/50% (I-III) of the thrown damage and pulls item drops
 * within radius 2/3/5 into the owner's inventory.</p>
 */
public final class LoyaltyEvents {
    private static final Map<AbstractArrow, LoyaltyState> STATES = new WeakHashMap<>();
    private static final float[] DAMAGE_FACTORS = {0.20f, 0.30f, 0.50f};
    private static final int[] PICKUP_RADII = {2, 3, 5};

    private LoyaltyEvents() {
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow)) {
            return;
        }
        ServerLevel level = arrow.level() instanceof ServerLevel serverLevel ? serverLevel : null;
        if (level == null) {
            return;
        }
        Entity ownerEntity = arrow.getOwner();
        if (!(ownerEntity instanceof LivingEntity owner)) {
            return;
        }
        applyPiercing(arrow, owner);
        if (arrow instanceof ThrownTrident trident) {
            applyTridentLoyalty(trident, owner);
        }
        ensureLoyaltyState(arrow, owner);
    }

    @SubscribeEvent
    public static void onEntityTickPre(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow)
                || !(arrow.level() instanceof ServerLevel level)
                || !arrow.isAlive()) {
            return;
        }
        Entity ownerEntity = arrow.getOwner();
        if (!(ownerEntity instanceof LivingEntity owner)) {
            return;
        }

        applyPiercing(arrow, owner);
        if (arrow instanceof ThrownTrident trident) {
            applyTridentLoyalty(trident, owner);
        }
        LoyaltyState state = STATES.get(arrow);
        if (state == null) {
            state = ensureLoyaltyState(arrow, owner);
        }
        if (state == null) {
            return;
        }
        if (!isValidOwner(owner)) {
            abandonRecall(arrow, state);
            return;
        }

        if (state.returning) {
            if (!(arrow instanceof ThrownTrident)) {
                if (isCloseToOwner(arrow, owner) && deliverArrow(arrow, state, level)) {
                    event.setCanceled(true);
                    return;
                }
                homeArrow(arrow, owner, state);
            }
            return;
        }

        if (arrow instanceof ThrownTrident trident) {
            if (trident.isNoPhysics()) {
                beginReturn(arrow, state);
            }
        } else if (((AbstractArrowAccessor) arrow).regalapples$isInGround()) {
            beginReturn(arrow, state);
            homeArrow(arrow, owner, state);
        }
    }

    @SubscribeEvent
    public static void onEntityTickPost(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow)
                || !(arrow.level() instanceof ServerLevel level)
                || !arrow.isAlive()) {
            return;
        }
        LoyaltyState state = STATES.get(arrow);
        if (state == null) {
            return;
        }
        if (!state.returning) {
            // A trident's vanilla tick may have just switched it to return mode.
            if (arrow instanceof ThrownTrident trident && trident.isNoPhysics()) {
                beginReturn(arrow, state);
            }
            return;
        }
        if (!(state.owner.isAlive())) {
            return;
        }

        Vec3 current = arrow.position();
        if (state.lastPos != null) {
            processRecallPath(level, arrow, state, state.lastPos, current);
        }
        state.lastPos = current;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamagePost(LivingDamageEvent.Post event) {
        Entity direct = event.getSource().getDirectEntity();
        if (!(direct instanceof AbstractArrow arrow)) {
            return;
        }
        LoyaltyState state = STATES.get(arrow);
        if (state == null || state.returning || state.damageCaptured) {
            return;
        }
        float original = event.getOriginalDamage();
        if (original > 0.0f) {
            state.thrownDamage = original;
            state.damageCaptured = true;
        }
    }

    /**
     * Called by the arrow mixin instead of vanilla's discard. Returns without
     * discarding when the arrow should be recalled or retained by Piercing.
     */
    public static void onArrowDiscard(AbstractArrow arrow, boolean pierceQuotaReached) {
        if (!(arrow.level() instanceof ServerLevel level)) {
            arrow.discard();
            return;
        }
        Entity ownerEntity = arrow.getOwner();
        if (!(ownerEntity instanceof LivingEntity owner)) {
            arrow.discard();
            return;
        }

        LoyaltyState state = STATES.get(arrow);
        if (state == null) {
            state = ensureLoyaltyState(arrow, owner);
        }
        if (state != null) {
            beginReturn(arrow, state);
            return;
        }
        if (pierceQuotaReached && InfusionEffects.level(owner, Enchantments.PIERCING) > 0) {
            // Retain the arrow after its target budget. Without Loyalty the
            // projectile is converted back into its pickup item at the last
            // target; with Loyalty the recall branch above runs instead.
            boolean canRecover = arrow.pickup == AbstractArrow.Pickup.ALLOWED
                    || (arrow.pickup == AbstractArrow.Pickup.CREATIVE_ONLY
                            && owner instanceof Player player && player.hasInfiniteMaterials());
            if (canRecover) {
                arrow.spawnAtLocation(level, arrow.getPickupItemStackOrigin().copy(), 0.1F);
            }
            arrow.discard();
            return;
        }
        arrow.discard();
    }

    private static LoyaltyState ensureLoyaltyState(AbstractArrow arrow, LivingEntity owner) {
        LoyaltyState existing = STATES.get(arrow);
        int infusion = InfusionEffects.level(owner, Enchantments.LOYALTY);
        if (infusion <= 0) {
            return existing;
        }
        int level = Math.min(infusion, 3);
        if (existing == null) {
            existing = new LoyaltyState(arrow, owner, level);
            STATES.put(arrow, existing);
        } else {
            existing.loyaltyLevel = Math.max(existing.loyaltyLevel, level);
        }
        return existing;
    }

    private static void applyPiercing(AbstractArrow arrow, LivingEntity owner) {
        if (arrow instanceof ThrownTrident) {
            return;
        }
        int infusion = InfusionEffects.level(owner, Enchantments.PIERCING);
        if (infusion <= 0) {
            return;
        }
        int desired = Math.min(infusion, 127);
        if (arrow.getPierceLevel() < desired) {
            ((AbstractArrowAccessor) arrow).regalapples$setPierceLevel((byte) desired);
        }
    }

    private static void applyTridentLoyalty(ThrownTrident trident, LivingEntity owner) {
        int infusion = InfusionEffects.level(owner, Enchantments.LOYALTY);
        if (infusion <= 0) {
            return;
        }
        byte desired = (byte) Math.min(infusion, 3);
        byte current = trident.getEntityData().get(ThrownTridentAccessor.regalapples$getIdLoyalty());
        if (current < desired) {
            trident.getEntityData().set(ThrownTridentAccessor.regalapples$getIdLoyalty(), desired);
        }
    }

    private static void beginReturn(AbstractArrow arrow, LoyaltyState state) {
        if (state.returning) {
            return;
        }
        state.returning = true;
        state.lastPos = arrow.position();
        state.recallHits.clear();
        if (!(arrow instanceof ThrownTrident)) {
            // Stop the current tick's piercing loop; noPhysics is set on the next
            // tick so the hit loop cannot spin with a physics-less arrow.
            ((AbstractArrowAccessor) arrow).regalapples$setPierceLevel((byte) 0);
            // Prevent another player from picking it up before homing starts.
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        }
    }

    private static void homeArrow(AbstractArrow arrow, LivingEntity owner, LoyaltyState state) {
        arrow.setNoPhysics(true);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;

        Vec3 delta = owner.getEyePosition().subtract(arrow.position());
        if (delta.lengthSqr() < 1.0E-6) {
            return;
        }
        arrow.setPosRaw(arrow.getX(), arrow.getY() + delta.y * 0.015 * state.loyaltyLevel, arrow.getZ());
        double acceleration = 0.05 * state.loyaltyLevel;
        arrow.setDeltaMovement(arrow.getDeltaMovement().scale(0.95)
                .add(delta.normalize().scale(acceleration)));
    }

    private static boolean isCloseToOwner(AbstractArrow arrow, LivingEntity owner) {
        double reach = owner.getBbWidth() + 1.0;
        return arrow.position().distanceToSqr(owner.getEyePosition()) < reach * reach;
    }

    private static boolean deliverArrow(AbstractArrow arrow, LoyaltyState state, ServerLevel level) {
        AbstractArrow.Pickup pickup = state.originalPickup;
        if (state.owner instanceof Player player) {
            boolean canTake = pickup == AbstractArrow.Pickup.ALLOWED
                    || (pickup == AbstractArrow.Pickup.CREATIVE_ONLY && player.hasInfiniteMaterials());
            if (canTake) {
                ItemStack stack = arrow.getPickupItemStackOrigin().copy();
                player.getInventory().add(stack);
                if (!stack.isEmpty()) {
                    level.addFreshEntity(new ItemEntity(level, arrow.getX(), arrow.getY(), arrow.getZ(), stack));
                }
            }
        }

        arrow.discard();
        STATES.remove(arrow);
        return true;
    }

    private static boolean isValidOwner(LivingEntity owner) {
        return owner.isAlive() && !(owner instanceof Player player && player.isSpectator());
    }

    private static void abandonRecall(AbstractArrow arrow, LoyaltyState state) {
        if (!(arrow instanceof ThrownTrident)) {
            arrow.discard();
        }
        STATES.remove(arrow);
    }

    private static void processRecallPath(
            ServerLevel level, AbstractArrow arrow, LoyaltyState state, Vec3 from, Vec3 to) {
        LivingEntity owner = state.owner;
        double minX = Math.min(from.x, to.x);
        double minY = Math.min(from.y, to.y);
        double minZ = Math.min(from.z, to.z);
        double maxX = Math.max(from.x, to.x);
        double maxY = Math.max(from.y, to.y);
        double maxZ = Math.max(from.z, to.z);

        float recalledDamage = state.thrownDamage * damageFactor(state.loyaltyLevel);
        if (recalledDamage > 0.0f) {
            AABB hitSearch = new AABB(minX, minY, minZ, maxX, maxY, maxZ).inflate(0.75);
            List<LivingEntity> targets = level.getEntitiesOfClass(
                    LivingEntity.class, hitSearch,
                    target -> target != owner
                            && target.isAlive()
                            && !target.isSpectator()
                            && !state.recallHits.contains(target.getId()));
            for (LivingEntity target : targets) {
                if (!pathTouchesEntity(from, to, target)) {
                    continue;
                }
                DamageSource source = recallDamageSource(level, arrow, owner);
                target.hurtServer(level, source, recalledDamage);
                state.recallHits.add(target.getId());
            }
        }

        if (owner instanceof Player player) {
            int radius = pickupRadius(state.loyaltyLevel);
            AABB pickupSearch = new AABB(minX, minY, minZ, maxX, maxY, maxZ).inflate(radius);
            List<ItemEntity> items = level.getEntitiesOfClass(
                    ItemEntity.class, pickupSearch, ItemEntity::isAlive);
            for (ItemEntity item : items) {
                if (distanceToSegmentSqr(item.position(), from, to) > (double) radius * radius) {
                    continue;
                }
                ItemStack stack = item.getItem().copy();
                player.getInventory().add(stack);
                if (stack.isEmpty()) {
                    item.discard();
                } else {
                    item.setItem(stack);
                }
            }
        }
    }

    private static boolean pathTouchesEntity(Vec3 from, Vec3 to, LivingEntity target) {
        double radius = target.getBbWidth() * 0.5 + 0.5;
        return distanceToSegmentSqr(target.getBoundingBox().getCenter(), from, to) <= radius * radius;
    }

    private static double distanceToSegmentSqr(Vec3 point, Vec3 from, Vec3 to) {
        Vec3 segment = to.subtract(from);
        double lengthSqr = segment.lengthSqr();
        if (lengthSqr < 1.0E-9) {
            return point.distanceToSqr(from);
        }
        double t = point.subtract(from).dot(segment) / lengthSqr;
        t = Math.max(0.0, Math.min(1.0, t));
        return point.distanceToSqr(from.add(segment.scale(t)));
    }

    private static DamageSource recallDamageSource(
            ServerLevel level, AbstractArrow arrow, LivingEntity owner) {
        if (arrow instanceof ThrownTrident) {
            return level.damageSources().trident(arrow, owner);
        }
        return level.damageSources().arrow(arrow, owner);
    }

    private static float damageFactor(int level) {
        return DAMAGE_FACTORS[Math.min(Math.max(level, 1), 3) - 1];
    }

    private static int pickupRadius(int level) {
        return PICKUP_RADII[Math.min(Math.max(level, 1), 3) - 1];
    }

    private static final class LoyaltyState {
        final LivingEntity owner;
        final AbstractArrow.Pickup originalPickup;
        int loyaltyLevel;
        float thrownDamage;
        boolean damageCaptured;
        boolean returning;
        Vec3 lastPos;
        final Set<Integer> recallHits = new HashSet<>();

        LoyaltyState(AbstractArrow arrow, LivingEntity owner, int loyaltyLevel) {
            this.owner = owner;
            this.originalPickup = arrow.pickup;
            this.loyaltyLevel = loyaltyLevel;
            this.thrownDamage = fallbackThrownDamage(arrow);
        }
    }

    private static float fallbackThrownDamage(AbstractArrow arrow) {
        if (arrow instanceof ThrownTrident) {
            return 8.0f;
        }
        double base = ((AbstractArrowAccessor) arrow).regalapples$getBaseDamage();
        double speed = Math.max(1.0, arrow.getDeltaMovement().length());
        return (float) Math.max(1.0, Math.ceil(base * speed));
    }
}
