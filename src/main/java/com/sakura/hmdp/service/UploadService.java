package com.sakura.hmdp.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * Business abstraction for file upload/delete operations.
 */
public interface UploadService {

    void uploadBlogImage(MultipartFile file);

    void deleteBlogImage(String name);
}
