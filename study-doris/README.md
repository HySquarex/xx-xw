# Doris：Spring Boot + MyBatis-Plus + 两种 JDBC 协议

在同一套 Controller / Service / Mapper 下，通过 Maven profile 选择 MySQL JDBC 或 Arrow Flight SQL JDBC。包含驱动信息、参数绑定探针、BaseMapper 查询、条件查询、金额聚合及完整读取耗时对比。

这是独立版本的子模块：根 `pom.xml` 只增加聚合入口，子模块使用自己的 Spring Boot parent，不继承根项目的 Boot 3 / MyBatis 版本管理。应用仅提供查询 API；建库、建表、写入示例数据通过 SQL 手动执行，启动不会写库。

## 版本

截至 **2026-11-06**，从 Maven Central 元数据核对并固定的最新稳定版：

| 组件 | 版本 |
| --- | --- |
| Java 编译目标 | 21 |
| Spring Boot | 4.1.2（不使用 4.2 RC 版本） |
| MyBatis-Plus Boot 4 starter | 3.5.18 |
| MySQL Connector/J | 26.10.0 |
| Arrow Flight SQL JDBC driver | 19.0.0 |

Flight 使用官方完整驱动包 `org.apache.arrow:flight-sql-jdbc-driver`，不额外引入 ADBC。完整驱动对内部依赖做了重定位，减少与应用依赖的冲突。MyBatis / MyBatis-Spring 由 MyBatis-Plus starter 配套引入。

## 1. 准备 Doris 4.1

先通过原有 MySQL 客户端查看完整版本和构建信息：

```sql
SELECT VERSION();
SHOW FRONTENDS;
```

