# Elasticsearch索引创建脚本

## 概述

本目录包含用于创建小红书风格内容平台所需Elasticsearch索引的脚本，解决了自动创建索引时mapping不准确的问题。

## 脚本文件

- `create-es-index.sh` - Linux/macOS版本
- `create-es-index.bat` - Windows版本

## 索引说明

脚本会创建以下5个索引：

### 1. article (文章索引)
- **分片设置**: 3个主分片，1个副本
- **主要字段**: 
  - `title` - 文章标题（支持中文分词搜索）
  - `content` - 文章内容（支持中文分词搜索）
  - `tags` - 标签（keyword类型，精确匹配）
  - `publishTime` - 发布时间（date类型）
  - 统计字段：`viewCount`、`likeCount`、`collectCount`等

### 2. comment (评论索引)
- **分片设置**: 2个主分片，1个副本
- **特色功能**: 支持nested类型存储子评论
- **主要字段**: 
  - `content` - 评论内容（支持中文分词）
  - `parentId` - 父评论ID（支持多级评论）
  - `replies` - 嵌套的子评论结构

### 3. sensitive_word (敏感词索引)
- **分片设置**: 1个主分片，1个副本
- **主要字段**: 
  - `word` - 敏感词（keyword类型，精确匹配）
  - `type` - 敏感词类型
  - `level` - 敏感级别

### 4. user (用户索引)
- **分片设置**: 2个主分片，1个副本
- **主要字段**: 
  - `username` - 用户名（keyword类型）
  - `nickname` - 昵称（支持中文分词搜索）
  - `bio` - 个人简介（支持中文分词搜索）

### 5. collection_folder (收藏夹索引)
- **分片设置**: 1个主分片，1个副本
- **主要字段**: 
  - `name` - 收藏夹名称（支持中文分词搜索）
  - `description` - 描述（支持中文分词搜索）

## 使用方法

### Linux/macOS
```bash
# 给脚本添加执行权限
chmod +x create-es-index.sh

# 编辑脚本配置ES连接信息
vim create-es-index.sh

# 执行脚本
./create-es-index.sh
```

### Windows
```cmd
# 编辑批处理文件配置ES连接信息
notepad create-es-index.bat

# 执行批处理文件
create-es-index.bat
```

## 配置说明

在脚本开头修改以下配置：

```bash
# ES服务器地址
ES_HOST="localhost:9200"

# 如果需要认证
ES_USERNAME="your_username"
ES_PASSWORD="your_password"
```

## 映射特性

### 中文分词支持
- 使用IK分词器进行中文分词
- `title`、`content`、`nickname`等文本字段支持全文搜索
- 同时保留keyword子字段用于精确匹配

### 时间字段处理
- 所有时间字段使用`yyyy-MM-dd HH:mm:ss`格式
- 支持精确的时间范围查询

### 数值字段优化
- 统计类字段使用integer类型
- ID字段使用long类型
- 布尔字段使用boolean类型

## 验证方法

脚本执行完成后会自动验证：

```bash
# 查看所有索引
curl -X GET "localhost:9200/_cat/indices?v"

# 查看特定索引映射
curl -X GET "localhost:9200/article/_mapping?pretty"
```

## 注意事项

1. **IK分词器依赖**: 脚本假设ES已安装IK分词器插件
2. **索引不存在时创建**: 脚本使用PUT方法，如果索引已存在会返回错误
3. **生产环境建议**: 
   - 调整分片和副本数量
   - 添加适当的索引模板
   - 配置合理的refresh_interval

## 故障排除

### 常见错误

1. **连接拒绝**
   ```
   curl: (7) Failed to connect to localhost port 9200
   ```
   解决：检查ES服务是否启动

2. **索引已存在**
   ```
   {"error":{"root_cause":[{"type":"resource_already_exists_exception"...}}
   ```
   解决：删除现有索引或修改脚本使用POST方法

3. **IK分词器未安装**
   ```
   unknown setting [index.analysis.analyzer.ik_smart_synonym.tokenizer]
   ```
   解决：安装IK分词器插件

### 手动删除索引
```bash
curl -X DELETE "localhost:9200/article"
curl -X DELETE "localhost:9200/comment"
curl -X DELETE "localhost:9200/sensitive_word"
curl -X DELETE "localhost:9200/user"
curl -X DELETE "localhost:9200/collection_folder"
```