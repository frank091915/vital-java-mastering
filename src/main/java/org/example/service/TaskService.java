package org.example.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.example.dto.TaskRequest;
import org.example.entity.Task;

import java.util.Map;

/**
 * ============================================================================
 * Service 接口 —— 业务能力的"菜单"
 * ----------------------------------------------------------------------------
 * 为什么 Service 要拆成 接口 + 实现类 两个文件？
 *   1. 面向接口编程：Controller 只依赖"菜单"（接口），不关心"厨师"（实现），
 *      以后换实现（比如加缓存版 TaskServiceImpl）Controller 一行不用改
 *   2. Spring 的 AOP（事务、日志等增强）默认基于接口生成代理
 *   3. 写单元测试时可以轻松替换实现（Mock）
 * ============================================================================
 */
public interface TaskService {

    /** 分页查询任务列表，支持按状态筛选、按标题模糊搜索 */
    Page<Task> pageQuery(long pageNum, long pageSize, Integer status, String keyword);

    /** 按 id 查询单个任务，不存在则抛业务异常 */
    Task getByIdOrThrow(Long id);

    /** 创建任务 */
    Task create(TaskRequest request);

    /** 更新任务（全量更新，不存在则抛业务异常） */
    Task update(Long id, TaskRequest request);

    /** 删除任务 */
    void delete(Long id);

    /** 按状态分组统计任务数量（教学：自定义 SQL 的用法） */
    Map<String, Long> statsByStatus();
}
