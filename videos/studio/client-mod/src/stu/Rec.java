package stu;
import java.io.*;import java.nio.*;import java.nio.channels.FileChannel;import java.nio.file.*;import java.util.*;
import net.minecraft.class_156;import net.minecraft.class_310;
import org.lwjgl.opengl.GL11;import org.lwjgl.opengl.GL30;import org.lwjgl.BufferUtils;
public class Rec implements net.fabricmc.api.ClientModInitializer {
    public static boolean on; public static long base; public static int i, warm, frames, W, H; public static double fps; static float[][] cam; static Process ff; static OutputStream out; static ByteBuffer px; static byte[] row; static boolean hud, wrapped; static java.util.function.LongSupplier clock;
    static MappedByteBuffer shm; static long permits;
    static final Path CMD = Path.of("/dev/shm/stu.cmd"), DONE = Path.of("/dev/shm/stu.done");
    public void onInitializeClient() {
        try { shm = FileChannel.open(Path.of("/dev/shm/stu.bin"), StandardOpenOption.CREATE, StandardOpenOption.READ, StandardOpenOption.WRITE).map(FileChannel.MapMode.READ_WRITE, 0, 64); shm.putLong(0, 0); } catch (IOException e) { throw new RuntimeException(e); }
    }
    public static long nanos() { return base + (long) (i * 1e9 / fps); }
    static long virt = 1_000_000_000L, lastReal;
    /** shader clock: never zero, never a big jump (both give NaN in the shader history) */
    public static long iris(long t) { long d = Math.max(5_000_000L, Math.min(80_000_000L, t - lastReal)); lastReal = t; return virt += on ? (long) (1e9 / Math.max(10, fps)) : d; }
    static double[] ts; static int tsAt = -1; static float[] cur;
    /** x y z yaw pitch fov roll [follow cx cy cz]: follow 0..1 = move and look with the middle of the fight (written by the server) */
    public static float[] cam() {
        if (!on) return null; float[] c = cam[Math.max(0, Math.min(cam.length - 1, i - warm))]; if (c.length < 11 || c[7] <= 0) return c;
        if (tsAt != i) { tsAt = i; double[] t = {shm.getDouble(24), shm.getDouble(32), shm.getDouble(40)}; if (ts == null || i == 0) ts = t; double k = 1 - Math.exp(-(1 / fps) * 5); for (int q = 0; q < 3; q++) ts[q] += (t[q] - ts[q]) * k;
            double w = c[7], x = c[0] + w * (ts[0] - c[8]), y = c[1] + w * (ts[1] - c[9]), z = c[2] + w * (ts[2] - c[10]), a = Math.toRadians(c[3]), b = Math.toRadians(c[4]), dx = -Math.sin(a) * Math.cos(b), dy = -Math.sin(b), dz = Math.cos(a) * Math.cos(b), ex = ts[0] - x, ey = ts[1] + 1.05 - y, ez = ts[2] - z, l = Math.sqrt(ex * ex + ey * ey + ez * ez);
            dx += w * (ex / l - dx); dy += w * (ey / l - dy); dz += w * (ez / l - dz); cur = c.clone(); cur[0] = (float) x; cur[1] = (float) y; cur[2] = (float) z; cur[3] = (float) Math.toDegrees(Math.atan2(-dx, dz)); cur[4] = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))); }
        return cur;
    }
    public static void tick() { if (on) shm.putLong(8, ++permits); }
    public static void frame() {
        try {
            if (!wrapped) { wrapped = true; var old = class_156.field_1128; class_156.field_1128 = () -> on ? nanos() : old.getAsLong(); clock = old; }
            if (!on) { if (Files.exists(CMD)) start(); return; }
            long t = System.currentTimeMillis();
            if (i >= warm) {
                int fb = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING); GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, 0); GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1); px.clear();
                GL11.glReadPixels(0, 0, W, H, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, px); GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fb); px.get(0, row); out.write(row);
            }
            i++;
            while (shm.getLong(16) < permits && System.currentTimeMillis() - t < 4000) Thread.sleep(1);
            Thread.sleep(15);
            Files.writeString(Path.of("/dev/shm/stu.at"), (i - warm) + "/" + frames);
            if (i >= warm + frames || Files.deleteIfExists(Path.of("/dev/shm/stu.abort"))) stop();
        } catch (Exception e) { e.printStackTrace(); on = false; shm.putLong(0, 0); }
    }
    static void start() throws Exception {
        String[] a = Files.readString(CMD).trim().split("\\s+"); Files.delete(CMD); Files.deleteIfExists(DONE);
        frames = Integer.parseInt(a[0]); warm = Integer.parseInt(a[1]); fps = Double.parseDouble(a[2]);
        List<float[]> l = new ArrayList<>(); for (String s : Files.readAllLines(Path.of(a[4]))) { String[] p = s.trim().split("\\s+"); float[] f = new float[p.length]; for (int k = 0; k < f.length; k++) f[k] = Float.parseFloat(p[k]); l.add(f); } cam = l.toArray(new float[0][]);
        var mc = class_310.method_1551(); W = mc.method_22683().method_4489(); H = mc.method_22683().method_4506(); px = BufferUtils.createByteBuffer(W * H * 3); row = new byte[W * H * 3];
        ff = new ProcessBuilder("ffmpeg", "-nostdin", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", W + "x" + H, "-r", a[2], "-i", "-", "-vf", "vflip", "-c:v", "libx264", "-preset", "veryfast", "-crf", "9", "-pix_fmt", "yuv420p", a[3]).redirectErrorStream(true).redirectOutput(new File("/tmp/stu-ff.log")).start(); out = new BufferedOutputStream(ff.getOutputStream(), 1 << 20);
        mc.field_1730 = false; hud = mc.field_1690.field_1842; mc.field_1690.field_1842 = true; permits = 0; i = 0; base = clock.getAsLong(); shm.putLong(8, 0); shm.putLong(16, 0); shm.putLong(0, 1); on = true;
    }
    static void stop() throws Exception { on = false; shm.putLong(0, 0); out.close(); ff.waitFor(); class_310.method_1551().field_1690.field_1842 = hud; Files.writeString(DONE, "ok"); }
}
