package com.chocoboy.create_henry.content.items;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
public class MilkshakeItem extends Item {
    public MilkshakeItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity livingEntity) {
        var result = super.finishUsingItem(stack, level, livingEntity);
        if (livingEntity instanceof Player player && !player.getAbilities().instabuild) {
            if (result.isEmpty()) return Items.GLASS_BOTTLE.getDefaultInstance();
            var bottle = Items.GLASS_BOTTLE.getDefaultInstance();
            if (!player.getInventory().add(bottle)) player.drop(bottle, false);
        }
        return result;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 21;
    }

    @Override
    public @NotNull UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }
}