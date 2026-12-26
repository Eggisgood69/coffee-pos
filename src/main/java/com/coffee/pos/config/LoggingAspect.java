package com.coffee.pos.config;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** 只記錄方法與耗時；參數與回傳值含個資（例如 email），不寫入日誌。 */
@Aspect
@Component
public class LoggingAspect {
    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    @Pointcut("within(@org.springframework.web.bind.annotation.RestController *)")
    public void restControllerPointCut() {}

    @Around("restControllerPointCut()")
    public Object logAround(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.currentTimeMillis();
        String className = joinPoint.getSignature().getDeclaringTypeName();
        String methodName = joinPoint.getSignature().getName();

        try {
            Object result = joinPoint.proceed();
            logger.info(
                    "{}.{}() completed in {}ms",
                    className,
                    methodName,
                    System.currentTimeMillis() - start);
            return result;
        } catch (Exception e) {
            logger.error(
                    "{}.{}() failed with {}", className, methodName, e.getClass().getSimpleName());
            throw e;
        }
    }
}
