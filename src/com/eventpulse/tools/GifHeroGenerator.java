package com.eventpulse.tools;

import com.eventpulse.ui.component.LoginHeroPanel;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Iterator;

/**
 * Renders the login hero motion to a real animated GIF using only the JDK.
 *
 * <p>Usage: {@code GifHeroGenerator [input.png] [output.gif] [width] [height] [frames] [fps]}.
 * All arguments are optional; {@code make-gif.bat} passes the defaults.</p>
 */
public final class GifHeroGenerator {

    private GifHeroGenerator() {
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");

        String input = args.length > 0 ? args[0] : LoginHeroPanel.ART_PATH;
        String output = args.length > 1 ? args[1] : "assets/login-hero.gif";
        int width = args.length > 2 ? Integer.parseInt(args[2]) : 960;
        int height = args.length > 3 ? Integer.parseInt(args[3]) : 540;
        int frames = Math.max(2, args.length > 4 ? Integer.parseInt(args[4]) : 45);
        int fps = Math.max(2, args.length > 5 ? Integer.parseInt(args[5]) : 15);

        BufferedImage art = ImageIO.read(new File(input));
        if (art == null) {
            throw new IllegalStateException("Could not read artwork: " + input);
        }

        File out = new File(output);
        File parent = out.getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }

        BufferedImage[] images = new BufferedImage[frames];
        for (int i = 0; i < frames; i++) {
            BufferedImage frame = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = frame.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            LoginHeroPanel.renderGifFrame(g2, width, height, i / (double) frames, art);
            g2.dispose();
            images[i] = frame;
        }

        int delay = Math.max(2, Math.round(100f / fps));
        writeGif(images, out, delay);
        System.out.println("Wrote " + out.getPath() + "  (" + frames + " frames, "
                + width + "x" + height + ", " + out.length() + " bytes)");
    }

    private static void writeGif(BufferedImage[] frames, File out, int delayCentis) throws Exception {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("gif");
        if (!writers.hasNext()) {
            throw new IllegalStateException("No GIF writer available in this JRE.");
        }
        ImageWriter writer = writers.next();
        try (ImageOutputStream stream = ImageIO.createImageOutputStream(out)) {
            writer.setOutput(stream);
            ImageWriteParam param = writer.getDefaultWriteParam();
            writer.prepareWriteSequence(null);

            for (int i = 0; i < frames.length; i++) {
                BufferedImage frame = frames[i];
                ImageTypeSpecifier type = ImageTypeSpecifier.createFromRenderedImage(frame);
                IIOMetadata meta = writer.getDefaultImageMetadata(type, param);
                String format = meta.getNativeMetadataFormatName();
                IIOMetadataNode root = (IIOMetadataNode) meta.getAsTree(format);

                IIOMetadataNode gce = child(root, "GraphicControlExtension");
                if (gce == null) {
                    gce = new IIOMetadataNode("GraphicControlExtension");
                    root.appendChild(gce);
                }
                gce.setAttribute("disposalMethod", "none");
                gce.setAttribute("userInputFlag", "FALSE");
                gce.setAttribute("transparentColorFlag", "FALSE");
                gce.setAttribute("delayTime", String.valueOf(delayCentis));
                gce.setAttribute("transparentColorIndex", "0");

                if (i == 0) {
                    IIOMetadataNode extensions = child(root, "ApplicationExtensions");
                    if (extensions == null) {
                        extensions = new IIOMetadataNode("ApplicationExtensions");
                        root.appendChild(extensions);
                    }
                    IIOMetadataNode app = new IIOMetadataNode("ApplicationExtension");
                    app.setAttribute("applicationID", "NETSCAPE");
                    app.setAttribute("authenticationCode", "2.0");
                    // 1 = loop forever, followed by a zero loop count.
                    app.setUserObject(new byte[]{0x1, 0x0, 0x0});
                    extensions.appendChild(app);
                }

                meta.setFromTree(format, root);
                writer.writeToSequence(new IIOImage(frame, null, meta), param);
            }
            writer.endWriteSequence();
        } finally {
            writer.dispose();
        }
    }

    private static IIOMetadataNode child(IIOMetadataNode root, String name) {
        for (org.w3c.dom.Node node = root.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof IIOMetadataNode meta && name.equals(meta.getNodeName())) {
                return meta;
            }
        }
        return null;
    }
}
