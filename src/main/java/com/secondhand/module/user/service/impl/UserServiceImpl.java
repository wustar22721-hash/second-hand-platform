package com.secondhand.module.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.secondhand.common.exception.BusinessException;
import com.secondhand.common.result.ResultCode;
import com.secondhand.common.utils.JwtUtil;
import com.secondhand.module.user.dto.LoginDTO;
import com.secondhand.module.user.dto.RegisterDTO;
import com.secondhand.module.user.dto.UpdateProfileDTO;
import com.secondhand.module.user.entity.User;
import com.secondhand.module.user.mapper.UserMapper;
import com.secondhand.module.user.service.TokenRevocationService;
import com.secondhand.module.user.service.UserService;
import com.secondhand.module.user.vo.LoginVO;
import com.secondhand.module.user.vo.UserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

/**
 * 用户服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final RedisTemplate<String, Object> redisTemplate;
    private final TokenRevocationService tokenRevocationService;

    @Value("${jwt.secret}")
    private String jwtSecret;

    /** Refresh Token 在 Redis 中的 Key 前缀 */
    private static final String REFRESH_TOKEN_PREFIX = "refresh_token:";

    // ==================== 注册 ====================

    @Override
    @Transactional
    public void register(RegisterDTO dto) {
        // 1. 校验两次密码是否一致
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new BusinessException(ResultCode.PASSWORD_NOT_MATCH);
        }

        // 2. 校验用户名唯一性
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, dto.getUsername());
        if (userMapper.selectCount(queryWrapper) > 0) {
            throw new BusinessException(ResultCode.USER_ALREADY_EXISTS);
        }

        // 3. 构建用户实体
        User user = User.builder()
                .username(dto.getUsername())
                .password(passwordEncoder.encode(dto.getPassword()))
                .nickname(dto.getNickname() != null ? dto.getNickname() : dto.getUsername())
                .role("USER")
                .status(1)
                .creditScore(100)
                .gender(0)
                .build();

        // 4. 保存至数据库
        userMapper.insert(user);
        log.info("用户注册成功: username={}, id={}", user.getUsername(), user.getId());
    }

    // ==================== 登录 ====================

    @Override
    public LoginVO login(LoginDTO dto) {
        // 1. 查询用户
        User user = findByUsername(dto.getUsername());

        // 2. 校验用户状态
        if (user.getStatus() == 0) {
            throw new BusinessException(ResultCode.USER_ACCOUNT_DISABLED);
        }

        // 3. 校验密码
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.USER_PASSWORD_ERROR);
        }

        // 4. 生成 Token 并返回
        LoginVO loginVO = generateLoginVO(user);
        log.info("用户登录成功: username={}", user.getUsername());
        return loginVO;
    }

    // ==================== 刷新 Token ====================

    @Override
    public LoginVO refreshToken(String refreshToken) {
        // 1. 解析 Refresh Token（过期会自动抛出 ExpiredJwtException）
        Long userId;
        try {
            userId = JwtUtil.getUserId(jwtSecret, refreshToken);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.REFRESH_TOKEN_INVALID);
        }

        // 2. 校验 Redis 中是否存在该 Refresh Token
        String redisKey = REFRESH_TOKEN_PREFIX + userId;
        String storedToken = (String) redisTemplate.opsForValue().get(redisKey);
        if (storedToken == null || !storedToken.equals(refreshToken)) {
            throw new BusinessException(ResultCode.REFRESH_TOKEN_INVALID);
        }

        // 3. 查询用户
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        if (user.getStatus() == 0) {
            throw new BusinessException(ResultCode.USER_ACCOUNT_DISABLED);
        }

        // 4. 生成新 Token 并更新 Redis
        LoginVO loginVO = generateLoginVO(user);
        log.info("Token 刷新成功: userId={}", userId);
        return loginVO;
    }

    // ==================== 获取当前用户 ====================

    @Override
    public UserVO getCurrentUser() {
        User user = getCurrentUserEntity();
        return toUserVO(user);
    }

    // ==================== 修改个人信息 ====================

    @Override
    @Transactional
    public void updateProfile(UpdateProfileDTO dto) {
        User user = getCurrentUserEntity();

        // 只更新非空字段
        if (dto.getNickname() != null) {
            user.setNickname(dto.getNickname());
        }
        if (dto.getAvatar() != null) {
            user.setAvatar(dto.getAvatar());
        }
        if (dto.getGender() != null) {
            user.setGender(dto.getGender());
        }
        if (dto.getPhone() != null) {
            user.setPhone(dto.getPhone());
        }
        if (dto.getEmail() != null) {
            user.setEmail(dto.getEmail());
        }

        userMapper.updateById(user);
        log.info("用户信息更新成功: userId={}", user.getId());
    }

    // ==================== 退出登录 ====================

    @Override
    public void logout() {
        User user = getCurrentUserEntity();
        String redisKey = REFRESH_TOKEN_PREFIX + user.getId();
        redisTemplate.delete(redisKey);
        // 吊销所有旧 Token（递增版本号）
        tokenRevocationService.revoke(user.getId());
        log.info("用户退出登录: userId={}", user.getId());
    }

    // ==================== 内部工具方法 ====================

    /**
     * 根据用户名查询用户
     */
    private User findByUsername(String username) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(queryWrapper);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        return user;
    }

    /**
     * 获取当前登录用户的实体
     */
    private User getCurrentUserEntity() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        String username = authentication.getName();
        return findByUsername(username);
    }

    /**
     * 生成 LoginVO（包含 Token 和用户信息）
     */
    private LoginVO generateLoginVO(User user) {
        // 获取当前 token 版本号（用于吊销检测）
        long tokenVersion = tokenRevocationService.getVersion(user.getId());

        // 生成 Access Token（2小时）
        String accessToken = JwtUtil.generateAccessToken(jwtSecret, user.getId(), user.getUsername(), user.getRole(), tokenVersion);

        // 生成 Refresh Token（7天）
        String refreshToken = JwtUtil.generateRefreshToken(jwtSecret, user.getId(), user.getUsername(), user.getRole(), tokenVersion);

        // Refresh Token 存入 Redis（7天TTL）
        String redisKey = REFRESH_TOKEN_PREFIX + user.getId();
        redisTemplate.opsForValue().set(redisKey, refreshToken, JwtUtil.REFRESH_TOKEN_EXPIRE, TimeUnit.MILLISECONDS);

        // 计算过期时间戳
        long expireTime = System.currentTimeMillis() + JwtUtil.ACCESS_TOKEN_EXPIRE;

        return LoginVO.builder()
                .token(accessToken)
                .refreshToken(refreshToken)
                .expireTime(expireTime)
                .userInfo(toUserVO(user))
                .build();
    }

    /**
     * User 实体转 UserVO
     */
    private UserVO toUserVO(User user) {
        return UserVO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .avatar(user.getAvatar())
                .gender(user.getGender())
                .phone(user.getPhone())
                .email(user.getEmail())
                .role(user.getRole())
                .creditScore(user.getCreditScore())
                .build();
    }
}
