package com.secondhand.admin.service;

import com.secondhand.admin.entity.Report;
import com.secondhand.admin.mapper.ReportMapper;
import com.secondhand.common.exception.BusinessException;
import com.secondhand.common.result.ResultCode;
import com.secondhand.module.user.entity.User;
import com.secondhand.module.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * 举报服务（用户端）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportMapper reportMapper;
    private final UserMapper userMapper;

    /**
     * 用户提交举报
     */
    public void submitReport(String targetType, Long targetId, String reason) {
        Long userId = getCurrentUserId();
        Report report = Report.builder()
                .reporterId(userId)
                .targetType(targetType)
                .targetId(targetId)
                .reason(reason)
                .status(0) // 待处理
                .build();
        reportMapper.insert(report);
        log.info("举报已提交: reporterId={}, targetType={}, targetId={}", userId, targetType, targetId);
    }

    private Long getCurrentUserId() {
        Object details = SecurityContextHolder.getContext().getAuthentication().getDetails();
        if (details instanceof Long) return (Long) details;
        User user = userMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<User>()
                .eq(User::getUsername, SecurityContextHolder.getContext().getAuthentication().getName()));
        if (user == null) throw new BusinessException(ResultCode.USER_NOT_FOUND);
        return user.getId();
    }
}
