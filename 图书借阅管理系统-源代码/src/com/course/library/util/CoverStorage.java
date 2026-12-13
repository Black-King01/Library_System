package com.course.library.util;

import com.course.library.service.BusinessException;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.servlet.ServletContext;
import javax.servlet.http.Part;
import java.io.*;
import java.nio.file.*;
import java.security.SecureRandom;
import java.util.*;

/**
 * 封面文件存取边界：文件名一律由服务端生成，校验扩展名与真实图像解码结果，
 * 写入与读取都限制在 runtime.root/data/covers 之内。不承担数据库写入。
 */
public final class CoverStorage {
    /** 单张封面字节上限 2 MB（接口规范 7.4）。 */
    public static final long MAX_BYTES = 2L * 1024 * 1024;
    /** 宽、高各自上限（像素）。 */
    public static final int MAX_SIDE = 4096;
    /** 总像素上限，防止超大图占用解码内存。 */
    public static final long MAX_PIXELS = 16L * 1024 * 1024;
    /** 服务端生成的文件名格式：32 位小写十六进制 + .jpg/.png（接口规范 7.5）。 */
    private static final java.util.regex.Pattern NAME =
            java.util.regex.Pattern.compile("[a-f0-9]{32}\\.(jpg|png)");
    private static final Set<String> EXTENSIONS = Set.of("jpg", "jpeg", "png");
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private final Path root;
    private final SecureRandom random = new SecureRandom();

    public CoverStorage(Path root) {
        this.root = Objects.requireNonNull(root).toAbsolutePath().normalize();
    }

    /** 从启动监听器注入的 AppConfig 取得封面目录。 */
    public static CoverStorage from(ServletContext context) {
        Object value = context.getAttribute(AppConfig.class.getName());
        if (!(value instanceof AppConfig config)) throw new IllegalStateException("Configuration unavailable");
        return new CoverStorage(config.getRuntimeRoot().resolve("data/covers"));
    }

    /**
     * 校验并保存上传图片。
     * @return 可写入 book.cover_name 的安全文件名
     * @throws BusinessException 413 超限、415 类型不符、400 内容非法
     */
    public String save(Part part) {
        if (part == null) throw new BusinessException(400, "请选择封面图片");
        long size = part.getSize();
        if (size <= 0) throw new BusinessException(400, "请选择封面图片");
        if (size > MAX_BYTES) throw new BusinessException(413, "封面图片不能超过2MB");

        String original = part.getSubmittedFileName();
        String extension = extension(original);
        if (!EXTENSIONS.contains(extension)) throw new BusinessException(415, "仅支持JPEG或PNG格式图片");

        byte[] bytes;
        try (InputStream in = part.getInputStream()) { bytes = readLimited(in); }
        catch (IOException ex) { throw new BusinessException(400, "无法读取上传内容"); }

        String format = format(bytes, extension);
        String name = fileName(format);
        Path target = resolve(name);
        try {
            Files.createDirectories(root);
            // CREATE_NEW：服务端随机名，不允许覆盖既有文件。
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (FileAlreadyExistsException ex) {
            throw new BusinessException(500, "封面保存失败，请重试");
        } catch (IOException ex) {
            throw new BusinessException(500, "封面保存失败，请稍后重试");
        }
        return name;
    }

    /** 校验文件名格式并解析为目录内路径；越界或非法名一律 400，不泄漏真实路径。 */
    public Path resolve(String name) {
        if (name == null || !NAME.matcher(name).matches()) throw new BusinessException(400, "封面名称不合法");
        Path path = root.resolve(name).normalize();
        if (!path.startsWith(root)) throw new BusinessException(400, "封面名称不合法");
        return path;
    }

    public static String contentType(String name) {
        return name != null && name.endsWith(".png") ? "image/png" : "image/jpeg";
    }

    private static String extension(String submitted) {
        if (submitted == null) return "";
        String value = submitted.trim().toLowerCase(Locale.ROOT);
        int dot = value.lastIndexOf('.');
        return dot < 0 || dot == value.length() - 1 ? "" : value.substring(dot + 1);
    }

    private static byte[] readLimited(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        long total = 0;
        for (int read; (read = in.read(buffer)) != -1; ) {
            total += read;
            if (total > MAX_BYTES) throw new BusinessException(413, "封面图片不能超过2MB");
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    /** 只读图像头取尺寸与格式，不做整图解码；扩展名与实际格式必须一致。 */
    private static String format(byte[] bytes, String extension) {
        try (ImageInputStream stream = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = stream == null ? null : ImageIO.getImageReaders(stream);
            if (readers == null || !readers.hasNext()) throw new BusinessException(400, "文件内容不是有效图片");
            ImageReader reader = readers.next();
            try {
                reader.setInput(stream, true, true);
                int width = reader.getWidth(0), height = reader.getHeight(0);
                String format = reader.getFormatName() == null ? "" : reader.getFormatName().toLowerCase(Locale.ROOT);
                boolean png = format.contains("png");
                boolean jpeg = format.contains("jpeg") || format.contains("jpg");
                if (!png && !jpeg) throw new BusinessException(415, "仅支持JPEG或PNG格式图片");
                boolean extensionPng = "png".equals(extension);
                if (png != extensionPng) throw new BusinessException(400, "文件扩展名与实际图片格式不一致");
                if (width <= 0 || height <= 0 || width > MAX_SIDE || height > MAX_SIDE)
                    throw new BusinessException(400, "图片尺寸不能超过4096×4096");
                if ((long) width * height > MAX_PIXELS) throw new BusinessException(400, "图片像素总数过大，请压缩后重试");
                return png ? "png" : "jpg";
            } finally {
                reader.dispose();
            }
        } catch (IOException ex) {
            throw new BusinessException(400, "文件内容不是有效图片");
        }
    }

    private String fileName(String format) {
        byte[] buffer = new byte[16];
        random.nextBytes(buffer);
        StringBuilder name = new StringBuilder(36);
        for (byte value : buffer) {
            name.append(HEX[(value >> 4) & 0x0f]).append(HEX[value & 0x0f]);
        }
        return name.append('.').append(format).toString();
    }
}
