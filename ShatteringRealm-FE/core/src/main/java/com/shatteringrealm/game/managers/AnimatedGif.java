package com.shatteringrealm.game.managers;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Decodes multi-frame GIF files into a single packed LibGDX {@link Texture}
 * sprite strip so animated portal assets render cleanly with zero per-frame allocations.
 */
public class AnimatedGif implements Disposable {

    private static final float DEFAULT_FRAME_DURATION = 0.04f;

    private final Texture sheetTexture;
    private final TextureRegion[] frames;
    private final float frameDuration;

    private AnimatedGif(Texture sheetTexture, TextureRegion[] frames, float frameDuration) {
        this.sheetTexture = sheetTexture;
        this.frames = frames;
        this.frameDuration = frameDuration;
    }

    /**
     * Loads and composites all frames of a GIF {@link FileHandle} into a single texture strip.
     */
    public static AnimatedGif load(FileHandle fileHandle) throws IOException {
        if (fileHandle == null || !fileHandle.exists()) {
            throw new IOException("GIF file not found: " + fileHandle);
        }

        Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName("gif");
        if (!readers.hasNext()) {
            throw new IOException("No GIF ImageReader available");
        }
        ImageReader reader = readers.next();

        try (InputStream rawStream = fileHandle.read();
             ImageInputStream iis = ImageIO.createImageInputStream(rawStream)) {
            reader.setInput(iis, false);

            int numFrames = reader.getNumImages(true);
            if (numFrames <= 0) {
                throw new IOException("GIF contains no frames: " + fileHandle.path());
            }

            int[] logicalSize = readLogicalScreenSize(reader);
            BufferedImage firstFrame = reader.read(0);
            int canvasW = Math.max(logicalSize[0], firstFrame.getWidth());
            int canvasH = Math.max(logicalSize[1], firstFrame.getHeight());

            BufferedImage master = new BufferedImage(canvasW, canvasH, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = master.createGraphics();
            g.setBackground(new Color(0, 0, 0, 0));

            Pixmap strip = new Pixmap(canvasW * numFrames, canvasH, Pixmap.Format.RGBA8888);
            strip.setBlending(Pixmap.Blending.None);

            float detectedDelay = 0f;
            try {
                for (int i = 0; i < numFrames; i++) {
                    BufferedImage rawFrame = (i == 0) ? firstFrame : reader.read(i);
                    FrameMeta meta = readFrameMeta(reader.getImageMetadata(i));
                    if (detectedDelay <= 0f && meta.delaySeconds > 0f) {
                        detectedDelay = meta.delaySeconds;
                    }

                    BufferedImage previousSnapshot = null;
                    if ("restoreToPrevious".equals(meta.disposalMethod)) {
                        previousSnapshot = copyImage(master);
                    }

                    g.setComposite(AlphaComposite.SrcOver);
                    g.drawImage(rawFrame, meta.x, meta.y, null);

                    int offsetX = i * canvasW;
                    for (int py = 0; py < canvasH; py++) {
                        for (int px = 0; px < canvasW; px++) {
                            int argb = master.getRGB(px, py);
                            int rgba = ((argb & 0x00FFFFFF) << 8) | ((argb >>> 24) & 0xFF);
                            strip.drawPixel(offsetX + px, py, rgba);
                        }
                    }

                    if ("restoreToBackgroundColor".equals(meta.disposalMethod)) {
                        g.setComposite(AlphaComposite.Clear);
                        int clearW = rawFrame.getWidth();
                        int clearH = rawFrame.getHeight();
                        g.fillRect(meta.x, meta.y, clearW, clearH);
                    } else if ("restoreToPrevious".equals(meta.disposalMethod) && previousSnapshot != null) {
                        g.setComposite(AlphaComposite.Src);
                        g.drawImage(previousSnapshot, 0, 0, null);
                    }
                }
            } finally {
                g.dispose();
            }

            Texture texture = new Texture(strip);
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            strip.dispose();

            TextureRegion[] regions = new TextureRegion[numFrames];
            for (int i = 0; i < numFrames; i++) {
                regions[i] = new TextureRegion(texture, i * canvasW, 0, canvasW, canvasH);
            }

            float frameDur = detectedDelay > 0f ? detectedDelay : DEFAULT_FRAME_DURATION;
            return new AnimatedGif(texture, regions, frameDur);
        } finally {
            reader.dispose();
        }
    }

    public TextureRegion getFrame(int index) {
        if (frames.length == 0) return null;
        int clamped = Math.max(0, Math.min(frames.length - 1, index));
        return frames[clamped];
    }

    public TextureRegion getLoopFrame(float stateTime) {
        if (frames.length == 0) return null;
        int idx = (int) (Math.max(0f, stateTime) / frameDuration) % frames.length;
        return frames[idx];
    }

    /**
     * Plays frames {@code 0 .. loopStartFrame - 1} once on initial entry, then loops
     * {@code loopStartFrame .. frames.length - 1} indefinitely.
     */
    public TextureRegion getOpeningAndLoopFrame(float stateTime, int loopStartFrame) {
        if (frames.length == 0) return null;
        int safeLoopStart = Math.max(0, Math.min(frames.length - 1, loopStartFrame));
        int rawIndex = (int) (Math.max(0f, stateTime) / frameDuration);
        if (rawIndex < safeLoopStart) {
            return frames[rawIndex];
        }
        int loopLen = Math.max(1, frames.length - safeLoopStart);
        int loopIdx = safeLoopStart + ((rawIndex - safeLoopStart) % loopLen);
        return frames[loopIdx];
    }

    /**
     * Maps {@code progress01} ({@code 0..1}) across the opening burst frames {@code 0 .. loopStartFrame - 1},
     * then swirls the loop frames once {@code progress01 >= 1f}.
     */
    public TextureRegion getProgressAndLoopFrame(float progress01, float stateTime, int loopStartFrame) {
        if (frames.length == 0) return null;
        int safeLoopStart = Math.max(0, Math.min(frames.length - 1, loopStartFrame));
        if (progress01 < 1f && safeLoopStart > 0) {
            float clamped = Math.max(0f, progress01);
            int idx = Math.min(safeLoopStart - 1, (int) (clamped * safeLoopStart));
            return frames[idx];
        }
        int loopLen = Math.max(1, frames.length - safeLoopStart);
        int rawIndex = (int) (Math.max(0f, stateTime) / frameDuration);
        return frames[safeLoopStart + (rawIndex % loopLen)];
    }

    public int getFrameCount() {
        return frames.length;
    }

    public float getFrameDuration() {
        return frameDuration;
    }

    @Override
    public void dispose() {
        if (sheetTexture != null) {
            sheetTexture.dispose();
        }
    }

    private static BufferedImage copyImage(BufferedImage source) {
        BufferedImage copy = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D cg = copy.createGraphics();
        cg.setComposite(AlphaComposite.Src);
        cg.drawImage(source, 0, 0, null);
        cg.dispose();
        return copy;
    }

    private static int[] readLogicalScreenSize(ImageReader reader) {
        int[] dims = { 0, 0 };
        try {
            IIOMetadata streamMeta = reader.getStreamMetadata();
            if (streamMeta == null) return dims;
            Node root = streamMeta.getAsTree(streamMeta.getNativeMetadataFormatName());
            NodeList children = root.getChildNodes();
            for (int i = 0; i < children.getLength(); i++) {
                Node node = children.item(i);
                if ("LogicalScreenDescriptor".equals(node.getNodeName())) {
                    NamedNodeMap attrs = node.getAttributes();
                    Node wNode = attrs.getNamedItem("logicalScreenWidth");
                    Node hNode = attrs.getNamedItem("logicalScreenHeight");
                    if (wNode != null) dims[0] = Integer.parseInt(wNode.getNodeValue());
                    if (hNode != null) dims[1] = Integer.parseInt(hNode.getNodeValue());
                    break;
                }
            }
        } catch (Exception ignored) {
            // Fall back to frame 0 size if stream metadata is absent.
        }
        return dims;
    }

    private static FrameMeta readFrameMeta(IIOMetadata imageMeta) {
        FrameMeta meta = new FrameMeta();
        if (imageMeta == null) return meta;
        try {
            IIOMetadataNode root = (IIOMetadataNode) imageMeta.getAsTree("javax_imageio_gif_image_1.0");
            NodeList children = root.getChildNodes();
            for (int i = 0; i < children.getLength(); i++) {
                Node node = children.item(i);
                if ("ImageDescriptor".equals(node.getNodeName())) {
                    NamedNodeMap attrs = node.getAttributes();
                    Node xNode = attrs.getNamedItem("imageLeftPosition");
                    Node yNode = attrs.getNamedItem("imageTopPosition");
                    if (xNode != null) meta.x = Integer.parseInt(xNode.getNodeValue());
                    if (yNode != null) meta.y = Integer.parseInt(yNode.getNodeValue());
                } else if ("GraphicControlExtension".equals(node.getNodeName())) {
                    NamedNodeMap attrs = node.getAttributes();
                    Node dispNode = attrs.getNamedItem("disposalMethod");
                    Node delayNode = attrs.getNamedItem("delayTime");
                    if (dispNode != null) meta.disposalMethod = dispNode.getNodeValue();
                    if (delayNode != null) {
                        int hundredths = Integer.parseInt(delayNode.getNodeValue());
                        if (hundredths > 0) {
                            meta.delaySeconds = hundredths * 0.01f;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            // Use default frame offsets and timing if metadata cannot be parsed.
        }
        return meta;
    }

    private static class FrameMeta {
        int x = 0;
        int y = 0;
        String disposalMethod = "none";
        float delaySeconds = DEFAULT_FRAME_DURATION;
    }
}
