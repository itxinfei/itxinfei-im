package com.itxinfei.im.im.config;

import com.itxinfei.im.im.service.ImObjectStorageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;

/**
 * Web MVC 配置
 * 配置静态资源访问路径
 *
 * <p>上传目录只在 local 存储模式下暴露为静态资源；minio 模式文件由对象存储直连访问。</p>
 *
 * @author itxinfei（心飞为你飞）
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private static final String FILE_PROTOCOL_PREFIX = "file:";

    @Value("${file.upload.path:src/main/resources/uploads/}")
    private String uploadPath;

    @Autowired
    private ImObjectStorageService objectStorage;

    /**
     * 配置静态资源处理
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 配置头像资源映射
        registry.addResourceHandler("/avatar/**")
                .addResourceLocations("classpath:/static/avatar/");

        // 配置其他静态资源
        registry.addResourceHandler("/profile/**")
                .addResourceLocations("classpath:/static/profile/");

        // 配置 favicon
        registry.addResourceHandler("/favicon.ico")
                .addResourceLocations("classpath:/static/");

        if (objectStorage.isLocal()) {
            String location = buildFileLocation(uploadPath);
            // 上传文件静态映射（本地存储模式）
            registry.addResourceHandler("/uploads/**")
                    .addResourceLocations(location);
            // file.upload.url-prefix 默认 /profile/im/，本地模式下直接映射到上传目录
            registry.addResourceHandler("/profile/im/**")
                    .addResourceLocations(location);
        }
    }

    /**
     * 把上传目录转换成 Spring 资源定位串（file:/abs/path/）
     */
    private String buildFileLocation(String path) {
        String absolute;
        if (path.startsWith("/") || path.contains(":")) {
            absolute = path.replace("\\", "/");
        } else {
            absolute = new File(System.getProperty("user.dir"), path).getAbsolutePath().replace("\\", "/");
        }
        if (!absolute.endsWith("/")) {
            absolute = absolute + "/";
        }
        return FILE_PROTOCOL_PREFIX + absolute;
    }
}
