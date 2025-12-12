package com.sakura.hmdp.service.impl;

import com.sakura.hmdp.service.UploadService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Default placeholder implementation for upload operations.
 */
@Slf4j
@Service
public class UploadServiceImpl implements UploadService {

    @Override
    public void uploadBlogImage(MultipartFile file) {
        log.debug("uploadBlogImage not implemented, originalName={}", file.getOriginalFilename());
        throw new UnsupportedOperationException("上传博客图片功能暂未实现");
    }

    @Override
    public void deleteBlogImage(String name) {
        log.debug("deleteBlogImage not implemented, name={}", name);
        throw new UnsupportedOperationException("删除博客图片功能暂未实现");
    }
}
