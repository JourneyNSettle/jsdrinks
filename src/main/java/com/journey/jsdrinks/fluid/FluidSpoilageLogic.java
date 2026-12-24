package com.journey.jsdrinks.fluid;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

import net.dries007.tfc.common.component.fluid.FluidComponent;
import net.dries007.tfc.common.component.fluid.FluidContainerInfo;
import net.dries007.tfc.config.TFCConfig;
import net.dries007.tfc.util.advancements.TFCAdvancements;
import net.dries007.tfc.util.calendar.Calendars;

import com.journey.jsdrinks.JSDConfig;
import com.journey.jsdrinks.registry.JSDDataComponents;

/**
 * Date math for perishable fluids. Nothing ticks: rot is decided when the stack is read,
 * the same way TFC food does it.
 */
public final class FluidSpoilageLogic {
    private FluidSpoilageLogic() {}

    public static boolean isPerishable(Fluid fluid) {
        return FluidSpoilageDefinition.lifetime(fluid) >= 0L;
    }

    public static boolean isPerishable(FluidStack stack) {
        return stack != null && !stack.isEmpty() && isPerishable(stack.getFluid());
    }

    public static boolean isRotten(FluidStack stack) {
        if (!isPerishable(stack)) {
            return false;
        }
        final FluidSpoilage spoilage = stack.get(JSDDataComponents.FLUID_SPOILAGE.get());
        if (spoilage == null) {
            return false;
        }
        if (spoilage.creationDate() == FluidSpoilage.ROTTEN) {
            return true;
        }
        return Calendars.get().getTicks() >= rottenAt(stack, spoilage);
    }

    /**
     * Same fluid, and the same components once our spoilage component is ignored.
     */
    public static boolean canMerge(FluidStack stored, FluidStack incoming) {
        if (stored.isEmpty() || incoming.isEmpty() || !stored.is(incoming.getFluid())) {
            return false;
        }
        final FluidStack left = stored.copy();
        final FluidStack right = incoming.copy();
        left.remove(JSDDataComponents.FLUID_SPOILAGE.get());
        right.remove(JSDDataComponents.FLUID_SPOILAGE.get());
        return FluidStack.isSameFluidSameComponents(left, right);
    }

    public static FluidStack stampedCopy(FluidStack resource, int amount) {
        final FluidStack copy = resource.copyWithAmount(amount);
        if (isPerishable(copy) && !copy.has(JSDDataComponents.FLUID_SPOILAGE.get())) {
            copy.set(JSDDataComponents.FLUID_SPOILAGE.get(), fresh());
        }
        return copy;
    }

    /**
     * The mixture expires when the sooner portion would. The container's decay modifier is kept,
     * and the creation date is moved so the expiry lands on that earlier moment.
     */
    public static void takeEarlierExpiry(FluidStack stored, FluidStack incoming) {
        final FluidSpoilage storedSpoilage = componentOf(stored);
        final FluidSpoilage incomingSpoilage = componentOf(incoming);
        final float modifier = storedSpoilage.modifier();
        final long date = earlierCreation(stored, storedSpoilage, incoming, incomingSpoilage, modifier);
        stored.set(JSDDataComponents.FLUID_SPOILAGE.get(), new FluidSpoilage(date, modifier));
    }

    /**
     * @return a fill result when this fluid is perishable, or {@code null} to leave the original fill alone
     */
    public static FluidComponent.FillInfo fillContainer(FluidStack content, FluidStack input, FluidContainerInfo info) {
        if (input.isEmpty() || !info.canContainFluid(input)) {
            return null;
        }
        final boolean incomingPerishable = isPerishable(input);
        final boolean storedPerishable = isPerishable(content);
        if (!incomingPerishable && !storedPerishable) {
            return null;
        }
        if (content.isEmpty()) {
            if (!incomingPerishable) {
                return null;
            }
            final FluidStack stamped = stampedCopy(input, Math.min(input.getAmount(), info.fluidCapacity()));
            return new FluidComponent.FillInfo(stamped, stamped.getAmount());
        }
        if (!canMerge(content, input)) {
            return null;
        }
        final int room = info.fluidCapacity() - content.getAmount();
        if (room <= 0) {
            return new FluidComponent.FillInfo(content, 0);
        }
        final int filled = Math.min(room, input.getAmount());
        final FluidStack result = content.copyWithAmount(content.getAmount() + filled);
        takeEarlierExpiry(result, input);
        return new FluidComponent.FillInfo(result, filled);
    }

    /**
     * Moves the creation date so the remaining life is scaled by {@code oldModifier / newModifier}.
     *
     * @return {@code true} when the stack changed
     */
    public static boolean setModifier(FluidStack stack, float newModifier) {
        if (!isPerishable(stack) || newModifier <= 0.0f) {
            return false;
        }
        final FluidSpoilage current = stack.get(JSDDataComponents.FLUID_SPOILAGE.get());
        if (current == null) {
            stack.set(JSDDataComponents.FLUID_SPOILAGE.get(), new FluidSpoilage(now(), newModifier));
            return true;
        }
        if (nearly(current.modifier(), newModifier)) {
            return false;
        }
        if (current.creationDate() == FluidSpoilage.ROTTEN) {
            stack.set(JSDDataComponents.FLUID_SPOILAGE.get(), new FluidSpoilage(FluidSpoilage.ROTTEN, newModifier));
            return true;
        }
        final long life = FluidSpoilageDefinition.lifetime(stack.getFluid());
        final long now = now();
        final long remaining = rottenAt(life, current) - now;
        if (remaining <= 0L) {
            stack.set(JSDDataComponents.FLUID_SPOILAGE.get(), new FluidSpoilage(FluidSpoilage.ROTTEN, newModifier));
            return true;
        }
        final double scaled = remaining * (current.modifier() / newModifier);
        final long newRotten = now + (long) scaled;
        final long newCreation = newRotten - scaledLife(life, newModifier);
        stack.set(JSDDataComponents.FLUID_SPOILAGE.get(), new FluidSpoilage(newCreation, newModifier));
        return true;
    }

