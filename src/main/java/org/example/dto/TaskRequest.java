package org.example.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * ============================================================================
 * DTO（Data Transfer Object）—— 前端入参的"安检门"
 * ----------------------------------------------------------------------------
 * DTO 的职责：定义"前端可以给我传什么"，并在进门前完成校验。
 *
 * 为什么不直接用 Entity 接收参数？（后端核心思维：不信任任何外部输入）
 *   1. 安全：如果用 Task 实体接收，黑客可能传入 id、createTime 等
 *      不该由前端控制的字段（这叫"批量赋值漏洞"）
 *   2. 解耦：前端传参的结构和数据库表结构是两回事，各改各的互不影响
 *
 * 校验注解（jakarta.validation）：
 *   @NotBlank  不能为空且不能只含空白字符（针对字符串）
 *   @Size      长度限制
 *   @Min/@Max  数值范围
 * 前端传参不满足时，Spring 自动抛异常 → 全局异常处理器转成友好提示，
 * Controller 里的代码完全不用写 if-else 校验逻辑。
 * ============================================================================
 */
public class TaskRequest {

    @NotBlank(message = "标题不能为空")
    @Size(max = 100, message = "标题不能超过100个字符")
    private String title;

    @Size(max = 500, message = "描述不能超过500个字符")
    private String description;

    @Min(value = 0, message = "状态只能是 0(待办)/1(进行中)/2(已完成)")
    @Max(value = 2, message = "状态只能是 0(待办)/1(进行中)/2(已完成)")
    private Integer status;

    @Min(value = 0, message = "优先级只能是 0(低)/1(中)/2(高)")
    @Max(value = 2, message = "优先级只能是 0(低)/1(中)/2(高)")
    private Integer priority;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getPriority() {
        return priority;
    }

    public void setPriority(Integer priority) {
        this.priority = priority;
    }
}
