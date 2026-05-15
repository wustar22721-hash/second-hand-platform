package com.secondhand.module.user.service;

import com.secondhand.module.user.dto.LoginDTO;
import com.secondhand.module.user.dto.RegisterDTO;
import com.secondhand.module.user.dto.UpdateProfileDTO;
import com.secondhand.module.user.vo.LoginVO;
import com.secondhand.module.user.vo.UserVO;

/**
 * 用户服务接口
 */
public interface UserService {

    /**
     * 用户注册
     *
     * @param dto 注册信息
     */
    void register(RegisterDTO dto);

    /**
     * 用户登录
     *
     * @param dto 登录信息
     * @return 登录结果（Token + 用户信息）
     */
    LoginVO login(LoginDTO dto);

    /**
     * 刷新 Token
     *
     * @param refreshToken Refresh Token
     * @return 新的登录结果
     */
    LoginVO refreshToken(String refreshToken);

    /**
     * 获取当前登录用户信息
     *
     * @return 用户信息视图
     */
    UserVO getCurrentUser();

    /**
     * 修改个人信息
     *
     * @param dto 修改信息
     */
    void updateProfile(UpdateProfileDTO dto);

    /**
     * 退出登录（清除 Redis 中的 Refresh Token）
     */
    void logout();
}
