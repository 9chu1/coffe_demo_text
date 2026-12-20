package com.coffee.service;

import org.springframework.web.multipart.MultipartFile;

public interface FileService {

    /**
     * 上传图片到本地，返回可访问的相对路径
     */
    String uploadImage(MultipartFile file);
}
