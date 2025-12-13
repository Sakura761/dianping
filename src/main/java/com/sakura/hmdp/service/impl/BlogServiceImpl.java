package com.sakura.hmdp.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sakura.hmdp.common.UserContext;
import com.sakura.hmdp.constant.CacheConstants;
import com.sakura.hmdp.dto.LoginUserDTO;
import com.sakura.hmdp.dto.UserSummaryDTO;
import com.sakura.hmdp.entity.Blog;
import com.sakura.hmdp.entity.User;
import com.sakura.hmdp.exception.BusinessException;
import com.sakura.hmdp.mapper.BlogMapper;
import com.sakura.hmdp.service.BlogService;
import com.sakura.hmdp.service.UserService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class BlogServiceImpl extends ServiceImpl<BlogMapper, Blog> implements BlogService {

    private final UserService userService;
    private final StringRedisTemplate stringRedisTemplate;
    private final FollowServiceImpl followService;
    @Override
    public List<Blog> queryHotBlogs(int current) {
        int pageCurrent = Math.max(current, 1);
        Page<Blog> page = this.lambdaQuery()
                .orderByDesc(Blog::getLiked)
                .orderByDesc(Blog::getUpdateTime)
                .page(new Page<>(pageCurrent, CacheConstants.DEFAULT_PAGE_SIZE));
        List<Blog> records = page.getRecords();
        enrichBlogs(records);
        return records;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int likeBlog(Long blogId) {
        if (blogId == null) {
            throw new IllegalArgumentException("博客ID不能为空");
        }
        LoginUserDTO loginUser = requireLoginUser();
        String redisKey = CacheConstants.BLOG_LIKED_KEY_PREFIX + blogId;
        String userKey = loginUser.getId().toString();
        Double score = stringRedisTemplate.opsForZSet().score(redisKey, userKey);
        boolean liked = score != null;
        boolean success;
        if (liked) {
            success = this.lambdaUpdate() 
                    .setSql("liked = liked - 1")
                    .eq(Blog::getId, blogId)
                    .gt(Blog::getLiked, 0)
                    .update();
            if (success) {
                stringRedisTemplate.opsForZSet().remove(redisKey, userKey);
            }
        } else {
            success = this.lambdaUpdate()
                    .setSql("liked = liked + 1")
                    .eq(Blog::getId, blogId)
                    .update();
            if (success) {
                stringRedisTemplate.opsForZSet().add(redisKey, userKey, System.currentTimeMillis());
            }
        }
        if (!success) {
            if (getById(blogId) == null) {
                throw new IllegalArgumentException("博客不存在");
            }
            throw new IllegalStateException("更新点赞状态失败，请稍后重试");
        }
        Blog blog = getById(blogId);
        return blog != null && blog.getLiked() != null ? blog.getLiked() : 0;
    }

    @Override
    public Blog getBlog(Long blogId) {
        if (blogId == null) {
            return null;
        }
        Blog blog = getById(blogId);
        if (blog == null) {
            return null;
        }
        enrichBlogs(Collections.singletonList(blog));
        return blog;
    }

    @Override
    public List<LoginUserDTO> getBlogLikes(Long blogId) {
        if (blogId == null) {
            return Collections.emptyList();
        }
        String redisKey = CacheConstants.BLOG_LIKED_KEY_PREFIX + blogId;
        Set<String> userIds = stringRedisTemplate.opsForZSet().reverseRange(redisKey, 0, 4);
        if (CollectionUtils.isEmpty(userIds)) {
            return Collections.emptyList();
        }
        List<Long> idList = userIds.stream().map(Long::valueOf).collect(Collectors.toList());
        List<User> users = userService.listByIds(idList);
        Map<Long, User> userMap = users.stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        List<LoginUserDTO> result = new ArrayList<>(idList.size());
        for (Long id : idList) {
            User user = userMap.get(id);
            if (user != null) {
                LoginUserDTO dto = new LoginUserDTO();
                dto.setId(user.getId());
                dto.setNickName(user.getNickName());
                dto.setIcon(user.getIcon());
                result.add(dto);
            }
        }
        return result;
    }

    @Override
    public List<Blog> queryMyBlogs(int current) {
        LoginUserDTO loginUser = requireLoginUser();
        return queryBlogsByUser(loginUser.getId(), current);
    }

    @Override
    public List<Blog> queryBlogsByUser(Long userId, int current) {
        if (userId == null) {
            return Collections.emptyList();
        }
        int pageCurrent = Math.max(current, 1);
        Page<Blog> page = this.lambdaQuery()
                .eq(Blog::getUserId, userId)
                .orderByDesc(Blog::getCreateTime)
                .page(new Page<>(pageCurrent, CacheConstants.DEFAULT_PAGE_SIZE));
        List<Blog> records = page.getRecords();
        enrichBlogs(records);
        return records;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createBlog(Blog blog) {
        if (blog == null) {
            throw new IllegalArgumentException("博客内容不能为空");
        }
        validateBlog(blog);
        LoginUserDTO loginUser = requireLoginUser();
        blog.setUserId(loginUser.getId());
        if (blog.getLiked() == null) {
            blog.setLiked(0);
        }
        if (blog.getComments() == null) {
            blog.setComments(0);
        }
        boolean saved = this.save(blog);
        if (!saved || blog.getId() == null) {
            throw new IllegalStateException("发布博客失败，请稍后再试");
        }
        //推送给粉丝
        //先获取用户的所有粉丝
        List<UserSummaryDTO> followers = followService.getCommonFollows(loginUser.getId());
        for (UserSummaryDTO follower : followers) {
            String feedKey = CacheConstants.FEED_KEY_PREFIX + follower.getId();
            stringRedisTemplate.opsForZSet().add(feedKey, blog.getId().toString(), System.currentTimeMillis());
        }
        log.info("Blog {} created by user {}", blog.getId(), loginUser.getId());
        return blog.getId();
    }

    @Override
    public Object queryBlogOfFollow(Long max, Integer offset) {
        LoginUserDTO loginUser = requireLoginUser();
        String feedKey = CacheConstants.FEED_KEY_PREFIX + loginUser.getId();
        Set<String> blogIdSet = stringRedisTemplate.opsForZSet()
                .reverseRangeByScore(feedKey, 0, max, offset, CacheConstants.DEFAULT_PAGE_SIZE);
        if (CollectionUtils.isEmpty(blogIdSet)) {
            return Collections.emptyList();
        }
        List<Long> blogIds = blogIdSet.stream().map(Long::valueOf).collect(Collectors.toList());
        List<Blog> blogs = this.listByIds(blogIds);
        return blogs;
    }

    private void enrichBlogs(List<Blog> blogs) {
        if (CollectionUtils.isEmpty(blogs)) {
            return;
        }
        Set<Long> userIds = blogs.stream()
                .map(Blog::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty()
                ? Collections.emptyMap()
                : userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        LoginUserDTO loginUser = UserContext.get();
        Long currentUserId = loginUser != null ? loginUser.getId() : null;
        for (Blog blog : blogs) {
            User owner = blog.getUserId() != null ? userMap.get(blog.getUserId()) : null;
            if (owner != null) {
                blog.setName(owner.getNickName());
                blog.setIcon(owner.getIcon());
            }
            boolean isLike = currentUserId != null && isBlogLikedByUser(blog.getId(), currentUserId);
            blog.setIsLike(isLike);
        }
    }

    private boolean isBlogLikedByUser(Long blogId, Long userId) {
        if (blogId == null || userId == null) {
            return false;
        }
        String redisKey = CacheConstants.BLOG_LIKED_KEY_PREFIX + blogId;
        Double score = stringRedisTemplate.opsForZSet().score(redisKey, userId.toString());
        return score != null;
    }

    private LoginUserDTO requireLoginUser() {
        LoginUserDTO loginUser = UserContext.get();
        if (loginUser == null || loginUser.getId() == null) {
            throw new BusinessException(401, "未登录或登录状态已失效");
        }
        return loginUser;
    }

    private void validateBlog(Blog blog) {
        if (blog.getShopId() == null) {
            throw new IllegalArgumentException("商户ID不能为空");
        }
        if (!StringUtils.hasText(blog.getTitle())) {
            throw new IllegalArgumentException("标题不能为空");
        }
        if (!StringUtils.hasText(blog.getContent())) {
            throw new IllegalArgumentException("内容不能为空");
        }
        if (!StringUtils.hasText(blog.getImages())) {
            throw new IllegalArgumentException("至少上传一张图片");
        }
    }
}
