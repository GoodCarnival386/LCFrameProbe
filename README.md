# LCFrameProbe

A temporary NeoForge diagnostic mod for developers investigating ASM failures such as
`MethodWriter.computeAllFrames: handlerRangeBlock is null`. It inspects the in-memory
exception tables of `net.minecraft.server.MinecraftServer` before ASM writes the class.
It needs neither Legacy Connector nor a successful Mixin class export.

## Use

The original probe was tested on Minecraft 1.21.1, NeoForge 21.1.268, Java 21,
Mixin 0.8.7 and ASM 9.10.1. Other combinations are unverified.

1. Build the JAR below or download the `lcframeprobe` artifact from a successful Actions run and unzip it.
2. Put **one** `lcframeprobe-*.jar` in the affected instance's `mods` directory. Leave all other mods unchanged.
3. Launch once. Search `logs/latest.log` or `logs/debug.log` for `[LCFrameProbe]`. No JVM flags are needed.
4. Save the relevant lines, then remove the probe. Redact account details and local paths before sharing logs.

## Read the output

```text
[LCFrameProbe] registered
[LCFrameProbe] before handlers=42
[LCFrameProbe] marker handlers=47
[LCFrameProbe] final INVALID createLevels(Lnet/minecraft/server/level/progress/ChunkProgressListener;)V [-1,-1) -> -1 java/lang/Throwable size=29
[LCFrameProbe] final handlers=47
```

`before` is the extension's pre-apply callback, `marker` is the empty marker mixin's post-apply callback,
and `final` is the Mixin export callback, not necessarily the last transformation in the loader.
Only the first observation per stage is logged. The final stage lists all ranges.

`[start,end) -> handler` uses **instruction indices**, not byte offsets. Labels, frames and line numbers
do not increment the index. `-1` means the referenced label was not found in the method's instruction list.
The probe also flags empty or reversed ranges and handlers beyond the last instruction. For flagged methods
it lists direct method calls to help narrow down likely interactions. A call name alone does not prove fault.

In the original case, the same method after removing an unnecessary constructor argument injection had
369 instructions and valid ranges `[165,180) -> 181` and `[186,190) -> 191`. These numbers are not universal.

The probe does not repair bytecode, recompute frames, or verify the entire class. A clean report only rules
out the checked structural errors at the observed stages. To inspect another class, change both the internal
name in `Probe.java` and the dotted target in `ServerMarker.java`, then adapt the tests and rebuild.

## Build and test

Use JDK 21. The included Gradle wrapper downloads Gradle and dependencies on first use.
No game files are required for the default synthetic test.

```powershell
.\gradlew.bat clean build
```

```sh
bash gradlew clean build
```

Output: `build/libs/lcframeprobe-1.0.0.jar`. ASM and Mixin are provided by the game, not bundled.

Optional smoke test: point `clientJar` at a local patched NeoForge client JAR containing the named
`MinecraftServer` class. It checks the original method and deliberately detaches a label **in memory**
to reproduce the ASM exception. The expected exception followed by `Smoke OK` indicates success.

```sh
bash gradlew smoke "-PclientJar=/path/to/neoforge-21.1.268-client.jar"
```

Do not commit or distribute game or third-party mod JARs. The Gradle wrapper is tracked separately.

## License

MIT for LCFrameProbe. The Gradle wrapper is distributed under the Apache License 2.0.