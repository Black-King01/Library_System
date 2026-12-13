package com.course.library.servlet;

import com.course.library.service.BusinessException;
import com.course.library.util.CoverStorage;
import com.course.library.util.HttpResponses;
import javax.servlet.ServletException;
import javax.servlet.http.*;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * BOOK-07 封面读取：GET /cover?name=xxx。只接受服务端生成的32位十六进制文件名，
 * 返回真实图片字节；不把 data/covers 暴露为静态目录。
 */
public final class CoverServlet extends HttpServlet {
    @Override protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!HttpResponses.validateMethod(request, response)) return;
        try {
            CoverStorage storage = CoverStorage.from(getServletContext());
            Path file = storage.resolve(request.getParameter("name"));
            if (!Files.isRegularFile(file)) throw new BusinessException(404, "封面不存在");

            String name = file.getFileName().toString();
            // 编码过滤器给所有响应加了 charset；图片必须以裸 image/png 返回，先清空再写头。
            response.reset();
            response.setCharacterEncoding(null);
            response.setStatus(200);
            response.setContentType(CoverStorage.contentType(name));
            response.setContentLengthLong(Files.size(file));
            response.setHeader("X-Content-Type-Options", "nosniff");
            // 已登录才可访问（LoginFilter）；允许浏览器私有缓存，禁止共享缓存。
            response.setHeader("Cache-Control", "private, max-age=86400");
            try (InputStream in = Files.newInputStream(file)) { in.transferTo(response.getOutputStream()); }
        } catch (BusinessException ex) {
            HttpResponses.error(request, response, ex.getStatus(), ex.getCode(), ex.getMessage());
        } catch (IOException ex) {
            org.slf4j.LoggerFactory.getLogger(CoverServlet.class)
                    .error("Cover read failed; exceptionType={}", ex.getClass().getSimpleName());
            HttpResponses.error(request, response, 500, "INTERNAL_ERROR", "封面读取失败，请稍后重试");
        }
    }
}
