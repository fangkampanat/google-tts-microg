import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import com.android.tools.smali.dexlib2.*;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.immutable.ImmutableDexFile;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;

/** Swap the TLS helper in the first released APK. Every other class and file is copied unchanged. */
class ReplaceTls {
    // Google-TTS-MicroG-20260817.01_p0.966249458-arm64-v8a.apk, release v20260817.01_p0.966249458.
    static final String RELEASED = "dc06b9020696c060a3d40aa2d9ac75b933169b55d533ca9b70f2fa2439f72a76";
    static final String DEX = "classes5.dex", HELPER = "Llocal/tts/MicrogTls;", HOOK = "Lioi;";
    static final String INSTALL = HELPER + "->install(Landroid/content/Context;)V";

    static Map<String, ClassDef> classes(DexFile dex) {
        Map<String, ClassDef> classes = new TreeMap<>();
        for (var c : dex.getClasses()) classes.put(c.getType(), c);
        return classes;
    }
    public static void main(String[] args) throws Exception {
        if (args.length != 3) throw new IOException("Expected released APK, helper DEX and new output");
        Path input = Path.of(args[0]), helper = Path.of(args[1]), output = Path.of(args[2]);
        Path dexOut = output.resolveSibling(output.getFileName() + "-" + DEX);
        if (Files.exists(output) || Files.exists(dexOut)) throw new IOException("Output already exists");
        if (!PatchTts.hash(Files.readAllBytes(input)).equals(RELEASED)) throw new IOException("Unexpected input APK");

        var old = classes(DexFileFactory.loadDexContainer(input.toFile(), Opcodes.getDefault())
                .getEntry(DEX).getDexFile());
        var replacement = classes(DexFileFactory.loadDexFile(helper.toFile(), Opcodes.getDefault()));
        if (!old.keySet().equals(Set.of(HELPER, HOOK)) || !replacement.keySet().equals(Set.of(HELPER)))
            throw new IOException("Unexpected classes: " + old.keySet() + " " + replacement.keySet());
        boolean called = false, defined = false;
        for (var m : old.get(HOOK).getMethods())
            if (PatchTts.target(m)) called = PatchTts.refs(m).contains(INSTALL);
        for (var m : replacement.get(HELPER).getMethods())
            if (m.toString().equals(INSTALL)) defined = AccessFlags.PUBLIC.isSet(m.getAccessFlags())
                    && AccessFlags.STATIC.isSet(m.getAccessFlags());
        if (!called || !defined) throw new IOException("Hook and helper do not match");
        DexPool.writeTo(dexOut.toString(), new ImmutableDexFile(Opcodes.getDefault(),
                List.of(replacement.get(HELPER), old.get(HOOK))));

        int copied = 0;
        try (var source = new ZipFile(input.toFile());
             var dest = new ZipOutputStream(Files.newOutputStream(output))) {
            for (var e : Collections.list(source.entries())) {
                if (PatchTts.signature(e.getName())) continue;
                boolean changed = e.getName().equals(DEX);
                byte[] data = changed ? Files.readAllBytes(dexOut) : source.getInputStream(e).readAllBytes();
                var entry = new ZipEntry(e.getName());
                entry.setTime(e.getTime());
                entry.setMethod(e.getMethod());
                if (e.getMethod() == ZipEntry.STORED) {
                    var crc = new CRC32(); crc.update(data);
                    entry.setSize(data.length); entry.setCompressedSize(data.length); entry.setCrc(crc.getValue());
                }
                dest.putNextEntry(entry); dest.write(data); dest.closeEntry();
                if (!changed) copied++;
            }
        }
        System.out.println("Replaced the TLS helper in " + DEX + "; " + copied + " other files copied unchanged");
    }
}
