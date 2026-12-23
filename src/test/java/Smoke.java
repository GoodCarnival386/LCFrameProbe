import local.lcframeprobe.Probe;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import java.util.jar.JarFile;
import java.io.*;

class Smoke {
    public static void main(String[] args) throws Exception {
        var n = new ClassNode();
        try (var jar = new JarFile(args[0])) {
            new ClassReader(jar.getInputStream(jar.getEntry("net/minecraft/server/MinecraftServer.class"))).accept(n, 0);
        }
        var m = n.methods.stream().filter(x -> x.name.equals("runServer")).findFirst().orElseThrow();
        var capture = new ByteArrayOutputStream();
        var out = System.out;
        System.setOut(new PrintStream(capture));
        try {
            new Probe().export(null,n.name,false,n);
            if (capture.toString().contains("INVALID") || !capture.toString().contains("final runServer()V")) throw new AssertionError();
            capture.reset();
            m.tryCatchBlocks.getFirst().end = new LabelNode();
            new Probe().export(null,n.name,false,n);
            if (!capture.toString().contains("INVALID runServer()V") || !capture.toString().contains(".tickServer")) throw new AssertionError();
            try {
                m.accept(new ClassWriter(ClassWriter.COMPUTE_FRAMES));
                throw new AssertionError();
            } catch (NullPointerException e) { out.println(e); if (!e.getStackTrace()[0].getMethodName().equals("computeAllFrames")) throw e; }
        } finally { System.setOut(out); }
        System.out.println("Smoke OK");
    }
}