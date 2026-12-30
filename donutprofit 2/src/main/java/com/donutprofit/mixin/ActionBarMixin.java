package com.donutprofit.mixin;

import com.donutprofit.DonutProfit;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Reads the text the server shows above your hotbar. Changes nothing. */
@Mixin(ClientPacketListener.class)
public class ActionBarMixin {
    @Inject(method = "setActionBarText", at = @At("TAIL"), require = 0)
    private void donutprofit$onActionBar(ClientboundSetActionBarTextPacket packet, CallbackInfo ci) {
        DonutProfit.onActionBar(packet.text().getString());
    }
}
