package com.eventpulse.ui.component;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * Pure-Java animated GIF (and static PNG/JPG) decoder used by the workspace
 * background layer and the festival intro. It reads every frame and its
 * Graphic Control Extension delay using only {@code javax.imageio}, then plays
 * frames from an elapsed-time cursor.
 *
 * <p>Decoding is bounded so an enormous user-selected GIF can never exhaust
 * memory: frames are scaled down to {@value #MAX_SIDE} px on the long side and
 * both the frame count and total pixel budget are capped. Failures surface as
 * {@link IOException} with a clear message and the UI simply falls back to the
 * aurora backdrop.</p>
 */
public final class GifAnimation {

    public static final int MAX_FRAMES = 140;
    public static final int MAX_SIDE = 1440;
    public static final long MAX_PIXEL_BUDGET = 40_000_000L;
    private static final int DEFAULT_DELAY_MS = 100;
    private static final int MIN_DELAY_MS = 20;
    private static final int MAX_DELAY_MS = 2000;

    private final List<BufferedImage> frames;
    private final int[] delaysMs;
    private final int[] cumulativeMs;
    private final int totalDurationMs;
    private final boolean animated;

    private GifAnimation(List<BufferedImage> frames, int[] delaysMs) {
        this.frames = Collections.unmodifiableList(frames);
        this.delaysMs = delaysMs;
        this.cumulativeMs = new int[delaysMs.length];
        int total = 0;
        for (int i = 0; i < delaysMs.length; i++) {
            total += Math.max(0, delaysMs[i]);
            cumulativeMs[i] = total;
        }
        this.totalDurationMs = total;
        this.animated = frames.size() > 1 && totalDurationMs > 0;
    }

    /** Loads the artwork for a preset or custom choice; none throws. */
    public static GifAnimation load(BackgroundChoice choice) throws IOException {
        if (choice == null || choice.isNone()) {
            throw new IOException("No background artwork is selected.");
        }
        if (choice.isCustom()) {
            return load(choice.customFile());
        }
        String asset = choice.preset().assetPath();
        try (InputStream in = AssetLoader.open(asset)) {
            if (in == null) {
                throw new IOException("Bundled background is missing: " + asset);
            }
            return decode(in);
        }
    }

    /** Loads a GIF, PNG or JPG from disk. */
    public static GifAnimation load(Path file) throws IOException {
        if (file == null || !Files.isRegularFile(file)) {
            throw new IOException("Background file was not found.");
        }
        try (InputStream in = Files.newInputStream(file)) {
            return decode(in);
        }
    }

    private static GifAnimation decode(InputStream source) throws IOException {
        ImageInputStream stream = ImageIO.createImageInputStream(source);
        if (stream == null) {
            throw new IOException("Could not open image data.");
        }
        ImageReader reader = null;
        try {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) {
                throw new IOException("Unsupported image format.");
            }
            reader = readers.next();
            reader.setInput(stream, false, false);
            String format = reader.getFormatName();
            boolean gif = format != null && format.toLowerCase(Locale.ROOT).contains("gif");

            int count;
            try {
                count = reader.getNumImages(true);
            } catch (IOException ex) {
                count = 1;
            }
            if (count < 1) {
                count = 1;
            }

            BufferedImage firstRaw = reader.read(0);
            if (firstRaw == null || firstRaw.getWidth() <= 0 || firstRaw.getHeight() <= 0) {
                throw new IOException("Could not decode the image.");
            }
            BufferedImage first = normalize(firstRaw);
            int pixelsPerFrame = Math.max(1, first.getWidth() * first.getHeight());
            int budgetFrames = (int) Math.max(1L, MAX_PIXEL_BUDGET / pixelsPerFrame);
            int limit = Math.max(1, Math.min(Math.min(count, MAX_FRAMES), budgetFrames));

            List<BufferedImage> frames = new ArrayList<>(limit);
            List<Integer> delays = new ArrayList<>(limit);
            frames.add(first);
            delays.add(gif ? readDelay(reader, 0) : 0);

            for (int i = 1; i < limit; i++) {
                BufferedImage raw;
                try {
                    raw = reader.read(i);
                } catch (IOException ex) {
                    break;
                }
                if (raw == null) {
                    break;
                }
                frames.add(normalize(raw));
                delays.add(gif ? readDelay(reader, i) : 0);
            }

            int[] delayArray = new int[delays.size()];
            for (int i = 0; i < delayArray.length; i++) {
                delayArray[i] = delays.get(i);
            }
            if (frames.size() <= 1) {
                delayArray[0] = 0;
            }
            return new GifAnimation(frames, delayArray);
        } finally {
            if (reader != null) {
                reader.dispose();
            }
            try {
                stream.close();
            } catch (IOException ignored) {
                // Best-effort cleanup.
            }
        }
    }

    private static BufferedImage normalize(BufferedImage raw) {
        int width = raw.getWidth();
        int height = raw.getHeight();
        int longest = Math.max(width, height);
        int targetW = width;
        int targetH = height;
        if (longest > MAX_SIDE) {
            double scale = MAX_SIDE / (double) longest;
            targetW = Math.max(1, (int) Math.round(width * scale));
            targetH = Math.max(1, (int) Math.round(height * scale));
        }
        BufferedImage result = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = result.createGraphics();
        try {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.drawImage(raw, 0, 0, targetW, targetH, null);
        } finally {
            g2.dispose();
        }
        return result;
    }

    private static int readDelay(ImageReader reader, int frameIndex) {
        try {
            IIOMetadata metadata = reader.getImageMetadata(frameIndex);
            if (metadata == null) {
                return DEFAULT_DELAY_MS;
            }
            String format = metadata.getNativeMetadataFormatName();
            if (format == null) {
                return DEFAULT_DELAY_MS;
            }
            IIOMetadataNode root = (IIOMetadataNode) metadata.getAsTree(format);
            IIOMetadataNode gce = child(root, "GraphicControlExtension");
            if (gce == null) {
                return DEFAULT_DELAY_MS;
            }
            String raw = gce.getAttribute("delayTime");
            int centis = raw == null || raw.isBlank() ? 10 : Integer.parseInt(raw.trim());
            if (centis <= 0) {
                // Browsers treat zero-delay GIF frames as 100 ms to avoid a
                // runaway animation; do the same.
                centis = 10;
            }
            int millis = centis * 10;
            return Math.max(MIN_DELAY_MS, Math.min(MAX_DELAY_MS, millis));
        } catch (Exception ignored) {
            return DEFAULT_DELAY_MS;
        }
    }

    private static IIOMetadataNode child(IIOMetadataNode root, String name) {
        if (root == null) {
            return null;
        }
        for (org.w3c.dom.Node node = root.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof IIOMetadataNode meta && name.equals(meta.getNodeName())) {
                return meta;
            }
        }
        return null;
    }

    public int frameCount() {
        return frames.size();
    }

    public boolean isAnimated() {
        return animated;
    }

    /** Total loop duration in milliseconds (0 for a static image). */
    public int durationMs() {
        return totalDurationMs;
    }

    public int width() {
        return frames.get(0).getWidth();
    }

    public int height() {
        return frames.get(0).getHeight();
    }

    public List<BufferedImage> frames() {
        return frames;
    }

    public int[] delaysMs() {
        return delaysMs.clone();
    }

    public BufferedImage firstFrame() {
        return frames.get(0);
    }

    /** Zero-based frame index active at the given elapsed time. */
    public int frameIndexAt(long elapsedMs) {
        if (!animated || elapsedMs <= 0L) {
            return 0;
        }
        long time = elapsedMs % totalDurationMs;
        for (int i = 0; i < cumulativeMs.length; i++) {
            if (time < cumulativeMs[i]) {
                return i;
            }
        }
        return frames.size() - 1;
    }

    public BufferedImage frameAt(long elapsedMs) {
        return frames.get(frameIndexAt(elapsedMs));
    }
}
