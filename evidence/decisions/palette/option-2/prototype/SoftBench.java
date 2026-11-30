import java.nio.file.*; import java.nio.*; import java.util.*;

/** JVM timing of the option 2 core: OKLab, k-means, blur, tone, worst spot, scrim on the full-size band. */
public class SoftBench {
    static final float[] LIN = new float[256];
    static { for (int i = 0; i < 256; i++) { double v = i / 255.0; LIN[i] = (float) (v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4)); } }
    static int enc(float lin) { double v = Math.max(0, Math.min(1, lin)); v = v <= 0.0031308 ? v * 12.92 : 1.055 * Math.pow(v, 1 / 2.4) - 0.055; return (int) Math.round(v * 255); }
    static float lum(int argb) { return 0.2126f * LIN[(argb >> 16) & 255] + 0.7152f * LIN[(argb >> 8) & 255] + 0.0722f * LIN[argb & 255]; }

    static void toLab(int[] px, float[] L, float[] A, float[] B) {
        for (int i = 0; i < px.length; i++) {
            float r = LIN[(px[i] >> 16) & 255], g = LIN[(px[i] >> 8) & 255], b = LIN[px[i] & 255];
            float l = (float) Math.cbrt(0.4122214708f * r + 0.5363325363f * g + 0.0514459929f * b);
            float m = (float) Math.cbrt(0.2119034982f * r + 0.6806995451f * g + 0.1073969566f * b);
            float s = (float) Math.cbrt(0.0883024619f * r + 0.2817188376f * g + 0.6299787005f * b);
            L[i] = 0.2104542553f * l + 0.7936177850f * m - 0.0040720468f * s;
            A[i] = 1.9779984951f * l - 2.4285922050f * m + 0.4505937099f * s;
            B[i] = 0.0259040371f * l + 0.7827717662f * m - 0.8086757660f * s;
        }
    }
    static int toArgb(float L, float a, float b) {
        float l = L + 0.3963377774f * a + 0.2158037573f * b, m = L - 0.1055613458f * a - 0.0638541728f * b, s = L - 0.0894841775f * a - 1.2914855480f * b;
        l = l * l * l; m = m * m * m; s = s * s * s;
        return 0xFF000000 | enc(4.0767416621f * l - 3.3077115913f * m + 0.2309699292f * s) << 16
            | enc(-1.2684380046f * l + 2.6097574011f * m - 0.3413193965f * s) << 8 | enc(-0.0041960863f * l - 0.7034186147f * m + 1.7076147010f * s);
    }
    static float[] seed(float[] L, float[] A, float[] B, int k, int iterations) {
        int n = L.length; Integer[] order = new Integer[n]; for (int i = 0; i < n; i++) order[i] = i;
        Arrays.sort(order, (x, y) -> Float.compare(L[x], L[y]));
        float[][] c = new float[k][3];
        for (int j = 0; j < k; j++) { int i = order[(int) ((j + 0.5) * n / k)]; c[j][0] = L[i]; c[j][1] = A[i]; c[j][2] = B[i]; }
        int[] assign = new int[n]; int[] count = new int[k];
        for (int it = 0; it < iterations; it++) {
            float[][] sum = new float[k][3]; Arrays.fill(count, 0);
            for (int i = 0; i < n; i++) {
                int best = 0; float bd = Float.MAX_VALUE;
                for (int j = 0; j < k; j++) { float dl = L[i] - c[j][0], da = A[i] - c[j][1], db = B[i] - c[j][2]; float d = dl * dl + da * da + db * db; if (d < bd) { bd = d; best = j; } }
                assign[i] = best; count[best]++; sum[best][0] += L[i]; sum[best][1] += A[i]; sum[best][2] += B[i];
            }
            for (int j = 0; j < k; j++) if (count[j] > 0) for (int d = 0; d < 3; d++) c[j][d] = sum[j][d] / count[j];
        }
        int pick = -1; for (int j = 0; j < k; j++) if (Math.hypot(c[j][1], c[j][2]) >= 0.03 && (pick < 0 || count[j] > count[pick])) pick = j;
        if (pick < 0) { pick = 0; for (int j = 1; j < k; j++) if (count[j] > count[pick]) pick = j; }
        return new float[] { (float) Math.toDegrees(Math.atan2(c[pick][2], c[pick][1])), (float) Math.hypot(c[pick][1], c[pick][2]) };
    }
    static void blur(float[] v, int w, int h, int r, float[] tmp) {
        for (int pass = 0; pass < 3; pass++) {
            for (int y = 0; y < h; y++) { float acc = 0; for (int x = -r - 1; x < r; x++) acc += v[y * w + Math.max(0, Math.min(w - 1, x))];
                for (int x = 0; x < w; x++) { acc += v[y * w + Math.min(w - 1, x + r)] - v[y * w + Math.max(0, x - r - 1)]; tmp[y * w + x] = acc / (2 * r + 1); } }
            for (int x = 0; x < w; x++) { float acc = 0; for (int y = -r - 1; y < r; y++) acc += tmp[Math.max(0, Math.min(h - 1, y)) * w + x];
                for (int y = 0; y < h; y++) { acc += tmp[Math.min(h - 1, y + r) * w + x] - tmp[Math.max(0, y - r - 1) * w + x]; v[y * w + x] = acc / (2 * r + 1); } }
        }
    }
    static int[] read(String f) throws Exception { ByteBuffer bb = ByteBuffer.wrap(Files.readAllBytes(Paths.get(f))); int[] a = new int[bb.capacity() / 4]; bb.asIntBuffer().get(a); return a; }

    public static void main(String[] args) throws Exception {
        String dir = args[0]; String[] names = { "bedroom", "blueroom", "garden", "kitchen", "lamps", "lawn", "living", "lounge" };
        int w = 51, h = 114; float[] scrimSteps = { 0f, .16f, .32f, .48f, .64f, .80f };
        for (int round = 0; round < 3; round++) {
            long tSoft = 0, tBand = 0; StringBuilder sb = new StringBuilder();
            for (String n : names) {
                int[] soft = read(dir + "/" + n + ".soft"), full = read(dir + "/" + n + ".full");
                long t0 = System.nanoTime();
                float[] L = new float[soft.length], A = new float[soft.length], B = new float[soft.length], tmp = new float[soft.length];
                toLab(soft, L, A, B);
                float[] s = seed(L, A, B, 5, 10);
                blur(L, w, h, 4, tmp); blur(A, w, h, 4, tmp); blur(B, w, h, 4, tmp);
                float[] sorted = L.clone(); Arrays.sort(sorted); float pLo = sorted[(int) (0.02 * (sorted.length - 1))], pHi = sorted[(int) (0.98 * (sorted.length - 1))];
                int[] out = new int[soft.length]; float yMin = 1, yMax = 0;
                for (int i = 0; i < out.length; i++) {
                    float l = 0.74f + 0.20f * Math.max(0, Math.min(1, (L[i] - pLo) / Math.max(pHi - pLo, 0.05f)));
                    float c = (float) Math.hypot(A[i], B[i]); float k = c > 0 ? Math.min(c * 0.6f, 0.05f) / c : 0;
                    out[i] = toArgb(l, A[i] * k, B[i] * k); float y = lum(out[i]); yMin = Math.min(yMin, y); yMax = Math.max(yMax, y);
                }
                long t1 = System.nanoTime();
                int bandEnd = (int) (0.30 * 2400) * 1080; float yOn = lum(0xFFFAFAFA); float chosen = -1; int[] scrim = { 17, 17, 16 };
                // one table per scrim step and channel: weighted linear value of the composited 8-bit channel
                float[][] t = new float[scrimSteps.length * 3][256]; float[] weight = { 0.2126f, 0.7152f, 0.0722f };
                for (int k = 0; k < scrimSteps.length; k++) for (int ch = 0; ch < 3; ch++) for (int v = 0; v < 256; v++)
                    t[k * 3 + ch][v] = weight[ch] * LIN[Math.round(v * (1 - scrimSteps[k]) + scrim[ch] * scrimSteps[k])];
                float[] worst = new float[scrimSteps.length];
                for (int i = 0; i < bandEnd; i++) { int p = full[i], r = (p >> 16) & 255, g = (p >> 8) & 255, b = p & 255;
                    for (int k = 0; k < scrimSteps.length; k++) { float y = t[k * 3][r] + t[k * 3 + 1][g] + t[k * 3 + 2][b]; if (y > worst[k]) worst[k] = y; } }
                for (int k = 0; k < scrimSteps.length; k++) if ((yOn + 0.05f) / (worst[k] + 0.05f) >= 4.6f) { chosen = scrimSteps[k]; break; }
                long t2 = System.nanoTime(); tSoft += t1 - t0; tBand += t2 - t1;
                sb.append(String.format("  %-8s seed h=%6.1f C=%.3f  soft Y %.3f..%.3f  header scrim %.2f  soft %.2f ms  band %.2f ms%n", n, (s[0] + 360) % 360, s[1], yMin, yMax, chosen, (t1 - t0) / 1e6, (t2 - t1) / 1e6));
            }
            if (round == 2) { System.out.print(sb); System.out.printf("  mean per image: soft image + seed %.2f ms, header band scrim on 1080x720 px %.2f ms%n", tSoft / 8e6, tBand / 8e6); }
        }
    }
}
