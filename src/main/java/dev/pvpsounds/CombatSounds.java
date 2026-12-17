package dev.pvpsounds;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import dev.pvpsounds.config.PvpSoundsConfig;
import dev.pvpsounds.config.SoundRule;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.ActionResult;

/**
 * Detects the PvP events and triggers the configured sounds. Client side only, no mixins.
 *
 * - Hit: after you attack a player we watch their hurtTime; a rise means damage landed.
 * - Crit: same conditions vanilla uses, evaluated at the moment of the swing.
 * - Shield disable: you hit a blocking player with an axe and their shield drops shortly after.
 * - XP bottle / splash potion: when you right-click with the item.
 */
public final class CombatSounds {
	private static final class Pending {
		final int targetId;
		final boolean crit;
		final boolean shieldCase;
		int age;
		int lastHurt;

		Pending(int targetId, boolean crit, boolean shieldCase, int lastHurt) {
			this.targetId = targetId;
			this.crit = crit;
			this.shieldCase = shieldCase;
			this.lastHurt = lastHurt;
		}
	}

	private static final List<Pending> PENDING = new ArrayList<>();

	private CombatSounds() {
	}

	public static void init() {
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			onAttack(player, entity);
			return ActionResult.PASS;
		});
		UseItemCallback.EVENT.register((player, world, hand) -> {
			if (world.isClient()) {
				onUse(player, player.getStackInHand(hand));
			}
			return ActionResult.PASS;
		});
		ClientTickEvents.END_CLIENT_TICK.register(client -> onTick(client));
	}

	// ------------------------------------------------------------------ attacks

	private static void onAttack(PlayerEntity player, Entity entity) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (player != mc.player || !(entity instanceof PlayerEntity target)) {
			return;
		}
		if (target == player || target.isSpectator() || player.isSpectator()) {
			return;
		}

		boolean crit = isCrit(player);
		boolean shieldCase = isBlockingWithShield(target) && player.getMainHandStack().isIn(ItemTags.AXES);

		if (PENDING.size() >= 16) {
			PENDING.remove(0);
		}
		PENDING.add(new Pending(target.getId(), crit, shieldCase, target.hurtTime));
	}

	private static boolean isCrit(PlayerEntity p) {
		return p.getAttackCooldownProgress(0.5f) > 0.9f
				&& p.fallDistance > 0.0
				&& !p.isOnGround()
				&& !p.isClimbing()
				&& !p.isTouchingWater()
				&& !p.hasStatusEffect(StatusEffects.BLINDNESS)
				&& !p.hasVehicle()
				&& !p.isSprinting();
	}

	private static boolean isBlockingWithShield(PlayerEntity p) {
		return p.isUsingItem() && p.getActiveItem().isOf(Items.SHIELD);
	}

	private static void onTick(MinecraftClient client) {
		ClientWorld world = client.world;
		if (world == null || client.player == null) {
			PENDING.clear();
			return;
		}
		int window = PvpSoundsConfig.get().confirmWindowTicks;

		Iterator<Pending> it = PENDING.iterator();
		while (it.hasNext()) {
			Pending p = it.next();
			p.age++;

			Entity e = world.getEntityById(p.targetId);
			if (!(e instanceof PlayerEntity target)) {
				it.remove();
				continue;
			}

			int hurt = target.hurtTime;
			if (hurt > p.lastHurt) {
				fireHit(p);
				it.remove();
				continue;
			}
			p.lastHurt = hurt;

			if (p.shieldCase && !isBlockingWithShield(target)) {
				SoundPlayer.play(PvpSoundsConfig.get().shieldBreak);
				it.remove();
				continue;
			}

			if (p.age >= window) {
				it.remove();
			}
		}
	}

	private static void fireHit(Pending p) {
		PvpSoundsConfig cfg = PvpSoundsConfig.get();
		if (p.crit && cfg.crit.enabled) {
			SoundPlayer.play(cfg.crit);
			if (!cfg.critReplacesHit) {
				SoundPlayer.play(cfg.hit);
			}
		} else {
			SoundPlayer.play(cfg.hit);
		}
	}

	// ------------------------------------------------------------------ items

	private static void onUse(PlayerEntity player, ItemStack stack) {
		if (player != MinecraftClient.getInstance().player || player.isSpectator()) {
			return;
		}
		PvpSoundsConfig cfg = PvpSoundsConfig.get();

		if (stack.isOf(Items.EXPERIENCE_BOTTLE)) {
			SoundPlayer.play(cfg.expBottle);
		} else if (stack.isOf(Items.SPLASH_POTION)) {
			SoundRule specific = cfg.potions.get(potionId(stack));
			if (specific != null && specific.enabled) {
				SoundPlayer.play(specific);
			} else {
				SoundPlayer.play(cfg.splashAny);
			}
		}
	}

	/** "strong_healing", "swiftness", ... or "" for potions without a base potion. */
	private static String potionId(ItemStack stack) {
		PotionContentsComponent contents = stack.get(DataComponentTypes.POTION_CONTENTS);
		if (contents == null) {
			return "";
		}
		return contents.potion()
				.flatMap(entry -> entry.getKey())
				.map(key -> key.getValue().getPath())
				.orElse("");
	}
}
