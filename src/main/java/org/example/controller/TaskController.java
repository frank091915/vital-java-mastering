package org.example.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.Valid;
import org.example.common.Result;
import org.example.dto.TaskRequest;
import org.example.entity.Task;
import org.example.service.TaskService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * ============================================================================
 * Controller —— 应用的"门面/前台接待"，只做三件事
 * ----------------------------------------------------------------------------
 *   1. 接收 HTTP 请求，把参数绑定成 Java 对象
 *   2. 调用 Service 干活
 *   3. 把结果装进 Result 返回
 *
 * 黄金法则：Controller 要"薄"！不写业务逻辑、不碰数据库。
 * 它就像餐厅服务员：负责点菜和传菜，炒菜是厨房（Service）的事。
 *
 * RESTful 风格速记（前端一定很熟）：
 *   GET    /api/tasks       查询列表
 *   GET    /api/tasks/{id}  查询单个
 *   POST   /api/tasks       创建
 *   PUT    /api/tasks/{id}  更新
 *   DELETE /api/tasks/{id}  删除
 *
 * 参数绑定的三种方式（务必分清）：
 *   @PathVariable  从 URL 路径取：/api/tasks/5 → id=5
 *   @RequestParam  从 URL 问号后取：?page=1&status=0
 *   @RequestBody   从请求体取（JSON）→ 自动反序列化成 DTO 对象
 * ============================================================================
 */
@RestController                      // = @Controller + @ResponseBody：返回值直接序列化为 JSON
@RequestMapping("/api/tasks")        // 本类所有接口的 URL 前缀
public class TaskController {

    private final TaskService taskService;

    /** 构造器注入 Service（和 Service 注入 Mapper 是同一个套路） */
    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    /**
     * 分页查询：GET /api/tasks?pageNum=1&pageSize=10&status=0&keyword=学习
     *
     * @RequestParam 的参数默认从 URL query string 读取；
     * required = false 表示可以不传，defaultValue 给默认值。
     * 注意 status 用包装类型 Integer 而不是 int —— int 不能为 null，
     * 无法区分"前端没传"和"前端传了 0"，这是 Java Web 的经典坑！
     */
    @GetMapping
    public Result<Page<Task>> page(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        return Result.ok(taskService.pageQuery(pageNum, pageSize, status, keyword));
    }

    /** 查询单个：GET /api/tasks/5 */
    @GetMapping("/{id}")
    public Result<Task> getById(@PathVariable Long id) {
        return Result.ok(taskService.getByIdOrThrow(id));
    }

    /**
     * 创建：POST /api/tasks，body 是 JSON。
     *
     * @Valid 是校验的"启动开关"：没有它，TaskRequest 上的 @NotBlank 等注解不会生效。
     * 校验失败会自动抛异常，被全局异常处理器转成 400 响应 —— Controller 零校验代码。
     */
    @PostMapping
    public Result<Task> create(@Valid @RequestBody TaskRequest request) {
        return Result.ok(taskService.create(request));
    }

    /** 更新：PUT /api/tasks/5 */
    @PutMapping("/{id}")
    public Result<Task> update(@PathVariable Long id, @Valid @RequestBody TaskRequest request) {
        return Result.ok(taskService.update(id, request));
    }

    /** 删除：DELETE /api/tasks/5 */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        taskService.delete(id);
        return Result.ok();
    }

    /** 状态统计：GET /api/tasks/stats → {todo:2, doing:1, done:2} */
    @GetMapping("/stats")
    public Result<Map<String, Long>> stats() {
        return Result.ok(taskService.statsByStatus());
    }
}