**Flight 参数绑定要求安装包包含 [Doris PR #68768](https://github.com/apache/doris/pull/68768)**，该修复于 2026-10-09 合入 `branch-4.1`。仅知道“4.1”不能确认安装包包含修复。本例保留 `#{...}` / `?` 绑定，不把参数拼进 SQL。先运行 `/doris/echo`；失败时核对补丁或升级构建。

FE 开启两个独立协议端口，例如：

```properties
# fe.conf
query_port=9030
arrow_flight_sql_port=8070
```

BE 同样开启 Flight：

```properties
# be.conf
arrow_flight_sql_port=8050
```

修改后按 Doris 要求重启。Java 客户端需要能访问 FE 的 Flight 端口及查询返回的 BE Flight 地址；跨网络部署按官方文档配置 `public_host` / Flight 代理。只有 FE 9030 可达不足以支持 Flight。

用具备相应权限的账户手动执行：

```bash
cd /Users/hyy/personal/code/study_group/study-doris
mysql -h 你的FE地址 -P 9030 -u root -p < sql/01-init.sql
```

SQL 创建专用库表 `doris_demo.demo_order`，写入 ID 为 1、2、3 的三条订单，金额合计 **649.75**。表采用 UNIQUE KEY；重跑脚本会覆盖这些 ID 对应的数据。`replication_num=1` 适合单 BE 学习环境，按实际集群调整。

需要性能对比数据时，再手动执行：

```bash
mysql -h 你的FE地址 -P 9030 -u root -p < sql/02-benchmark-data.sql
```

生成 100000 行，ID 范围 `[10000, 110000)`。重跑覆盖相同 ID。预期行数 **100000**、`idSum` **5999950000**、`amountSum` **499950000.00**。应用默认使用固定示例库名；更换库名时同步修改实体 `@TableName`、Mapper SQL、Service SQL 和初始化脚本。

## 2. 通过 Maven profile 启动

在子模块目录执行，Java 21 及以上：

```bash
export DORIS_HOST=你的FE地址
export DORIS_USERNAME=你的用户名
export DORIS_PASSWORD='你的密码'
```

MySQL JDBC，默认 HTTP 端口 8088：

```bash
mvn -Pjdbc clean package
java -jar target/study-doris-jdbc.jar
```

Flight SQL JDBC，可另开终端用 8089：

```bash
mvn -Pflight clean package
SERVER_PORT=8089 java --add-opens=java.base/java.nio=ALL-UNNAMED \
  -jar target/study-doris-flight.jar
```

也可以直接运行，Flight 的 JVM 参数已配置在 Maven 插件中：

```bash
mvn -Pjdbc spring-boot:run
# 或者
SERVER_PORT=8089 mvn -Pflight spring-boot:run
```

每次只选择一个 Maven profile。`jdbc` 默认启用；`-Pflight` 会停用默认的 `jdbc` profile。构建产物只包含所选驱动及配置，Maven 将选择写入 `application.yml`，无须手动选择 Spring profile。切换时使用 `clean`，避免输出目录残留。通过 `java -jar` 启动 Flight 时必须显式传入上述 JVM 参数。

在根目录也可构建：

```bash
mvn -pl study-doris -Pflight clean package
```

| 环境变量 | 默认值 / 含义 |
| --- | --- |
| `DORIS_HOST` | `127.0.0.1`，FE 地址 |
| `DORIS_QUERY_PORT` | `9030`，MySQL 协议端口 |
| `DORIS_FLIGHT_PORT` | `8070`，FE Flight 端口 |
| `DORIS_USERNAME` / `DORIS_PASSWORD` | `root` / 空密码，连接凭据 |
| `DORIS_JDBC_URL` | 覆盖完整 MySQL JDBC URL |
| `DORIS_FLIGHT_URL` | 覆盖完整 Flight JDBC URL |
| `SERVER_PORT` | `8088`，HTTP 服务端口 |
| `SERVER_ADDRESS` | `127.0.0.1`，默认仅本机访问 |
| `DORIS_SQL_LOG_LEVEL` | `INFO`；设为 `DEBUG` 查看 MyBatis SQL / 绑定参数 |

默认 URL 对应未开启 TLS 的学习环境。连接启用 TLS 的服务时，通过完整 URL 配置证书和加密参数，不要关闭证书校验。凭据放在环境变量中，不写入 URL 或版本库。Flight SQL 全部采用库表全名，不依赖 URL 中的数据库路径。

MySQL URL 使用 `useServerPrepStmts=false&defaultFetchSize=-2147483648`。`-2147483648` 即 `Integer.MIN_VALUE`，配合默认的只读、仅向前 ResultSet，启用 Connector/J 逐行流式读取，避免驱动默认把整个结果缓存在堆内存中。不要将它设为 MyBatis 的全局 fetch size，Flight 不使用这一特殊值。Doris 没有实现 MySQL 的 `COM_STMT_FETCH` 服务端游标分批读取，因此这里不使用 `useCursorFetch`。Flight 使用驱动自身的 Arrow 批次机制。

## 3. 执行查询

将端口换成 8089，可使用完全相同的请求验证 Flight：

```bash
# 实际驱动名称、版本和 Doris 版本（此处开始连接数据库）
curl -sS 'http://127.0.0.1:8088/doris/info'

# #{value} -> ? -> setLong，预期 42；优先检查这一项
curl -sS 'http://127.0.0.1:8088/doris/echo?value=42'

# BaseMapper.selectById，覆盖 Long / String / BigDecimal 映射
curl -sS 'http://127.0.0.1:8088/doris/orders/1'

# BaseMapper.selectList + QueryWrapper：主键左闭右开，最多返回 100 条
curl -sS 'http://127.0.0.1:8088/doris/orders?fromId=1&toId=4'

# @Select 参数化聚合，预期 649.75
curl -sS 'http://127.0.0.1:8088/doris/orders/amount?fromId=1&toId=4'
```

不存在的主键返回 404；`fromId >= toId` 返回 400。列表固定最多 100 条是为了让演示响应和完整 HTTP 日志保持可读，完整结果消费使用下节的扫描接口。所有 HTTP 入参和响应由统一 Filter 记录，扫描业务额外记录开始、行数和耗时。

## 4. 对比读取性能

先执行可选造数 SQL。`reader` 选择 Java 读取方式，**Maven profile 选择通信协议**，两者相互独立：

| Maven profile | reader | 实际链路 |
| --- | --- | --- |
| `jdbc` | `JDBC` | 原生 JDBC + MySQL 协议 |
| `jdbc` | `MYBATIS` | MyBatis-Plus + MySQL 协议 |
| `flight` | `JDBC` | 原生 JDBC + Flight SQL 协议 |
| `flight` | `MYBATIS` | MyBatis-Plus + Flight SQL 协议 |

```bash
# MySQL JDBC：原生读取 / MyBatis-Plus 映射
curl -sS 'http://127.0.0.1:8088/doris/benchmark?reader=JDBC&fromId=10000&toId=110000'
curl -sS 'http://127.0.0.1:8088/doris/benchmark?reader=MYBATIS&fromId=10000&toId=110000'

# Flight JDBC：原生读取 / MyBatis-Plus 映射
curl -sS 'http://127.0.0.1:8089/doris/benchmark?reader=JDBC&fromId=10000&toId=110000'
curl -sS 'http://127.0.0.1:8089/doris/benchmark?reader=MYBATIS&fromId=10000&toId=110000'
```

两条读取路径都选择同样的四列、绑定相同范围、构造 `DemoOrder`、消费每个字段并增量汇总。MyBatis 使用 `BaseMapper.selectList(wrapper, ResultHandler)`，不将完整结果存成 `List`；关闭了一级会话跨语句缓存与二级缓存。HTTP 只返回摘要：

```json
{
  "protocol": "flight",
  "reader": "MYBATIS",
  "fromId": 10000,
  "toId": 110000,
  "rows": 100000,
  "idSum": 5999950000,
  "amountSum": 499950000.00,
  "textChecksum": 0,
  "elapsedMs": 0.0
}
```

上面 `textChecksum` 和 `elapsedMs` 是格式占位值，须以实际返回为准。比较时先确认四组 `rows`、`idSum`、`amountSum`、`textChecksum` 一致；这些摘要只能快速发现常见差异，不构成逐行相等证明。

每组先预热 2 次，再串行测量至少 5 次比较中位数，保持相同 JDK、客户端、集群负载、数据范围和 SQL 日志级别。MyBatis 路径跨端口比较协议收益，同端口两种 reader 对比映射路径开销。耗时从获取连接前开始，覆盖 SQL、服务端处理、传输、解码、实体映射和汇总，不包含 HTTP JSON 序列化；**不是纯网络吞吐或独立 SQL 执行时间**。首次查询还包含连接建立、认证和类加载。

## 兼容范围与边界

- 本例验证目标是参数化读取，不将 Flight 视为 MySQL 驱动的完整替代。不演示 Flight 参数化 INSERT / UPDATE / DELETE、批量写入、自增主键、事务或分页插件；这些能力需针对安装包另行验证。示例数据写入通过 MySQL 客户端手动执行。
- 当前示例使用简单标量类型和直接列比较。`SELECT ?` 使用显式 `CAST`；更复杂 SQL 的参数类型推断不在本示例保证范围内。
- 升级客户端不会自动修复 Doris 服务端的参数绑定缺失；`parameter ordinal ... out of range` / `UNIMPLEMENTED` 优先检查服务端补丁和参数元数据。
- `module java.base does not opens java.nio`：补齐 Flight JVM 参数；BE 地址超时：检查客户端到 BE 的路由及 `public_host`。
- Connector/J 26.10.0 官方支持说明面向 MySQL 8.4+；Doris 的 MySQL 协议兼容性需要真实连接验证，不能从驱动的新版本号推定。
- 当前 Doris 4.x 官方文档仍将 Flight 能力标为实验性。项目可启动、构建成功与已通过真实 Doris 联调是不同验证结果，见下节。

## 本次验证

2026-11-06 完成以下本地检查：

- `jdbc`、`flight` 各执行 5 项临时测试，合计 10 次执行，全部通过。覆盖非法范围、主键不存在、JDBC / MyBatis 全字段消费结果一致、读取异常时资源关闭，以及 MockMvc 参数绑定、中文 JSON 和响应日志。这些测试使用模拟数据源 / Mapper，不连接 Doris。按本仓库约定，测试源码和测试专用依赖已删除。
- 删除临时测试后，两种 profile 的 `mvn clean package` 均成功。构建使用 JDK 25.0.4，编译目标为 Java 21；根项目 `mvn -o -pl study-doris -Pjdbc validate` 能识别该模块。
- 检查两个最终 JAR：协议选择已写入 `application.yml`，仅包含对应协议配置和驱动；`jdbc` 包不包含 Flight 驱动，`flight` 包不包含 MySQL 驱动。
- 使用实际 Connector/J 26.10.0 验证 URL 属性能解析为 `defaultFetchSize=Integer.MIN_VALUE`、`useServerPrepStmts=false`、`useCursorFetch=false`。此检查不建立数据库连接。
- 两个最终 JAR 都在 JDK 21.0.7 下启动成功，Flight 带上述 `--add-opens` 参数。分别验证非法范围 400、非法 reader 400、未知路由 404 和 OPTIONS 200；最终响应正文正确返回并完整记入日志，同一次请求无重复日志。检查结束后已停止应用。

**没有连接真实 Doris**，因此未验证建表 / 造数 SQL 的实际执行、驱动握手、服务端参数绑定、查询结果及吞吐表现。请在自己的 Doris 上依次执行初始化 SQL、`/doris/info`、`/doris/echo` 和查询示例，再运行性能对比。尤其需要确认 Doris 4.1 安装包包含上述参数绑定补丁，不能将本地构建和启动成功视为完成集群联调。

## 官方参考

- [MyBatis-Plus 安装及 Boot 4 starter](https://baomidou.com/getting-started/install/)
- [Arrow Flight SQL JDBC 官方驱动](https://arrow.apache.org/java/current/flight_sql_jdbc_driver.html)
- [MySQL Connector/J 26.10.0 发布说明](https://dev.mysql.com/doc/relnotes/connector-j/en/news-26-10-0.html)
- [Connector/J 流式结果读取说明](https://dev.mysql.com/doc/connector-j/en/connector-j-reference-implementation-notes.html)
- [Doris MySQL 游标兼容范围](https://apache.googlesource.com/doris/+/958aaf46c8f6b7bd6fb661a18e5b7cbbf5c40999)
- [Doris Flight SQL 配置与 Java 接入](https://doris.apache.org/docs/4.x/connection-integration/arrow-flight-sql/)
- [Doris 4.1 参数绑定修复](https://github.com/apache/doris/pull/68768)
- [参数绑定官方回归测试](https://github.com/apache/doris/blob/branch-4.1/regression-test/suites/arrow_flight_sql_p0/test_prepared_query_parameters.groovy)

版本核对来源：Maven Central 各组件的 `maven-metadata.xml`；项目固定版本以保证示例可复现，不使用 `LATEST`、范围版本或 RC。
