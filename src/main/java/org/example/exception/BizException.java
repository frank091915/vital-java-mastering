package org.example.exception;

import org.example.common.ResultCode;

/**
 * ============================================================================
 * 业务异常 —— 后端世界的"主动举手报告"
 * ----------------------------------------------------------------------------
 * 使用场景：代码逻辑中发现"这事办不了"（比如要查的任务不存在），
 * 就 throw 一个 BizException，像快递分拣员发现地址错误时把包裹退回一样。
 *
 * 关键思维：业务代码只负责"发现问题并抛出"，
 * 至于怎么包装成 JSON 响应给前端 —— 不用你管，
 * GlobalExceptionHandler 会统一接住（见下一个类）。
 *
 * 这就是"关注点分离"：写业务的人专注于业务判断，
 * 错误怎么返回给前端是另一层的事。
 * ============================================================================
 */
public class BizException extends RuntimeException {

    /** 错误码（对应 ResultCode 里的数字） */
    private final int code;

    /** 用预定义错误码创建异常：throw new BizException(ResultCode.TASK_NOT_FOUND) */
    public BizException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
    }

    /** 错误码 + 自定义提示：throw new BizException(400, "任务标题不能超过100字") */
    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
