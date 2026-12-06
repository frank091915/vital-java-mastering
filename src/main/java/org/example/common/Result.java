package org.example.common;

/**
 * ============================================================================
 * 统一响应包装类 —— 所有接口的"标准快递盒"
 * ----------------------------------------------------------------------------
 * 前端类比：你封装的 request 拦截器期望的响应结构就是它：
 *   {
 *     "code": 0,            // 业务状态码，0 表示成功
 *     "message": "success", // 给人看的提示信息
 *     "data": { ... }       // 真正的业务数据
 *   }
 *
 * 为什么需要它？（后端核心思维之一：契约意识）
 *   如果每个接口随心所欲地返回数据，前端就要为每个接口写不同的解析逻辑。
 *   统一包装后，前端只需判断 code === 0，就可以放心取 data ——
 *   这就是"约定大于沟通"，团队协作的基石。
 *
 * @param <T> 泛型：data 字段的类型。Java 的泛型和 TypeScript 几乎一样，
 *            Result<Task> 表示"装任务的盒子"，Result<Page<Task>> 表示"装分页的盒子"
 * ============================================================================
 */
public class Result<T> {

    private int code;
    private String message;
    private T data;

    // ---- 私有构造：强制大家用下面的静态工厂方法，语义更清晰 ----
    private Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    /** 成功（无数据）：比如删除接口，只要告诉前端"成了" */
    public static <T> Result<T> ok() {
        return new Result<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getMessage(), null);
    }

    /** 成功（带数据）：最常用的返回方式 */
    public static <T> Result<T> ok(T data) {
        return new Result<>(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getMessage(), data);
    }

    /** 失败（用预定义错误码）：如 Result.fail(ResultCode.TASK_NOT_FOUND) */
    public static <T> Result<T> fail(ResultCode resultCode) {
        return new Result<>(resultCode.getCode(), resultCode.getMessage(), null);
    }

    /** 失败（错误码 + 自定义提示）：提示更具体，比如"标题不能为空" */
    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null);
    }

    // ---- getter/setter：Jackson 序列化成 JSON 时靠它们读字段 ----
    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
