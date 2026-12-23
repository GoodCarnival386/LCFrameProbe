package local.lcframeprobe;

import static org.junit.jupiter.api.Assertions.*;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

class ProbeTest {
    @Test
    void reportsDetachedAndEmptyRangesWithoutEditingInstructions() {
        var node = new ClassNode();
        node.name = "net/minecraft/server/MinecraftServer";
        var method = new MethodNode(Opcodes.ACC_STATIC, "example", "()V", null, null);
        node.methods.add(method);
        var start = new LabelNode();
        var end = new LabelNode();
        var handler = new LabelNode();
        method.instructions.add(start);
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        method.instructions.add(end);
        method.instructions.add(handler);
        method.instructions.add(new InsnNode(Opcodes.ATHROW));
        var range = new TryCatchBlockNode(start, end, handler, null);
        method.tryCatchBlocks.add(range);
        var original = method.instructions.toArray();
        var output = new ByteArrayOutputStream();
        var previous = System.out;
        try (var stream = new PrintStream(output)) {
            System.setOut(stream);
            new Probe().export(null, node.name, false, node);
            assertTrue(output.toString().contains("final example()V [0,1) -> 1"));
            range.end = start;
            new Probe().export(null, node.name, false, node);
            assertTrue(output.toString().contains("INVALID example()V [0,0)"));
            range.end = new LabelNode();
            new Probe().export(null, node.name, false, node);
            assertTrue(output.toString().contains("INVALID example()V [0,-1)"));
            assertArrayEquals(original, method.instructions.toArray());
        } finally {
            System.setOut(previous);
        }
    }
}