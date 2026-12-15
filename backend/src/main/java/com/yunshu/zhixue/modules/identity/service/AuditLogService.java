package com.yunshu.zhixue.modules.identity.service;

import com.yunshu.zhixue.common.web.RequestContext;
import com.yunshu.zhixue.common.web.RequestUtil;
import com.yunshu.zhixue.modules.identity.entity.OperationLog;
import com.yunshu.zhixue.modules.identity.mapper.OperationLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 后台操作审计。detail 只能放变更摘要，不得包含密码、验证码、token 或联系方式明文。
 */
@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final OperationLogMapper operationLogMapper;

    public void record(Long adminUserId, String action, String objectType, String objectId,
                       String detailJson, HttpServletRequest request) {
        OperationLog log = new OperationLog();
        log.setAdminUserId(adminUserId);
        log.setAction(action);
        log.setObjectType(objectType);
        log.setObjectId(objectId);
        log.setDetail(detailJson);
        log.setRequestId(RequestContext.requestId());
        log.setIp(request == null ? null : RequestUtil.clientIp(request));
        operationLogMapper.insert(log);
    }
}