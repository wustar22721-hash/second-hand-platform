package com.secondhand.module.product.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * 文件上传服务接口
 */
public interface FileService {

    /**
     * 上传图片至 MinIO
     *
     * @param file 图片文件
     * @return 图片访问 URL
     */
    String uploadImage(MultipartFile file);
}
