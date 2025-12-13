package com.sakura.hmdp.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sakura.hmdp.dto.LoginUserDTO;
import com.sakura.hmdp.dto.ScrollResult;
import com.sakura.hmdp.entity.Blog;

import java.util.List;

/**
 * Business abstraction for blog related operations.
 */
public interface BlogService extends IService<Blog> {

    List<Blog> queryHotBlogs(int current);

    int likeBlog(Long blogId);

    Blog getBlog(Long blogId);

    List<LoginUserDTO> getBlogLikes(Long blogId);

    List<Blog> queryMyBlogs(int current);

    List<Blog> queryBlogsByUser(Long userId, int current);

    Long createBlog(Blog blog);

    ScrollResult queryBlogOfFollow(Long max, Integer offset);
}
