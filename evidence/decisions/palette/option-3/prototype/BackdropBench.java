import java.util.Arrays;
import java.util.Random;

/** Times the per-pixel work of option 3 on the JVM at large-phone sizes (1344 x 2992 px, xxhdpi). */
public class BackdropBench {
    static final float[] DECODE = new float[256];
    static final byte[] ENCODE = new byte[4096];
    static {
        for (int i = 0; i < 256; i++) { double c = i / 255.0; DECODE[i] = (float) (c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4)); }
        for (int i = 0; i < 4096; i++) { double l = i / 4095.0; double e = l <= 0.0031308 ? l * 12.92 : 1.055 * Math.pow(l, 1 / 2.4) - 0.055; ENCODE[i] = (byte) Math.round(e * 255); }
    }
    static float tone(float y) { return y > 216f / 24389f ? 116f * (float) Math.cbrt(y) - 16f : y * (24389f / 27f); }
    static float yOfTone(float t) { if (t > 8f) { float f = (t + 16f) / 116f; return f * f * f; } return t / (24389f / 27f); }

    static void boxPass(float[] src, float[] dst, int w, int h, int r, boolean horizontal) {
        float inv = 1f / (2 * r + 1);
        int outer = horizontal ? h : w, inner = horizontal ? w : h;
        for (int o = 0; o < outer; o++) {
            for (int c = 0; c < 3; c++) {
                float sum = 0;
                for (int i = -r - 1; i < r; i++) sum += src[idx(o, Math.max(0, Math.min(inner - 1, i)), w, horizontal) * 3 + c];
                for (int i = 0; i < inner; i++) {
                    sum += src[idx(o, Math.min(inner - 1, i + r), w, horizontal) * 3 + c];
                    sum -= src[idx(o, Math.max(0, i - r - 1), w, horizontal) * 3 + c];
                    dst[idx(o, i, w, horizontal) * 3 + c] = sum * inv;
                }
            }
        }
    }
    static int idx(int o, int i, int w, boolean horizontal) { return horizontal ? o * w + i : i * w + o; }

    /** Soft backdrop: decode, 3+3 box passes in linear light, tone map into a band, chroma cap, encode. */
    static int[] soft(int[] argb, int w, int h, float sigma) {
        int n = w * h; float[] a = new float[n * 3], b = new float[n * 3];
        for (int i = 0; i < n; i++) { int p = argb[i]; a[i*3] = DECODE[(p >> 16) & 255]; a[i*3+1] = DECODE[(p >> 8) & 255]; a[i*3+2] = DECODE[p & 255]; }
        int r = Math.max(1, Math.round(((float) Math.sqrt(12 * sigma * sigma / 3 + 1) - 1) / 2));
        for (int k = 0; k < 3; k++) { boxPass(a, b, w, h, r, true); float[] t = a; a = b; b = t; }
        for (int k = 0; k < 3; k++) { boxPass(a, b, w, h, r, false); float[] t = a; a = b; b = t; }
        float[] tones = new float[n]; float[] ys = new float[n];
        for (int i = 0; i < n; i++) { float y = Math.max(1e-6f, 0.2126f*a[i*3] + 0.7152f*a[i*3+1] + 0.0722f*a[i*3+2]); ys[i] = y; tones[i] = tone(y); }
        float[] sorted = tones.clone(); Arrays.sort(sorted);
        float p2 = sorted[n * 2 / 100], p50 = sorted[n / 2], p98 = sorted[n * 98 / 100];
        float lo = 78, hi = 93, aim = 87, m = 3, k = Math.min(0.55f, (hi - lo - 2 * m) / Math.max(p98 - p2, 1e-3f));
        int[] out = new int[n];
        for (int i = 0; i < n; i++) {
            float u = aim + k * (tones[i] - p50);
            if (u > hi - m) u = hi - m + m * (float) Math.tanh((u - (hi - m)) / m); else if (u < lo + m) u = lo + m - m * (float) Math.tanh((lo + m - u) / m);
            float y2 = yOfTone(u), s = y2 / ys[i];
            float R = a[i*3] * s, G = a[i*3+1] * s, B = a[i*3+2] * s;
            // OKLab chroma for the cap
            float l = (float) Math.cbrt(0.4122214708f*R + 0.5363325363f*G + 0.0514459929f*B), mm = (float) Math.cbrt(0.2119034982f*R + 0.6806995451f*G + 0.1073969566f*B), ss = (float) Math.cbrt(0.0883024619f*R + 0.2817188376f*G + 0.6299787005f*B);
            float A = 1.9779984951f*l - 2.4285922050f*mm + 0.4505937099f*ss, Bb = 0.0259040371f*l + 0.7827717662f*mm - 0.8086757660f*ss;
            float C = (float) Math.sqrt(A*A + Bb*Bb), f = C > 0.026f ? 0.026f / C : 1f;
            R = y2 + (R - y2) * f; G = y2 + (G - y2) * f; B = y2 + (B - y2) * f;
            out[i] = 0xFF000000 | (ENCODE[clamp(R)] & 255) << 16 | (ENCODE[clamp(G)] & 255) << 8 | (ENCODE[clamp(B)] & 255);
        }
        return out;
    }
    static int clamp(float v) { return Math.max(0, Math.min(4095, Math.round(v * 4095))); }

    /** Sharp layer zone: gain + knee on rows [0, rows), luminance exact. */
    static void sharp(int[] argb, int w, int rows, float bound) {
        int n = w * rows; float[] ys = new float[n];
        for (int i = 0; i < n; i++) { int p = argb[i]; ys[i] = 0.2126f*DECODE[(p>>16)&255] + 0.7152f*DECODE[(p>>8)&255] + 0.0722f*DECODE[p&255]; }
        float[] s = ys.clone(); Arrays.sort(s);
        float start = bound - 10, g = Math.min(1f, yOfTone(start) / Math.max(s[n * 95 / 100], 1e-6f));
        for (int i = 0; i < n; i++) {
            int p = argb[i]; float y = Math.max(ys[i], 1e-6f); float t = tone(g * y);
            if (t > start) t = start + 10 * (float) Math.tanh((t - start) / 10);
            float q = yOfTone(t) / y;
            argb[i] = 0xFF000000 | (ENCODE[clamp(DECODE[(p>>16)&255]*q)] & 255) << 16 | (ENCODE[clamp(DECODE[(p>>8)&255]*q)] & 255) << 8 | (ENCODE[clamp(DECODE[p&255]*q)] & 255);
        }
    }

    /** Same treatment through a 4096-entry table of the factor q(Y), indexed by sqrt(Y). */
    static void sharpLut(int[] argb, int w, int rows, float bound) {
        int n = w * rows; int[] hist = new int[4096];
        float[] ys = new float[n];
        for (int i = 0; i < n; i++) { int p = argb[i]; float y = 0.2126f*DECODE[(p>>16)&255] + 0.7152f*DECODE[(p>>8)&255] + 0.0722f*DECODE[p&255]; ys[i] = y; hist[Math.min(4095, (int) (y * 4095))]++; }
        int acc = 0, target = n * 95 / 100, b95 = 4095; for (int i = 0; i < 4096; i++) { acc += hist[i]; if (acc >= target) { b95 = i; break; } }
        float start = bound - 10, g = Math.min(1f, yOfTone(start) / Math.max(b95 / 4095f, 1e-6f));
        float[] q = new float[4096];
        for (int i = 0; i < 4096; i++) { float sq = i / 4095f, y = Math.max(sq * sq, 1e-6f); float t = tone(g * y); if (t > start) t = start + 10 * (float) Math.tanh((t - start) / 10); q[i] = yOfTone(t) / y; }
        for (int i = 0; i < n; i++) {
            int p = argb[i]; float f = q[(int) (Math.sqrt(ys[i]) * 4095f)];
            argb[i] = 0xFF000000 | (ENCODE[clamp(DECODE[(p>>16)&255]*f)] & 255) << 16 | (ENCODE[clamp(DECODE[(p>>8)&255]*f)] & 255) << 8 | (ENCODE[clamp(DECODE[p&255]*f)] & 255);
        }
    }

    public static void main(String[] args) {
        Random rnd = new Random(1);
        int sw = 336, sh = 748;                     // soft backdrop: 1/4 of 1344 x 2992
        int[] small = new int[sw * sh]; for (int i = 0; i < small.length; i++) small[i] = 0xFF000000 | rnd.nextInt(0xFFFFFF);
        int hw = 1344, hh = 708;                    // top of the room: 236 dp at 3x
        int[] header = new int[hw * hh]; for (int i = 0; i < header.length; i++) header[i] = 0xFF000000 | rnd.nextInt(0xFFFFFF);
        int cw = 1020, ch = 1290;                   // room card 340 x 430 dp at 3x, text zone = lower 44 %
        int[] card = new int[cw * ch]; for (int i = 0; i < card.length; i++) card[i] = 0xFF000000 | rnd.nextInt(0xFFFFFF);
        for (int i = 0; i < 15; i++) { soft(small, sw, sh, 16.5f); sharp(header.clone(), hw, hh, 46f); sharp(card.clone(), cw, ch * 44 / 100, 46f); }
        long t0 = System.nanoTime(); for (int i = 0; i < 20; i++) soft(small, sw, sh, 16.5f); long t1 = System.nanoTime();
        for (int i = 0; i < 20; i++) sharp(header.clone(), hw, hh, 46f); long t2 = System.nanoTime();
        for (int i = 0; i < 20; i++) sharp(card.clone(), cw, ch * 44 / 100, 46f); long t3 = System.nanoTime();
        System.out.printf("soft backdrop 336x748 (blur sigma 16.5 px = 22 dp at 1/4 of xxhdpi, tone map, chroma cap): %.1f ms%n", (t1 - t0) / 20e6);
        System.out.printf("top of the room 1344x708 (gain + knee): %.1f ms%n", (t2 - t1) / 20e6);
        System.out.printf("room card text zone 1020x567 (gain + knee): %.1f ms%n", (t3 - t2) / 20e6);
        for (int i = 0; i < 15; i++) { sharpLut(header.clone(), hw, hh, 46f); }
        long t4 = System.nanoTime(); for (int i = 0; i < 20; i++) sharpLut(header.clone(), hw, hh, 46f); long t5 = System.nanoTime();
        for (int i = 0; i < 20; i++) sharpLut(card.clone(), cw, ch * 44 / 100, 46f); long t6 = System.nanoTime();
        System.out.printf("top of the room with q(Y) table: %.1f ms; room card text zone with table: %.1f ms%n", (t5 - t4) / 20e6, (t6 - t5) / 20e6);
        System.out.printf("memory: soft ARGB_8888 %d KB, card %d KB, top of the room %d KB%n", sw * sh * 4 / 1024, cw * ch * 4 / 1024, hw * hh * 4 / 1024);
        System.out.println("JVM: " + System.getProperty("java.vm.name") + " " + System.getProperty("java.version") + ", cores " + Runtime.getRuntime().availableProcessors());
    }
}
