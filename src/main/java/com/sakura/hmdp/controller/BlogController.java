package com.sakura.hmdp.controller;

import com.sakura.hmdp.common.Result;
import com.sakura.hmdp.dto.LoginUserDTO;
import com.sakura.hmdp.dto.ScrollResult;
import com.sakura.hmdp.entity.Blog;
import com.sakura.hmdp.service.BlogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Placeholder endpoints for blog operations.
 */
@Slf4j
@RestController
@RequestMapping("/api/blog")
@Tag(name = "博客管理", description = "博客相关接口，包括发布、点赞、查询等")
@RequiredArgsConstructor
public class BlogController {

    private final BlogService blogService;

    @Operation(summary = "查询热门博客", description = "分页查询热门博客列表")
    @GetMapping("/hot")
    public Result<List<Blog>> queryHotBlogs(@Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer current) {
        log.info("queryHotBlogs invoked, current={}", current);
        return Result.ok(blogService.queryHotBlogs(current));
    }

    @Operation(summary = "点赞博客", description = "对指定博客进行点赞或取消点赞")
    @PutMapping("/like/{id}")
    public Result<Integer> likeBlog(@Parameter(description = "博客ID") @PathVariable("id") Long id) {
        log.info("likeBlog invoked, blogId={}", id);
        return Result.ok(blogService.likeBlog(id));
    }

    @Operation(summary = "查询博客详情", description = "根据ID查询博客详细信息")
    @GetMapping("/{id}")
    public Result<Blog> getBlog(@Parameter(description = "博客ID") @PathVariable("id") Long id) {
        log.info("getBlog invoked, blogId={}", id);
        Blog blog = blogService.getBlog(id);
        if (blog == null) {
            return Result.fail(404, "博客不存在");
        }
        return Result.ok(blog);
    }

    @Operation(summary = "查询博客点赞列表", description = "查询指定博客的点赞用户列表")
    @GetMapping("/likes/{id}")
    public Result<List<LoginUserDTO>> getBlogLikes(@Parameter(description = "博客ID") @PathVariable("id") Long id) {
        log.info("getBlogLikes invoked, blogId={}", id);
        return Result.ok(blogService.getBlogLikes(id));
    }

    @Operation(summary = "查询我的博客", description = "分页查询当前登录用户发布的博客")
    @GetMapping("/of/me")
    public Result<List<Blog>> queryMyBlogs(@Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer current) {
        log.info("queryMyBlogs invoked, current={}", current);
        return Result.ok(blogService.queryMyBlogs(current));
    }

    @Operation(summary = "查询用户博客", description = "分页查询指定用户发布的博客")
    @GetMapping("/of/user")
    public Result<List<Blog>> queryBlogsByUser(@Parameter(description = "用户ID") @RequestParam("id") Long userId,
                                               @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer current) {
        log.info("queryBlogsByUser invoked, userId={}, current={}", userId, current);
        return Result.ok(blogService.queryBlogsByUser(userId, current));
    }

    @Operation(summary = "发布博客", description = "发布新的博客内容")
    @PostMapping
    public Result<Long> createBlog(@RequestBody Blog blog) {
        log.info("createBlog invoked");
        return Result.ok(blogService.createBlog(blog), "发布成功");
    }
    @GetMapping("/of/follow")
    @Operation(summary = "查询关注用户的博客", description = "基于滚动分页查询关注用户发布的博客")
    public Result<ScrollResult> queryBlogOfFollow(@RequestParam("max") Long max,
                                                  @RequestParam(value = "offset", defaultValue = "0") Integer offset) {
        log.info("queryBlogOfFollow invoked, max={}, offset={}", max, offset);
        return Result.ok(blogService.queryBlogOfFollow(max, offset));
    }
}
