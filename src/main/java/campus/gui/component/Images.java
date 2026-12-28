package campus.gui.component;

import javax.imageio.ImageIO;
import java.awt.Image;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 读取物品图片。先按本地文件路径查找，再按 classpath 资源查找，
 * 找不到时返回 null，由界面回退为色块。
 */
public final class Images {

    private static final List<String> ALLOWED = Arrays.asList("png", "jpg", "jpeg", "gif", "webp");

    /** 图片解码较贵，同一路径只读一次，缓存最近用到的若干张，翻页和刷新不再重复读盘。 */
    private static final int CACHE_SIZE = 96;
    private static final Map<String, Image> CACHE = new LinkedHashMap<String, Image>(CACHE_SIZE, 0.75f, true) {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Image> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    public static Image load(String path) {
        if (path == null || path.trim().isEmpty()) {
            return null;
        }
        String normalized = path.trim().replace('\\', '/');
        synchronized (CACHE) {
            Image cached = CACHE.get(normalized);
            if (cached != null) {
                return cached;
            }
        }
        Image image = read(normalized);
        if (image != null) {
            synchronized (CACHE) {
                CACHE.put(normalized, image);
            }
        }
        return image;
    }

    private static Image read(String normalized) {
        try {
            Path file = Paths.get(normalized);
            if (Files.isRegularFile(file)) {
                return ImageIO.read(file.toFile());
            }
        } catch (Exception ignored) {
            // 路径不合法时继续尝试 classpath。
        }
        String resource = normalized.startsWith("/") ? normalized.substring(1) : normalized;
        try (InputStream input = Images.class.getClassLoader().getResourceAsStream(resource)) {
            if (input != null) {
                return ImageIO.read(input);
            }
        } catch (Exception ignored) {
            // 图片损坏时回退为色块。
        }
        return null;
    }

    /**
     * 把用户选择的图片复制到 data/images 下，返回保存后可直接展示的相对路径。
     */
    public static String importFile(File source) {
        if (source == null || !source.isFile()) {
            throw new IllegalArgumentException("请选择一张图片文件");
        }
        String name = source.getName();
        int dot = name.lastIndexOf('.');
        String ext = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED.contains(ext)) {
            throw new IllegalArgumentException("仅支持 PNG、JPG、GIF、WEBP 图片");
        }
        try {
            Path dir = Paths.get("data", "images");
            Files.createDirectories(dir);
            String safe = name.replaceAll("[^0-9A-Za-z._\\u4e00-\\u9fa5-]", "_");
            Path target = dir.resolve(System.currentTimeMillis() + "-" + safe);
            Files.copy(source.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
            return "data/images/" + target.getFileName();
        } catch (Exception e) {
            throw new IllegalStateException("复制图片失败，请换一张图片重试", e);
        }
    }

    private Images() {
    }
}