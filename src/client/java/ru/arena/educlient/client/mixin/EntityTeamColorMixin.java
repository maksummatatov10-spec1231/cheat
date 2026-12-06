package ru.arena.educlient.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.Entity;

import ru.arena.educlient.client.module.modules.GlowEspModule;

/**
 * Feeds the per-category colours of GlowESP into vanilla's glow renderer.
 *
 * <p>{@code EntityRenderer} reads {@code entity.getTeamColor()} to pick the
 * outline colour (see 26.3 sources, EntityRenderer#extractRenderState), so
 * overriding it here changes only the outline colour and nothing else. The
 * vanilla value is returned untouched whenever GlowESP did not tag the entity.</p>
 */
@Mixin(Entity.class)
public abstract class EntityTeamColorMixin {
	@Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
	private void educlient$glowColour(CallbackInfoReturnable<Integer> cir) {
		GlowEspModule module = GlowEspModule.instance();

		if (module == null || !module.isEnabled()) {
			return;
		}

		Entity self = (Entity) (Object) this;

		if (!self.isCurrentlyGlowing()) {
			return;
		}

		// EntityRenderer wraps this value with ARGB.opaque(...); returning a full
		// ARGB value keeps the per-category colour instead of the white fallback.
		int colour = module.colorFor(self);

		if (colour != 0) {
			cir.setReturnValue(colour);
		}
	}
}
