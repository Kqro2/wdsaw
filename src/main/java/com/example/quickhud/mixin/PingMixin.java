package com.example.quickhud.mixin;

import com.example.quickhud.QuickHud;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.query.PingResultS2CPacket;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public class PingMixin {
    @Inject(method = "onPingResult", at = @At("TAIL"))
    private void quickhud$measure(PingResultS2CPacket packet, CallbackInfo ci) {
        QuickHud.measuredPing = (int) (Util.getMeasuringTimeMs() - packet.startTime());
    }
}
