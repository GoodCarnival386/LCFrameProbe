package local.lcframeprobe;

import java.util.*;
import org.objectweb.asm.tree.*;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.extensibility.*;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.mixin.transformer.ext.*;

public final class Probe implements IMixinConfigPlugin, IExtension {
    private final Set<String> seen = new HashSet<>();
    public void onLoad(String pkg) {
        try {
            var transformer = (IMixinTransformer) MixinEnvironment.getCurrentEnvironment().getActiveTransformer();
            ((Extensions) transformer.getExtensions()).add(this);
            System.out.println("[LCFrameProbe] registered");
        } catch (Throwable ex) { System.err.println("[LCFrameProbe] registration: " + ex); }
    }
    public String getRefMapperConfig() { return null; }
    public List<String> getMixins() { return List.of(); }
    public boolean shouldApplyMixin(String t, String m) { return true; }
    public void acceptTargets(Set<String> a, Set<String> b) {}
    public void preApply(String t, ClassNode n, String m, IMixinInfo i) {}
    public void postApply(String t, ClassNode n, String m, IMixinInfo i) { inspect("marker", n); }
    public boolean checkActive(MixinEnvironment env) { return true; }
    public void preApply(ITargetClassContext context) { inspect("before", context.getClassNode()); }
    public void postApply(ITargetClassContext context) {}
    public void export(MixinEnvironment env, String name, boolean force, ClassNode n) { inspect("final", n); }

    private void inspect(String stage, ClassNode n) {
        if (!"net/minecraft/server/MinecraftServer".equals(n.name) || !seen.add(stage)) return;
        try {
            int count = 0;
            for (MethodNode m : n.methods) {
                if (m.tryCatchBlocks == null || m.tryCatchBlocks.isEmpty()) continue;
                var offsets = new IdentityHashMap<LabelNode,Integer>();
                int pc = 0;
                for (var x = m.instructions.getFirst(); x != null; x = x.getNext()) {
                    if (x instanceof LabelNode l) offsets.put(l, pc);
                    if (x.getOpcode() >= 0) pc++;
                }
                boolean bad = false;
                for (var h : m.tryCatchBlocks) {
                    count++;
                    int a = offsets.getOrDefault(h.start,-1), b = offsets.getOrDefault(h.end,-1), c = offsets.getOrDefault(h.handler,-1);
                    boolean invalid = a < 0 || a >= b || c < 0 || c >= pc;
                    bad |= invalid;
                    if (invalid || stage.equals("final")) System.out.println("[LCFrameProbe] " + stage + (invalid ? " INVALID " : " ") + m.name + m.desc + " [" + a + "," + b + ") -> " + c + " " + h.type + " size=" + pc);
                }
                if (bad) {
                    pc = 0;
                    for (var x = m.instructions.getFirst(); x != null; x = x.getNext()) {
                        if (x instanceof MethodInsnNode call) System.out.println("[LCFrameProbe] " + pc + " " + call.owner + "." + call.name);
                        if (x.getOpcode() >= 0) pc++;
                    }
                }
            }
            System.out.println("[LCFrameProbe] " + stage + " handlers=" + count);
        } catch (Throwable ex) { System.err.println("[LCFrameProbe] " + stage + ": " + ex); }
    }
}