    public static void poison(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        final RandomSource random = serverPlayer.getRandom();
        if (random.nextFloat() < 0.6f) {
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.HUNGER, 1800, 1));
            if (random.nextFloat() < 0.15f) {
                serverPlayer.addEffect(new MobEffectInstance(MobEffects.POISON, 1800, 0));
            }
        }
        TFCAdvancements.EAT_ROTTEN_FOOD.trigger(serverPlayer);
    }

    public static void addTooltip(FluidStack fluid, Consumer<Component> tooltip) {
        if (!isPerishable(fluid)) {
            return;
        }
        final FluidSpoilage spoilage = fluid.get(JSDDataComponents.FLUID_SPOILAGE.get());
        if (spoilage == null) {
            return;
        }
        if (spoilage.creationDate() == FluidSpoilage.ROTTEN || isRotten(fluid)) {
            tooltip.accept(Component.translatable("tfc.tooltip.food_rotten").withStyle(ChatFormatting.RED));
            return;
        }
        final long rottenDate = rottenAt(fluid, spoilage);
        final MutableComponent expiry = switch (TFCConfig.CLIENT.foodExpiryTooltipStyle.get()) {
            case EXPIRY -> Component.translatable("tfc.tooltip.food_expiry_date", Calendars.CLIENT.getExactTimeAndDate(rottenDate));
            case TIME_LEFT -> Component.translatable("tfc.tooltip.food_expiry_left", Calendars.CLIENT.getTimeDelta(rottenDate - Calendars.CLIENT.getTicks()));
            case BOTH -> Component.translatable("tfc.tooltip.food_expiry_date_and_left", Calendars.CLIENT.getExactTimeAndDate(rottenDate), Calendars.CLIENT.getTimeDelta(rottenDate - Calendars.CLIENT.getTicks()));
            default -> null;
        };
        if (expiry != null) {
            tooltip.accept(expiry.withStyle(ChatFormatting.DARK_GREEN));
        }
        final float modifier = spoilage.modifier();
        final float sealed = JSDConfig.SEALED_BARREL_MODIFIER.get().floatValue();
        final float cellar = JSDConfig.CELLAR_MODIFIER.get().floatValue();
        final float both = sealed * cellar;
        if (nearly(modifier, sealed) || nearly(modifier, both)) {
            tooltip.accept(Component.translatable("tooltip.jsdrinks.fluid_sealed").withStyle(ChatFormatting.AQUA));
        }
        if (nearly(modifier, cellar) || nearly(modifier, both)) {
            tooltip.accept(Component.translatable("tooltip.jsdrinks.fluid_cellar").withStyle(ChatFormatting.AQUA));
        }
    }

    public static List<Component> tooltipLines(FluidStack fluid) {
        final List<Component> lines = new ArrayList<>();
        addTooltip(fluid, lines::add);
        return lines;
    }

    private static FluidSpoilage fresh() {
        return new FluidSpoilage(now(), 1.0f);
    }

    private static FluidSpoilage componentOf(FluidStack stack) {
        final FluidSpoilage present = stack.get(JSDDataComponents.FLUID_SPOILAGE.get());
        return present != null ? present : fresh();
    }

    private static long earlierCreation(FluidStack stored, FluidSpoilage storedSpoilage, FluidStack incoming, FluidSpoilage incomingSpoilage, float modifier) {
        if (storedSpoilage.creationDate() == FluidSpoilage.ROTTEN || incomingSpoilage.creationDate() == FluidSpoilage.ROTTEN) {
            return FluidSpoilage.ROTTEN;
        }
        final long storedExpiry = rottenAt(FluidSpoilageDefinition.lifetime(stored.getFluid()), storedSpoilage);
        final long incomingExpiry = rottenAt(FluidSpoilageDefinition.lifetime(incoming.getFluid()), incomingSpoilage);
        final long earliest = Math.min(storedExpiry, incomingExpiry);
        if (earliest <= now()) {
            return FluidSpoilage.ROTTEN;
        }
        final long life = FluidSpoilageDefinition.lifetime(stored.getFluid());
        long creation = earliest - scaledLife(life, modifier);
        if (creation == FluidSpoilage.ROTTEN) {
            creation--;
        }
        return creation;
    }

    private static long rottenAt(FluidStack stack, FluidSpoilage spoilage) {
        return rottenAt(FluidSpoilageDefinition.lifetime(stack.getFluid()), spoilage);
    }

    private static long rottenAt(long life, FluidSpoilage spoilage) {
        return spoilage.creationDate() + scaledLife(life, spoilage.modifier());
    }

    private static long scaledLife(long life, float modifier) {
        return (long) (life / modifier);
    }

    private static long now() {
        return Calendars.get().getTicks();
    }

    private static boolean nearly(float left, float right) {
        return Math.abs(left - right) < 0.0001f;
    }
}
