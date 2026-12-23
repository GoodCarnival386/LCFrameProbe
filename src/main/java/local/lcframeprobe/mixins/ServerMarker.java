package local.lcframeprobe.mixins;
import org.spongepowered.asm.mixin.Mixin;
@Mixin(targets = "net.minecraft.server.MinecraftServer", priority = 1, remap = false)
abstract class ServerMarker {}