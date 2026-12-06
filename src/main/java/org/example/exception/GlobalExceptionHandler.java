package org.example.exception;

import org.example.common.Result;
import org.example.common.ResultCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

/**
 * ============================================================================
 * 全局异常处理器 —— 整个应用的"售后服务部"
 * ----------------------------------------------------------------------------
 * @RestControllerAdvice 的作用：
 *   拦截所有 Controller 抛出的异常，在这里统一"售后处理"。
 *
 * 为什么它是核心心法？（后端思维：永远不要让异常裸奔到前端）
 *   没有它时，代码抛异常 → Spring 默认返回一大段 HTML 错误页或堆栈信息，
 *   前端没法解析，还会泄露内部实现细节（安全风险）。
 *   有了它，任何异常都被翻译成标准 Result JSON，前端体验一致。
 *
 * 工作流程（责任链式匹配）：
 *   Controller 抛异常 → Spring 按异常类型找最匹配的 @ExceptionHandler 方法
 *   → 方法返回 Result 对象 → Jackson 序列化为 JSON 响应
 *
 * 前端类比：这就是axios拦截器里统一处理错误的后端版本。
 * ============================================================================
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 处理我们自己抛的业务异常。
     * 比如 Service 层 throw new BizException(ResultCode.TASK_NOT_FOUND)
     * 就会精准落到这里，转成 {code:1001, message:"任务不存在"}。
     */
    @ExceptionHandler(BizException.class)
    public Result<Void> handleBizException(BizException e) {
        // 业务异常是"预期内的错误"，用 warn 级别记录即可，不算系统故障
        log.warn("业务异常: code={}, message={}", e.getCode(), e.getMessage());
        return Result.fail(e.getCode(), e.getMessage());
    }

    /**
     * 处理参数校验失败（@Valid 校验不通过时 Spring 抛出）。
     * 把所有字段的错误信息拼成一句话返回，比如 "title: 标题不能为空; priority: 优先级只能是0/1/2"。
     * 前端拿到可以直接 toast 展示。
     */
    @ExceptionHandler(BindException.class)
    public Result<Void> handleBindException(BindException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(this::formatFieldError)
                .collect(Collectors.joining("; "));
        log.warn("参数校验失败: {}", message);
        return Result.fail(ResultCode.PARAM_ERROR.getCode(), message);
    }

    /** 缺少必填的 URL 参数，如 /api/tasks?page= 少了 page */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Result<Void> handleMissingParam(MissingServletRequestParameterException e) {
        return Result.fail(ResultCode.PARAM_ERROR.getCode(), "缺少必填参数: " + e.getParameterName());
    }

    /** 参数类型不对，比如 /api/tasks/abc 但接口期望数字 id */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result<Void> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return Result.fail(ResultCode.PARAM_ERROR.getCode(),
                "参数类型错误: " + e.getName() + " 应为 " + e.getRequiredType().getSimpleName());
    }

    /** 请求体不是合法 JSON（前端 body 拼错了） */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<Void> handleNotReadable(HttpMessageNotReadableException e) {
        return Result.fail(ResultCode.PARAM_ERROR.getCode(), "请求体格式错误，请检查 JSON");
    }

    /** 访问了不存在的路径，返回 404 语义 */
    @ExceptionHandler(NoResourceFoundException.class)
    public Result<Void> handleNotFound(NoResourceFoundException e) {
        return Result.fail(ResultCode.NOT_FOUND);
    }

    /**
     * 兜底处理：所有没被上面接住的异常都会落到这里。
     * 关键思维：未知异常必须记完整堆栈日志（方便排查），
     * 但返回给前端的提示要模糊（"系统繁忙"），绝不泄露堆栈 —— 安全红线！
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("系统异常: ", e);  // 第二个参数传异常对象，会打印完整堆栈
        return Result.fail(ResultCode.SYSTEM_ERROR);
    }

    /** 把单个字段错误格式化成 "字段名: 错误原因" */
    private String formatFieldError(FieldError error) {
        return error.getField() + ": " + error.getDefaultMessage();
    }
}
