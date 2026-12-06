package org.example.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.common.ResultCode;
import org.example.common.UserContext;
import org.example.dto.TaskRequest;
import org.example.entity.Task;
import org.example.exception.BizException;
import org.example.mapper.TaskMapper;
import org.example.service.TaskService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * ============================================================================
 * Service 实现类 —— 业务逻辑的"大脑"，后端开发的主战场
 * ----------------------------------------------------------------------------
 * 分层的黄金法则（背下来，受用终身）：
 *   Controller：只管"接请求、转参数、回响应"，不写业务逻辑
 *   Service   ：所有业务判断、流程编排、事务控制都在这层
 *   Mapper    ：只管和数据库对话，不写任何业务判断
 *
 * @Service 注解：告诉 Spring"请把这个类交给容器管理"。
 * 启动时 Spring 会自动 new 一个实例（叫 Bean）存起来，
 * Controller 需要时自动"注入"给它 —— 这就是依赖注入（DI），
 * 你全程不需要写 new TaskServiceImpl()。
 *
 * @Transactional 事务：保证一组数据库操作"要么全部成功，要么全部回滚"。
 * 比如"转账"必须先扣 A 的钱再加 B 的钱，中间失败绝不能只执行一半。
 * 加在方法上即可，Spring 自动在方法前后开启/提交事务，异常时回滚。
 * ============================================================================
 */
@Service
public class TaskServiceImpl implements TaskService {

    private static final Logger log = LoggerFactory.getLogger(TaskServiceImpl.class);

    /**
     * 依赖注入（构造器注入，官方推荐写法）：
     * Spring 启动时发现 TaskServiceImpl 需要一个 TaskMapper，
     * 就从容器里找到 MyBatis 生成的 TaskMapper 代理对象，自动塞进来。
     * final 保证注入后不会被意外替换。
     */
    private final TaskMapper taskMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    /** 统计缓存的 Redis key 前缀：cache:task-stats:{userId} */
    private static final String STATS_CACHE_PREFIX = "cache:task-stats:";

    /** 统计缓存有效期：短 TTL 兜底数据一致性（就算忘了删缓存，最多脏 60 秒） */
    private static final Duration STATS_CACHE_TTL = Duration.ofSeconds(60);

