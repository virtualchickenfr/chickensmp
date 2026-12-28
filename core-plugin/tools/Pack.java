import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;

/**
 * Pack <core classes jar> <folder with the original jars> <modules.txt> <commands.txt> <order.txt> <out.jar>
 * Copies the classes of every module unchanged, only the type JavaPlugin becomes our Module.
 */
public class Pack {
    public static void main(String[] a) throws Exception {
        Remapper map = new Remapper(Opcodes.ASM9) {
            @Override public String map(String n) { return n.equals("org/bukkit/plugin/java/JavaPlugin") ? "net/chickensmp/core/Module" : n; }
        };
        TreeMap<String, byte[]> out = new TreeMap<>();
        try (ZipFile z = new ZipFile(a[0])) {
            for (ZipEntry e : Collections.list(z.entries())) if (!e.isDirectory() && !e.getName().startsWith("META-INF/")) out.put(e.getName(), z.getInputStream(e).readAllBytes());
        }
        out.put("modules.txt", Files.readAllBytes(Path.of(a[2])));
        out.put("commands.txt", Files.readAllBytes(Path.of(a[3])));
        out.put("order.txt", Files.readAllBytes(Path.of(a[4])));
        for (String m : Files.readAllLines(Path.of(a[2]))) {
            if (m.isBlank()) continue;
            File[] f = new File(a[1]).listFiles((d, n) -> n.matches(java.util.regex.Pattern.quote(m) + "(-[0-9].*)?\\.jar"));
            if (f == null || f.length != 1) throw new IllegalStateException(m + ": " + Arrays.toString(f));
            int n = 0;
            try (ZipFile z = new ZipFile(f[0])) {
                for (ZipEntry e : Collections.list(z.entries())) {
                    if (e.isDirectory() || e.getName().startsWith("META-INF/")) continue;
                    byte[] b = z.getInputStream(e).readAllBytes();
                    String name = e.getName();
                    if (name.endsWith(".class")) {
                        ClassWriter w = new ClassWriter(0);
                        new ClassReader(b).accept(new ClassRemapper(w, map), 0);
                        b = w.toByteArray();
                        n++;
                    } else name = "modules/" + m + "/" + name;
                    if (out.put(name, b) != null) throw new IllegalStateException("twice: " + name + " (" + m + ")");
                }
            }
            System.out.println(f[0].getName() + ": " + n + " classes");
        }
        Manifest mf = new Manifest();
        mf.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        mf.getMainAttributes().putValue("paperweight-mappings-namespace", "mojang");
        try (JarOutputStream o = new JarOutputStream(new FileOutputStream(a[5]), mf)) {
            for (var e : out.entrySet()) {
                ZipEntry z = new ZipEntry(e.getKey());
                z.setTime(0);
                o.putNextEntry(z);
                o.write(e.getValue());
            }
        }
    }
}
