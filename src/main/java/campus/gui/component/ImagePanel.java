package campus.gui.component;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/**
 * 圆角图片。按容器比例等比裁剪并居中绘制，图片为空时使用底色。
 * 缩放结果按当前尺寸缓存，滚动和重绘时不再重复缩放。
 */
public class ImagePanel extends JPanel {

    private final Image image;
    private final Color fallback;
    private final int arc;
    private Image scaled;
    private int scaledWidth = -1;
    private int scaledHeight = -1;

    public ImagePanel(Image image, Color fallback, int arc) {
        this.image = image;
        this.fallback = fallback;
        this.arc = arc;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.clip(new RoundRectangle2D.Float(0, 0, width, height, arc, arc));
        if (image == null) {
            g2.setColor(fallback);
            g2.fillRect(0, 0, width, height);
        } else {
            if (scaled == null || scaledWidth != width || scaledHeight != height) {
                scaled = scaleCover(width, height);
                scaledWidth = width;
                scaledHeight = height;
            }
            g2.drawImage(scaled, 0, 0, null);
        }
        g2.dispose();
    }

    /**
     * 等比放大到铺满容器，居中裁剪。
     */
    private Image scaleCover(int width, int height) {
        BufferedImage buffer = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = buffer.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        double scale = Math.max(width / (double) image.getWidth(null),
                height / (double) image.getHeight(null));
        int drawWidth = (int) Math.ceil(image.getWidth(null) * scale);
        int drawHeight = (int) Math.ceil(image.getHeight(null) * scale);
        g.drawImage(image, (width - drawWidth) / 2, (height - drawHeight) / 2, drawWidth, drawHeight, null);
        g.dispose();
        return buffer;
    }
}