    public TaskServiceImpl(TaskMapper taskMapper, StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.taskMapper = taskMapper;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * 分页 + 条件查询。
     * LambdaQueryWrapper 是 MyBatis-Plus 的"条件构造器"：
     * 用链式调用拼查询条件，等价于前端写 { status: 1, title: { like: 'xx' } }。
     * Lambda 版本用的是 Task::getStatus 方法引用，字段改名时编译器会报错，
     * 比写字符串 "status" 安全 —— 这叫"类型安全"。
     */
    @Override
    public Page<Task> pageQuery(long pageNum, long pageSize, Integer status, String keyword) {
        LambdaQueryWrapper<Task> wrapper = new LambdaQueryWrapper<>();
        // 数据归属过滤：只能看到自己名下的任务。这是每个查询条件的第一条，雷打不动
        wrapper.eq(Task::getUserId, UserContext.getUserId())
               // 条件拼接：eq = equals（status 传了才加这个条件）
               .eq(status != null, Task::getStatus, status)
               // like = SQL 的 LIKE '%关键字%'，用于搜索框模糊匹配
               .like(StringUtils.hasText(keyword), Task::getTitle, keyword)
               // 排序：优先级高的、创建时间新的排前面
               .orderByDesc(Task::getPriority)
               .orderByDesc(Task::getCreateTime);

        // Page 对象一进一出：传入页码页大小，返回的 Page 里带 total（总数）和 records（当前页数据）
        // 前端做分页组件就靠 total 计算总页数
        return taskMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    /**
     * "查不到就抛异常"是 Service 层的常见模式：
     * 把"不存在"这种判断收敛在一处，Controller 拿到的永远是可靠数据。
     *
     * 同时这里还承担"越权检查"：任务存在但不属于当前用户时，
     * 同样拒绝（403）。安全设计的细节：对"别人的资源"和"不存在的资源"
     * 严格区分返回码 —— 但更保守的做法是统一返回 404，
     * 避免暴露"这个 id 存在但不属于你"的信息。本项目为了教学演示区分了两者。
     */
    @Override
    public Task getByIdOrThrow(Long id) {
        Task task = taskMapper.selectById(id);
        if (task == null) {
            // 抛出业务异常，全局异常处理器会接住并转成 {code:1001, message:"任务不存在"}
            throw new BizException(ResultCode.TASK_NOT_FOUND);
        }
        // 越权检查（IDOR 防护）：资源的主人必须是当前登录用户
        if (!task.getUserId().equals(UserContext.getUserId())) {
            throw new BizException(ResultCode.FORBIDDEN);
        }
        return task;
    }

    @Override
    @Transactional  // 涉及写操作的方法养成加事务的习惯
    public Task create(TaskRequest request) {
        // DTO → Entity 的转换在这一层完成（Controller 不该碰 Entity）
        Task task = new Task();
        // 归属当前登录用户 —— userId 来自 UserContext（拦截器验签后放入），
        // 绝不能让前端传 userId（否则谁都能把任务挂到别人名下）
        task.setUserId(UserContext.getUserId());
        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        // 前端没传就补默认值 —— 业务默认值是 Service 的职责
        task.setStatus(request.getStatus() != null ? request.getStatus() : Task.STATUS_TODO);
        task.setPriority(request.getPriority() != null ? request.getPriority() : 1);
        task.setCreateTime(LocalDateTime.now());
        task.setUpdateTime(LocalDateTime.now());

        taskMapper.insert(task);
        // insert 后 MP 会把数据库生成的自增 id 回填到 task 对象里（这就是"主键回填"）
        log.info("创建任务成功: id={}, title={}", task.getId(), task.getTitle());
        evictStatsCache();  // 数据变了，统计缓存作废
        return task;
    }

    @Override
    @Transactional
    public Task update(Long id, TaskRequest request) {
        // 先确认存在（顺便拿到旧数据），不存在直接抛异常
        Task task = getByIdOrThrow(id);

        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        if (request.getStatus() != null) {
            task.setStatus(request.getStatus());
        }
        if (request.getPriority() != null) {
            task.setPriority(request.getPriority());
        }
        task.setUpdateTime(LocalDateTime.now());

        taskMapper.updateById(task);
        log.info("更新任务成功: id={}", id);
        evictStatsCache();
        return task;
    }

    @Override
    @Transactional
    public void delete(Long id) {
        getByIdOrThrow(id);  // 删除不存在的资源应该报 404 语义的错误，而不是静默成功
        taskMapper.deleteById(id);
        log.info("删除任务成功: id={}", id);
        evictStatsCache();
    }

    /**
     * 统计查询 —— Redis 缓存的教科书式用法：Cache-Aside（旁路缓存）模式
     *
     * 读路径（本方法）：
     *   1. 先查缓存，命中直接返回（不碰数据库，快）
     *   2. 未命中 → 查数据库 → 把结果写回缓存（带 TTL）→ 返回
     * 写路径（create/update/delete）：
     *   更新数据库后【删除】缓存（而不是更新缓存）—— 见 evictStatsCache
     *
     * 为什么是"删缓存"而不是"改缓存"？
     *   并发场景下两个请求同时"改缓存"可能写入乱序的旧值；
     *   而"删除"是幂等的，下次读时自然回填最新值。记住口诀：缓存是删出来的，不是改出来的。
     *
     * 动手实验：连续调用两次本接口，观察控制台 —— 第一次有 SQL 日志，第二次没有（走的缓存）。
     * 也可以用 redis-cli 执行 KEYS * 和 GET cache:task-stats:1 亲眼看缓存内容。
     */
    @Override
    public Map<String, Long> statsByStatus() {
        Long userId = UserContext.getUserId();
        String cacheKey = STATS_CACHE_PREFIX + userId;

        // 第一步：查缓存
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            try {
                log.info("统计命中缓存: userId={}", userId);
                return objectMapper.readValue(cached, new TypeReference<>() {});
            } catch (Exception e) {
                // 缓存内容损坏（比如手动改过）→ 当作未命中，走数据库兜底。
                // 缓存永远是"加速器"而非"数据源"，任何缓存异常都不该影响业务正确性
                log.warn("统计缓存解析失败，回源数据库: {}", e.getMessage());
            }
        }

        // 第二步：缓存未命中，回源数据库（手写 SQL 同样只统计当前用户的数据）
        List<Map<String, Object>> rows = taskMapper.countGroupByStatus(userId);
        // 把数据库返回的 [{status:0, count:2}, ...] 转成 {todo:2, doing:1, done:2}
        // 给前端一个语义化的 key，前端不用记魔法数字 —— 这就是"接口设计为使用方着想"
        Map<Integer, Long> byStatus = rows.stream().collect(Collectors.toMap(
                row -> ((Number) getIgnoreCase(row, "status")).intValue(),
                row -> ((Number) getIgnoreCase(row, "count")).longValue()
        ));
        Map<String, Long> stats = Map.of(
                "todo", byStatus.getOrDefault(Task.STATUS_TODO, 0L),
                "doing", byStatus.getOrDefault(Task.STATUS_DOING, 0L),
                "done", byStatus.getOrDefault(Task.STATUS_DONE, 0L)
        );

        // 第三步：写回缓存（带 TTL），下次查询直接命中
        try {
            redisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(stats), STATS_CACHE_TTL);
        } catch (Exception e) {
            // 写缓存失败只记日志不抛异常 —— 缓存挂了，业务照常（降级思维）
            log.warn("统计缓存写入失败: {}", e.getMessage());
        }
        return stats;
    }

    /**
     * 删除当前用户的统计缓存。
     * 调用时机：任何改变任务数据的操作之后（create/update/delete）。
     * 注意在事务方法里删缓存的时序问题（先删缓存后提交事务，极端并发下可能回填旧值），
     * 生产级方案是"延迟双删"或用 binlog 订阅（Canal）—— 学习阶段知道有这个坑即可。
     */
    private void evictStatsCache() {
        redisTemplate.delete(STATS_CACHE_PREFIX + UserContext.getUserId());
    }

    /**
     * 大小写不敏感地取 Map 值 —— 踩坑实录：
     * 不同数据库返回的列名大小写不一样（H2/Oracle 默认大写 STATUS，MySQL 默认小写 status），
     * 直接 row.get("status") 在 H2 下会拿到 null 导致 NPE。
     * 防御性写法：遍历 key 忽略大小写匹配，换数据库也不会炸。
     */
    private Object getIgnoreCase(Map<String, Object> row, String key) {
        return row.entrySet().stream()
                .filter(e -> e.getKey().equalsIgnoreCase(key))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }
}
