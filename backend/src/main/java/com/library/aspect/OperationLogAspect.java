package com.library.aspect;

import com.library.entity.OperationLog;
import com.library.security.UserContext;
import com.library.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Arrays;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    private final OperationLogService operationLogService;

    @Around("execution(* com.library.controller.*.*(..)) && (" +
            "@annotation(org.springframework.web.bind.annotation.PostMapping) || " +
            "@annotation(org.springframework.web.bind.annotation.PutMapping) || " +
            "@annotation(org.springframework.web.bind.annotation.DeleteMapping))")
    public Object logOperation(ProceedingJoinPoint joinPoint) throws Throwable {
        Object result = joinPoint.proceed();
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest request = attrs.getRequest();
                OperationLog opLog = new OperationLog();
                opLog.setUserId(UserContext.getUserId());
                opLog.setUsername(UserContext.getUsername());
                opLog.setOperation(request.getMethod() + " " + request.getRequestURI());
                opLog.setMethod(joinPoint.getSignature().toShortString());
                String params = Arrays.toString(joinPoint.getArgs());
                opLog.setParams(params.length() > 500 ? params.substring(0, 500) : params);
                opLog.setIp(request.getRemoteAddr());
                operationLogService.save(opLog);
            }
        } catch (Exception e) {
            log.error("记录操作日志失败", e);
        }
        return result;
    }
}
