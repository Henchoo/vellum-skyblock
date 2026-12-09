package dev.celestia.client.mixin;

import dev.celestia.client.DungeonsClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class DungeonParticlesMixin {
    @Shadow private ClientLevel level;

    @Inject(method = "handleParticleEvent", at = @At("TAIL"))
    private void celestia$observeDragonSpawnCue(ClientboundLevelParticlesPacket packet, CallbackInfo ci) {
        DungeonsClient.observeParticles(level, packet);
    }
}
