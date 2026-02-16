# 小红书风格文章笔记平台

这是一个基于Spring Boot和Elasticsearch构建的类似小红书的文章笔记分享平台，提供了完整的文章发布、评论、搜索和敏感词过滤功能。

## 功能特性

### 📝 文章管理
- ✅ 文章发布与编辑
- ✅ 文章删除
- ✅ 文章详情查看
- ✅ 文章搜索（全文搜索、标签搜索）
- ✅ 热门文章排行
- ✅ 文章点赞、收藏功能
- ✅ 文章浏览量统计

### 💬 评论系统
- ✅ 发表评论
- ✅ 多级评论（回复功能）
- ✅ 评论点赞
- ✅ 评论删除

### 🔍 搜索功能
- ✅ 全文搜索引擎（基于Elasticsearch）
- ✅ 多字段搜索（标题、内容、标签、作者）
- ✅ 标签筛选
- ✅ 分页查询

### 🛡️ 内容安全
- ✅ 敏感词检测
- ✅ 敏感词自动过滤替换
- ✅ 多类型敏感词管理（政治、暴力、色情、广告等）
- ✅ 敏感词统计分析
- ✅ **页面维护功能** - 支持Web界面管理敏感词
- ✅ **动态更新** - 敏感词修改后实时生效

### 👥 用户系统
- ✅ 用户基本信息管理
- ✅ 用户关注/粉丝统计
- ✅ 用户等级和积分系统

### 📚 收藏功能
- ✅ 创建收藏夹
- ✅ 文章收藏管理
- ✅ 收藏夹公开/私密设置

## 技术栈

- **后端框架**: Spring Boot 3.x
- **搜索引擎**: Elasticsearch 8.x
- **客户端**: Elasticsearch Java Client
- **数据传输**: RESTful API
- **API文档**: SpringDoc OpenAPI 3 (Swagger)
- **日志框架**: SLF4J + Logback
- **构建工具**: Maven

## 项目结构

```
src/main/java/com/study/esproject/
├── common/                 # 公共常量
│   └── EsIndexConstant.java
├── config/                 # 配置类
│   └── EsClientConfig.java
├── controller/             # 控制器层
│   ├── ArticleController.java
│   ├── CommentController.java
│   └── SensitiveWordController.java
├── pojo/                   # 实体类
│   ├── Article.java
│   ├── Comment.java
│   ├── User.java
│   ├── SensitiveWord.java
│   └── CollectionFolder.java
├── service/                # 服务层
│   ├── ArticleService.java
│   ├── CommentService.java
│   └── SensitiveWordFilterService.java
└── EsProjectApplication.java  # 启动类
```

## 快速开始

### 1. 环境准备

确保安装以下软件：
- Java 21+
- Elasticsearch 8.x
- Maven 3.8+

### 2. 启动Elasticsearch

```bash
# 使用Docker启动Elasticsearch
docker run -d --name elasticsearch \
  -p 9200:9200 -p 9300:9300 \
  -e "discovery.type=single-node" \
  -e "xpack.security.enabled=false" \
  docker.elastic.co/elasticsearch/elasticsearch:8.11.0
```

### 3. 配置应用

修改 `application.properties` 中的Elasticsearch连接配置：

```properties
es.host=localhost:9200
```

### 4. 数据库初始化

```bash
# 执行数据库DDL脚本
mysql -u root -p < database/ddl.sql
```

### 5. 启动应用

```bash
mvn spring-boot:run
```

应用将在 `http://localhost:9201` 启动

### 7. API文档访问

启动后访问 Swagger UI：
```
http://localhost:9201/swagger-ui.html
```

## API接口示例

### 文章相关接口

#### 发表文章
```bash
POST /api/article/publish
Content-Type: application/json

{
  "title": "我的第一篇笔记",
  "content": "这是文章的内容...",
  "authorId": 1,
  "authorName": "张三",
  "tags": ["生活", "分享"],
  "category": "日常"
}
```

#### 搜索文章
```bash
GET /api/article/search?keyword=技术&page=0&size=10
```

#### 获取文章详情
```bash
GET /api/article/{id}
```

### 评论相关接口

#### 发表评论
```bash
POST /api/comment/post
Content-Type: application/json

{
  "articleId": 1,
  "content": "写的很好！",
  "userId": 2,
  "userName": "李四"
}
```

#### 获取文章评论
```bash
GET /api/comment/article/{articleId}?page=0&size=10
```

### 敏感词相关接口

#### 检测敏感词
```bash
POST /api/sensitive-word/check?text=包含敏感内容的文本
```

#### 过滤敏感词
```bash
POST /api/sensitive-word/filter?text=原始文本内容
```

#### 敏感词管理（页面维护接口）
```bash
# 添加敏感词
POST /api/sensitive-word/add
{
  "word": "敏感词",
  "type": "POLITICAL",
  "replacement": "***",
  "level": "HIGH"
}

# 更新敏感词
PUT /api/sensitive-word/update
{
  "id": 1,
  "word": "更新后的敏感词",
  "type": "VIOLENCE"
}

# 删除敏感词
DELETE /api/sensitive-word/delete/1

# 查询敏感词列表
GET /api/sensitive-word/list?page=0&size=10&type=POLITICAL

# 重新加载缓存
POST /api/sensitive-word/reload-cache
```

## 核心功能详解

### 1. 敏感词过滤机制

采用Trie树算法实现高效敏感词检测：

```java
// 自动过滤文章标题和内容
article.setTitle(sensitiveWordFilterService.filterSensitiveWords(article.getTitle()));
article.setContent(sensitiveWordFilterService.filterSensitiveWords(article.getContent()));
```

### 2. Elasticsearch搜索优化

支持多字段联合搜索：
```java
Query query = Query.of(q -> q.multiMatch(m -> m
    .query(keyword)
    .fields("title", "content", "tags", "authorName")
));
```

### 3. 评论树形结构

支持多级评论回复：
- 一级评论（parentId = 0）
- 二级及多级评论（parentId指向父评论）

### 4. 数据统计功能

实时更新文章统计数据：
- 浏览量 (`viewCount`)
- 点赞数 (`likeCount`)
- 收藏数 (`collectCount`)
- 评论数 (`commentCount`)

## 扩展建议

1. **用户认证授权**: 集成Spring Security或JWT
2. **图片上传**: 集成云存储服务
3. **消息通知**: 集成WebSocket或消息队列
4. **数据缓存**: 集成Redis缓存热点数据
5. **分布式部署**: 使用Nginx负载均衡
6. **监控告警**: 集成Prometheus + Grafana

## 注意事项

1. 生产环境请开启Elasticsearch安全认证
2. 敏感词库建议存储在数据库中并定期更新
3. 大量数据场景下需要考虑ES分片和副本配置
4. 建议为高频查询字段建立合适的ES映射和分词器

## License

MIT License