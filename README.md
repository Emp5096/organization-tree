# 银行组织树报表与级联接口 Demo

这是一个可运行的 Spring Boot + MyBatis 示例，集中演示银行组织关系在报表查询和前端级联接口中的几种常用实现：

- 全量查询组织表，在 Java 中构建 `parent -> children` 索引并递归找后代，再回数据库聚合业务数据
- MySQL 8 `WITH RECURSIVE`：在 SQL 中同时计算所选子树、用户授权子树，并与业务表聚合
- Oracle `START WITH ... CONNECT BY NOCYCLE` 层次查询
- 闭包表 `ancestor -> descendant + depth` 查询
- 全量组织查询 + Hutool `TreeUtil` + Caffeine 本地缓存 + 用户权限剪枝
- 逐级懒加载：按 `parent_code` 查询直接子节点
- 全量扁平缓存：预先构造 `parent -> children Map`，逐级返回时不再访问组织表

## 1. 最重要的建模原则

银行机构不一定严格遵循“总行 → 一级分行 → 二级分行 → 支行 → 网点”的行政区域层级。特殊机构、直属机构、跨地区管理和越级管理都可能存在，因此：

- `parent_code` 表示真实管理归属，是查询组织子树的依据。
- `org_type`、地区和展示层级只是属性，不能用 `CASE WHEN` 猜管理关系。
- `level/depth` 可以用于展示或校验，但不应代替父子边。机构移动以后，冗余层级需要同步更新。
- 本 Demo 中的 `BJ-XREG` 是“异地直属特殊机构”，地区语义特殊，但它的管理上级就是 `BJ`，递归算法无需增加特判。

示例组织关系：

```text
CCB 示例银行总行
├─ BJ 北京分行                    用户 1001：BJ 及全部后代
│  ├─ BJ-CY 朝阳支行
│  │  └─ BJ-CY-001 朝阳支行营业室
│  └─ BJ-XREG 异地直属特殊机构    不按地区猜归属，只认 parent_code
└─ GD 广东分行                    用户 1002：仅 GD 自身
   └─ SZ 深圳分行
```

## 2. 数据表

核心表共五张：

| 表 | 作用 |
| --- | --- |
| `bank_org` | 邻接表，一行一个机构，`parent_code` 保存直接上级 |
| `business_record` | 业务事实表，保存机构、业务日期、指标和金额 |
| `app_user` | Demo 用户；用户所在银行由登录态决定 |
| `user_org_permission` | 数据权限根，支持 `SELF` 和 `SELF_AND_CHILDREN` |
| `bank_org_closure` | 可选闭包表，保存所有祖先—后代组合及距离 `depth` |

闭包表不仅保存真正的上下级路径，还必须保存每个机构到自身的记录。例如：

| ancestor_code | descendant_code | depth |
| --- | --- | ---: |
| `BJ` | `BJ` | 0 |
| `BJ` | `BJ-CY` | 1 |
| `BJ` | `BJ-CY-001` | 2 |
| `BJ-CY` | `BJ-CY` | 0 |
| `BJ-CY` | `BJ-CY-001` | 1 |

这样查 `BJ` 及所有下属只需：

```sql
SELECT descendant_code
FROM bank_org_closure
WHERE bank_id = 1
  AND ancestor_code = 'BJ';
```

建表、闭包表重建与环检测脚本位于：

- `src/main/resources/db/mysql/schema.sql`
- `src/main/resources/db/mysql/rebuild-closure.sql`
- `src/main/resources/db/mysql/detect-cycle.sql`
- `src/main/resources/db/oracle/schema.sql`
- `src/main/resources/db/oracle/rebuild-closure.sql`

## 3. 权限边界

请求只携带 Demo 登录凭证 `X-User-Id`，不接受前端传来的 `bankId` 或“有权限机构列表”。过滤器根据用户 ID 查询服务端用户，认证成功后将 `LoginUser(userId, bankId)` 放入 Spring Security 的 `SecurityContextHolder`。Service 再从安全上下文取当前用户，将 `userId`、`bankId` 和查询条件作为 MyBatis 参数传入。

权限范围有两种：

- `SELF`：只能看授权机构自身，不能看它的子机构。
- `SELF_AND_CHILDREN`：可以看授权机构和所有后代。

最终报表范围始终是：

```text
所选机构及其后代 ∩ 当前用户授权机构范围
```

MySQL、Oracle 和闭包表 SQL 都在数据库内完成这个交集；Java 方案先在内存中求交集，再把机构编码集合传给聚合 SQL。闭包表权限查询使用 `EXISTS`，避免一个业务机构同时命中多个权限根时被重复聚合。

> `X-User-Id` 只为方便运行 Demo，不是生产认证方案。生产项目应由认证过滤器验证 JWT/Session，并只把验证后的服务端身份写入 `SecurityContextHolder`；不要信任前端自报的 userId、bankId 或机构权限。

## 4. 运行

环境要求：JDK 17+、Maven 3.9+。

默认 profile 使用 H2 内存库的 MySQL 兼容模式，启动时自动创建表并导入示例数据：

