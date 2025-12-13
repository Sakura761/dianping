package com.sakura.hmdp.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sakura.hmdp.common.UserContext;
import com.sakura.hmdp.constant.CacheConstants;
import com.sakura.hmdp.dto.LoginUserDTO;
import com.sakura.hmdp.dto.ScrollResult;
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
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class BlogServiceImpl extends ServiceImpl<BlogMapper, Blog> implements BlogService {

    private static final String FEED_KEY = "feed:";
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
        List<UserSummaryDTO> follows = followService.getCommonFollows(loginUser.getId());
        for (UserSummaryDTO follow : follows) {
            String feedKey = CacheConstants.FEED_KEY_PREFIX + follow.getId();
            stringRedisTemplate.opsForZSet().add(feedKey, blog.getId().toString(), System.currentTimeMillis());
        }
        log.info("Blog {} created by user {}", blog.getId(), loginUser.getId());
        return blog.getId();
    }

    @Override
    public ScrollResult queryBlogOfFollow(Long max, Integer offset) {
        // 1.获取当前用户
        Long userId = UserContext.get().getId();
        // 2.查询收件箱 ZREVRANGEBYSCORE key Max Min LIMIT offset count
        String key = FEED_KEY + userId;
        Set<ZSetOperations.TypedTuple<String>> typedTuples = stringRedisTemplate.opsForZSet()
                .reverseRangeByScoreWithScores(key, 0, max, offset, 2);
        // 3.非空判断
        if (typedTuples == null || typedTuples.isEmpty()) {
            return null;
        }
        // 4.解析数据：blogId、minTime（时间戳）、offset
        List<Long> ids = new ArrayList<>(typedTuples.size());
        long minTime = 0; // 2
        int os = 1; // 2
        for (ZSetOperations.TypedTuple<String> tuple : typedTuples) { // 5 4 4 2 2
            // 4.1.获取id
            ids.add(Long.valueOf(Objects.requireNonNull(tuple.getValue())));
            // 4.2.获取分数(时间戳）
            long time = Objects.requireNonNull(tuple.getScore()).longValue();
            if(time == minTime){
                os++;
            }else{
                minTime = time;
                os = 1;
            }
        }
        os = minTime == max ? os : os + offset;
        // 5.根据id查询blog
        String idStr = StrUtil.join(",", ids);
        List<Blog> blogs = query().in("id", ids).last("ORDER BY FIELD(id," + idStr + ")").list();

        enrichBlogs(blogs);

        // 6.封装并返回
        ScrollResult r = new ScrollResult();
        r.setList(blogs);
        r.setOffset(os);
        r.setMinTime(minTime);
        return r;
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
