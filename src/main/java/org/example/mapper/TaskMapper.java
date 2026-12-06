package org.example.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.entity.Task;

import java.util.List;
import java.util.Map;

/**
 * ============================================================================
 * Mapper（数据访问层 / DAO）—— 只会和数据库打交道的"仓库管理员"
 * ----------------------------------------------------------------------------
 * 神奇之处：这是一个接口，没有任何实现代码，却能操作数据库！
 *
 * 原理：MyBatis 在启动时用"动态代理"自动生成了实现类，
 * 根据方法名/注解拼出 SQL 去执行。前端类比：像 Prisma Client，
 * 你只声明"我要什么"，SQL 由框架帮你写。
 *
 * BaseMapper<Task> 已经内置了全套单表 CRUD，直接可用：
 *   insert(task)            插入
 *   selectById(id)          按主键查
 *   updateById(task)        按主键更新
 *   deleteById(id)          按主键删除
 *   selectPage(page, 条件)  分页查询
 *   selectList(条件)        列表查询
 * 也就是说：单表操作一行 SQL 都不用写，这就是 MyBatis-Plus 的价值。
 * ============================================================================
 */
@Mapper
public interface TaskMapper extends BaseMapper<Task> {

    /**
     * 自定义 SQL：按状态分组统计任务数量。
     *
     * 什么时候需要手写 SQL？—— MyBatis-Plus 覆盖不了的场景：
     * 多表关联、分组聚合、复杂子查询等。此时可以用 @Select 注解直接写，
     * 也可以在 resources/mapper/ 下建 XML 文件写（SQL 复杂时推荐 XML）。
     *
     * 返回 List<Map>：每组一行，Map 的 key 是列名（status、count），
     * 聚合结果没有对应的实体类，用 Map 承接最简单。
     *
     * @Param("userId")：把 Java 参数绑定到 SQL 的 #{userId} 占位符。
     * 手写 SQL 时千万别忘了数据归属过滤（WHERE user_id = ...）——
     * 自定义 SQL 不受 Service 层 Wrapper 的保护，越权漏洞常在这里出现。
     */
    @Select("SELECT status, COUNT(*) AS count FROM task WHERE user_id = #{userId} GROUP BY status")
    List<Map<String, Object>> countGroupByStatus(@Param("userId") Long userId);
}
