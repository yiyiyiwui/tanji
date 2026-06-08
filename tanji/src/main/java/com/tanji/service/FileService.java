package com.tanji.service;

import com.tanji.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.UUID;

@Slf4j
@Service
public class FileService {

    @Value("${upload.path}")
    private String uploadPath;

    @Value("${upload.url-prefix}")
    private String urlPrefix;

    private static final long MAX_SIZE = 10 * 1024 * 1024L; // 10MB

    public String uploadImage(MultipartFile file) {
        // 1. 校验
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的文件");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BusinessException("只支持上传图片文件（jpg/png/webp）");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException("图片大小不能超过10MB");
        }

        // 2. 生成存储路径：uploadPath/2024/01/15/uuid.jpg
        String ext = getExt(file.getOriginalFilename());
        String datePath = LocalDate.now().toString().replace("-", "/");
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String relativePath = datePath + "/" + fileName;

        // 3. 创建目录并保存
        File dir = new File(uploadPath + datePath);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BusinessException("服务器存储目录创建失败");
        }
        File dest = new File(uploadPath + relativePath);
        try {
            file.transferTo(dest);
        } catch (IOException e) {
            log.error("文件保存失败", e);
            throw new BusinessException("文件保存失败，请重试");
        }

        // 4. 返回可访问URL
        return urlPrefix + relativePath;
    }

    private String getExt(String filename) {
        if (filename == null || !filename.contains(".")) return "jpg";
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }
}