```powershell
mvn spring-boot:run
```

运行全部测试：

```powershell
mvn test
```

示例用户：

| X-User-Id | 权限 |
| --- | --- |
| `1001` | `BJ`，`SELF_AND_CHILDREN` |
| `1002` | `GD`，`SELF` |
| `1003` | `CCB`，`SELF_AND_CHILDREN` |
| `1004` | `BJ-CY`，`SELF` |

日期使用半开区间 `[startDate, endDateExclusive)`。例如 2026 年全年为 `2026-01-01` 到 `2027-01-01`，这样不会受时间精度和月末天数影响。

## 5. 报表接口

接口：

```text
GET /api/reports/aggregate
```

参数：

| 参数 | 含义 |
| --- | --- |
| `strategy` | `JAVA_RECURSIVE`、`MYSQL_RECURSIVE`、`ORACLE_CONNECT_BY`、`CLOSURE_TABLE` |
| `orgCode` | 用户在前端选中的机构 |
| `startDate` | 开始日期，包含 |
| `endDateExclusive` | 结束日期，不包含 |
| `metricType` | 可选指标过滤，例如 `DEPOSIT` |

PowerShell 调用示例：

```powershell
curl.exe -H "X-User-Id: 1001" "http://localhost:8080/api/reports/aggregate?strategy=JAVA_RECURSIVE&orgCode=BJ&startDate=2026-01-01&endDateExclusive=2027-01-01"

curl.exe -H "X-User-Id: 1001" "http://localhost:8080/api/reports/aggregate?strategy=MYSQL_RECURSIVE&orgCode=BJ&startDate=2026-01-01&endDateExclusive=2027-01-01"

curl.exe -H "X-User-Id: 1001" "http://localhost:8080/api/reports/aggregate?strategy=CLOSURE_TABLE&orgCode=BJ&startDate=2026-01-01&endDateExclusive=2027-01-01"
```

三种策略在 Demo 数据下都返回：

```json
[
  {"metricType":"DEPOSIT","businessCount":4,"totalAmount":6400.00},
  {"metricType":"LOAN","businessCount":1,"totalAmount":500.00}
]
```

### 5.1 全量查询 + Java 递归

`ReportService.aggregateByJava` 的执行过程：

1. 一次查询当前银行全部有效机构。
2. `OrgFlatIndex` 构造 `orgCode -> BankOrg` 和 `parentCode -> children` 两个 Map。
3. DFS 找出用户所选机构的全部后代；DFS 用当前路径集合检查环，并能指出例如 `A -> B -> C -> A` 的具体路径。
4. 用相同索引展开用户的权限根，计算范围交集。
5. 把交集机构编码交给业务聚合 SQL，数据库完成日期过滤、指标过滤和 `GROUP BY`。

适合机构数量不多、变更不频繁的 B 端系统。它容易理解，也方便复用到树接口；机构数量非常大时，超长 `IN (...)`、网络参数和 SQL 解析成本会成为边界。

### 5.2 MySQL 8 递归 CTE

`BusinessReportMapper.xml` 中的 `aggregateByMySqlRecursive` 定义两个递归 CTE：

- `selected_scope`：所选机构及全部后代。
- `authorized_scope`：当前用户权限根；`SELF` 停在自身，`SELF_AND_CHILDREN` 继续递归。

然后同时 JOIN 业务事实表取交集并聚合。组织表通常很小，递归本身往往不是瓶颈；真正应该通过执行计划关注的是业务表日期与机构过滤是否命中索引。

SQL 使用 `UNION` 去重作为脏数据兜底，但这不是写入校验的替代品。新增或移动机构时仍必须拒绝“新父节点位于当前节点后代集合中”的操作。

### 5.3 Oracle 层次查询

`aggregateByOracleConnectBy` 使用：

```sql
START WITH ...
CONNECT BY NOCYCLE
       PRIOR org_code = parent_code
```

`NOCYCLE` 能阻止查询因坏数据无限展开；需要定位问题时，可以额外查询 `CONNECT_BY_ISCYCLE` 和 `SYS_CONNECT_BY_PATH` 输出闭环节点及完整路径。MySQL 没有完全相同的关键字，本项目的 `detect-cycle.sql` 用递归 CTE + JSON 访问路径输出重复节点和路径。

### 5.4 闭包表

闭包表把递归结果提前物化，读查询简单且稳定，特别适合读多写少、层级权限查询频繁的系统。代价是机构新增、移动、停用时必须可靠维护路径；组织移动的更新量与祖先数和后代数有关。

本 Demo 提供全量重建脚本。生产中可以选择：

- 在受控组织变更事务中增量维护闭包表；
- 离线重建到带版本的新表，校验后原子切换版本；
- 组织很小且请求不高时干脆不用闭包表，直接递归 CTE。

## 6. 级联接口

### 6.1 全量树：TreeUtil + 本地缓存

接口：

```powershell
curl.exe -H "X-User-Id: 1001" "http://localhost:8080/api/orgs/tree"
```

