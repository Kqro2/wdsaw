package com.example.quickhud.mixin;

import com.example.quickhud.QuickHud;
import net.minecraft.client.render.item.tint.ConstantTintSource;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ConstantTintSource.class)
public class WebItemTintMixin {
    @Shadow @Final private int value;

    // 0x010203 marks the cobweb item in items/cobweb.json
    @Inject(method = "getTint", at = @At("HEAD"), cancellable = true)
    private void quickhud$web(ItemStack stack, ClientWorld world, LivingEntity user, CallbackInfoReturnable<Integer> cir) {
        if ((value & 0xFFFFFF) == 0x010203) cir.setReturnValue(QuickHud.webColor());
    }
}
