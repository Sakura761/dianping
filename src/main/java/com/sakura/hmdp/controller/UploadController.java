package com.sakura.hmdp.controller;

import com.sakura.hmdp.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.sakura.hmdp.service.UploadService;

/**
 * Placeholder endpoints for upload APIs.
 */
@Slf4j
@RestController
@RequestMapping("/api/upload")
@Tag(name = "文件上传", description = "文件上传相关接口")
@RequiredArgsConstructor
public class UploadController {

    private final UploadService uploadService;

    @Operation(summary = "上传博客图片", description = "上传博客配图")
    @PostMapping("/blog")
    public Result<Void> uploadBlogImage(@Parameter(description = "图片文件") @RequestParam("file") MultipartFile file) {
        log.info("uploadBlogImage invoked, originalName={}", file.getOriginalFilename());
        try {
            uploadService.uploadBlogImage(file);
            return Result.ok();
        } catch (UnsupportedOperationException ex) {
            log.warn("Upload service not implemented: {}", ex.getMessage());
            return Result.fail(501, ex.getMessage());
        } catch (Exception ex) {
            log.error("uploadBlogImage failed", ex);
            return Result.fail("上传博客图片失败，请稍后重试");
        }
    }

    @Operation(summary = "删除博客图片", description = "删除指定的博客配图")
    @GetMapping("/blog/delete")
    public Result<Void> deleteBlogImage(@Parameter(description = "图片名称") @RequestParam("name") String name) {
        log.info("deleteBlogImage invoked, name={}", name);
        try {
            uploadService.deleteBlogImage(name);
            return Result.ok();
        } catch (UnsupportedOperationException ex) {
            log.warn("Upload service not implemented: {}", ex.getMessage());
            return Result.fail(501, ex.getMessage());
        } catch (Exception ex) {
            log.error("deleteBlogImage failed", ex);
            return Result.fail("删除博客图片失败，请稍后重试");
        }
    }
}
