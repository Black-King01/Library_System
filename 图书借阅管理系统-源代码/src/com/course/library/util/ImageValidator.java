package com.course.library.util;

import java.io.IOException;

/** 封面校验契约；实现需检查2MiB、真实JPEG/PNG、4096边长及总像素，不能仅信客户端MIME。 */
public interface ImageValidator {
    /** @return 通过校验的真实图片格式与尺寸；非法数据抛IOException，不持久化文件。 */
    ValidatedImage validate(byte[] contents, String originalFilename) throws IOException;
    record ValidatedImage(String extension, int width, int height) { }
}