`OrgCacheStore.canonicalTree` 首次查询一个银行的全部机构，使用 Hutool：

```java
TreeUtil.build(organizations, virtualRoot, config, converter)
```

构建完整树，并按 `bankId` 放入 Caffeine 缓存。返回用户数据前，代码先 `cloneTree()`，再按权限剪枝；不能直接剪缓存中的 `Tree`，因为它是所有请求共享的可变对象。为了让用户从总行导航到授权节点，剪枝会保留授权节点的必要祖先，但不会因此授予祖先机构的数据权限。

适用条件：单体 B 端、机构总量不大、机构变更不频繁、前端确实需要一次拿到完整可见树。多实例部署后，每个实例都有自己的本地缓存；组织变更需要广播失效事件，或者改用 Redis/版本号方案。

### 6.2 逐级懒加载 + 数据库索引

首次不传 `parentCode`，返回用户的权限根；展开节点时传该节点编码：

```powershell
curl.exe -H "X-User-Id: 1001" "http://localhost:8080/api/orgs/lazy/database"
curl.exe -H "X-User-Id: 1001" "http://localhost:8080/api/orgs/lazy/database?parentCode=BJ"
```

数据库只查询直接子节点：

```sql
SELECT ...
FROM bank_org
WHERE bank_id = ?
  AND parent_code = ?
  AND status = 1
ORDER BY sort_no, org_code;
```

对应索引：

```sql
CREATE INDEX idx_org_parent
ON bank_org (bank_id, parent_code, status, sort_no);
```

它适合组织很多而用户每次只展开少量节点的场景。代价是每次展开都有一次数据库访问；`hasChildren` 的计算在 Demo 中复用了全量扁平缓存，生产上也可改为 `EXISTS` 或维护 `child_count`。

### 6.3 全量扁平缓存 + parent → children Map

接口形式与数据库懒加载相同：

```powershell
curl.exe -H "X-User-Id: 1001" "http://localhost:8080/api/orgs/lazy/cache"
curl.exe -H "X-User-Id: 1001" "http://localhost:8080/api/orgs/lazy/cache?parentCode=BJ"
```

第一次访问按银行全量加载组织并构造：

```text
byCode:             orgCode -> BankOrg
childrenByParent:   parentCode -> List<BankOrg>
```

后续展开节点只是一次 Map 查找和权限过滤，不访问组织表。它比缓存完整 Hutool 树更适合“前端逐级返回”的协议，也避免每次 Java 递归扫描全量 List。

## 7. 索引为什么这样建

组织递归的邻接查找依赖：

```text
bank_org(bank_id, parent_code, status, sort_no)
```

业务事实表提供两个候选联合索引：

```text
(bank_id, org_code, business_date, metric_type)
(bank_id, business_date, org_code)
```

前者更适合“机构集合较小 + 时间范围”查询，后者可供“大范围时间窗口优先”方案比较。最终选择不能只靠经验，应拿真实数据分布和 SQL 使用 MySQL `EXPLAIN ANALYZE` 或 Oracle `DBMS_XPLAN.DISPLAY_CURSOR` 验证。索引能减少扫描，但 `SUM(amount)` 通常仍需访问数据；若原始业务表很大且月报反复查询，应再建立按月、机构、指标汇总的事实表，而不是让每次导出扫描全量明细。

闭包表主键 `(bank_id, ancestor_code, descendant_code)` 服务“从祖先找全部后代”；反向索引 `(bank_id, descendant_code, ancestor_code)` 服务“从机构找全部祖先”和权限判断。

## 8. 切换真实数据库

MySQL 8：

1. 创建数据库并执行 `db/mysql/schema.sql`、`db/demo-data.sql`。
2. 通过 `MYSQL_USERNAME`、`MYSQL_PASSWORD` 配置连接凭据，或按实际环境修改 `application-mysql.yml`。
3. 启动：

```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

Oracle：

1. 创建用户并执行 `db/oracle/schema.sql`、`db/demo-data.sql`。
2. 通过 `ORACLE_USERNAME`、`ORACLE_PASSWORD` 配置连接凭据，或按实际环境修改 `application-oracle.yml`。
3. 启动：

```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=oracle
```

4. 将报表策略改为 `ORACLE_CONNECT_BY`。

默认自动化测试实际执行了 H2、Java 递归、MySQL 兼容递归和闭包表查询；Oracle SQL 已单独提供，但需要连接真实 Oracle 实例才能做执行计划和方言级验证。

## 9. 代码入口

- 报表策略编排：`ReportService.java`
- Java 扁平索引、DFS 与环路径：`OrgFlatIndex.java`
- MySQL/Oracle/闭包表 SQL：`BusinessReportMapper.xml`
- TreeUtil 和本地缓存：`OrgCacheStore.java`
- 权限树剪枝：`TreeUtilOrgService.java`
- 两种逐级懒加载：`LazyOrgService.java`
- Security 过滤器：`DemoHeaderAuthenticationFilter.java`
- 集成测试：`OrgTreeDemoIntegrationTest.java`
