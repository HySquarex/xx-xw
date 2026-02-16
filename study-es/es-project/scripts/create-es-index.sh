#!/bin/bash

# Elasticsearch索引创建脚本
# 用于创建小红书风格内容平台所需的ES索引
# 包含正确的mapping配置，避免自动创建索引的问题

# ES服务器地址配置
ES_HOST="localhost:9200"
ES_USERNAME=""
ES_PASSWORD=""

# 如果需要认证，取消下面的注释并填写用户名密码
# ES_AUTH="-u ${ES_USERNAME}:${ES_PASSWORD}"

echo "开始创建Elasticsearch索引..."
echo "ES服务器地址: ${ES_HOST}"

# 1. 创建文章索引 (article)
echo "1. 创建文章索引..."
curl -X PUT "${ES_HOST}/article" \
  ${ES_AUTH} \
  -H 'Content-Type: application/json' \
  -d '{
  "settings": {
    "number_of_shards": 3,
    "number_of_replicas": 1,
    "analysis": {
      "analyzer": {
        "ik_smart_synonym": {
          "type": "custom",
          "tokenizer": "ik_smart",
          "filter": ["synonym_filter"]
        },
        "ik_max_synonym": {
          "type": "custom", 
          "tokenizer": "ik_max_word",
          "filter": ["synonym_filter"]
        }
      },
      "filter": {
        "synonym_filter": {
          "type": "synonym",
          "synonyms": []
        }
      }
    }
  },
  "mappings": {
    "properties": {
      "id": {
        "type": "long"
      },
      "title": {
        "type": "text",
        "analyzer": "ik_max_synonym",
        "search_analyzer": "ik_smart_synonym",
        "fields": {
          "keyword": {
            "type": "keyword",
            "ignore_above": 256
          }
        }
      },
      "content": {
        "type": "text",
        "analyzer": "ik_max_synonym",
        "search_analyzer": "ik_smart_synonym"
      },
      "summary": {
        "type": "text",
        "analyzer": "ik_max_synonym",
        "search_analyzer": "ik_smart_synonym"
      },
      "publishTime": {
        "type": "date",
        "format": "yyyy-MM-dd HH:mm:ss"
      },
      "updateTime": {
        "type": "date",
        "format": "yyyy-MM-dd HH:mm:ss"
      },
      "authorId": {
        "type": "long"
      },
      "authorName": {
        "type": "text",
        "analyzer": "ik_max_synonym",
        "search_analyzer": "ik_smart_synonym",
        "fields": {
          "keyword": {
            "type": "keyword"
          }
        }
      },
      "coverImage": {
        "type": "keyword"
      },
      "tags": {
        "type": "keyword"
      },
      "category": {
        "type": "keyword"
      },
      "status": {
        "type": "keyword"
      },
      "isTop": {
        "type": "boolean"
      },
      "likeCount": {
        "type": "integer"
      },
      "collectCount": {
        "type": "integer"
      },
      "commentCount": {
        "type": "integer"
      },
      "viewCount": {
        "type": "integer"
      },
      "allowComment": {
        "type": "boolean"
      },
      "sourceType": {
        "type": "keyword"
      },
      "productLinks": {
        "type": "keyword"
      },
      "visibility": {
        "type": "keyword"
      }
    }
  }
}'

echo -e "\n"

# 2. 创建评论索引 (comment)
echo "2. 创建评论索引..."
curl -X PUT "${ES_HOST}/comment" \
  ${ES_AUTH} \
  -H 'Content-Type: application/json' \
  -d '{
  "settings": {
    "number_of_shards": 2,
    "number_of_replicas": 1
  },
  "mappings": {
    "properties": {
      "id": {
        "type": "long"
      },
      "articleId": {
        "type": "long"
      },
      "content": {
        "type": "text",
        "analyzer": "ik_max_synonym",
        "search_analyzer": "ik_smart_synonym"
      },
      "createTime": {
        "type": "date",
        "format": "yyyy-MM-dd HH:mm:ss"
      },
      "updateTime": {
        "type": "date",
        "format": "yyyy-MM-dd HH:mm:ss"
      },
      "userId": {
        "type": "long"
      },
      "userName": {
        "type": "text",
        "analyzer": "ik_max_synonym",
        "search_analyzer": "ik_smart_synonym",
        "fields": {
          "keyword": {
            "type": "keyword"
          }
        }
      },
      "userAvatar": {
        "type": "keyword"
      },
      "parentId": {
        "type": "long"
      },
      "replyToUserId": {
        "type": "long"
      },
      "replyToUserName": {
        "type": "text",
        "analyzer": "ik_max_synonym",
        "search_analyzer": "ik_smart_synonym",
        "fields": {
          "keyword": {
            "type": "keyword"
          }
        }
      },
      "likeCount": {
        "type": "integer"
      },
      "status": {
        "type": "keyword"
      },
      "replies": {
        "type": "nested",
        "properties": {
          "id": { "type": "long" },
          "content": { 
            "type": "text",
            "analyzer": "ik_max_synonym",
            "search_analyzer": "ik_smart_synonym"
          },
          "createTime": { "type": "date", "format": "yyyy-MM-dd HH:mm:ss" }
        }
      }
    }
  }
}'

echo -e "\n"

# 3. 创建敏感词索引 (sensitive_word)
echo "3. 创建敏感词索引..."
curl -X PUT "${ES_HOST}/sensitive_word" \
  ${ES_AUTH} \
  -H 'Content-Type: application/json' \
  -d '{
  "settings": {
    "number_of_shards": 1,
    "number_of_replicas": 1
  },
  "mappings": {
    "properties": {
      "id": {
        "type": "long"
      },
      "word": {
        "type": "keyword"
      },
      "type": {
        "type": "keyword"
      },
      "replacement": {
        "type": "keyword"
      },
      "createTime": {
        "type": "date",
        "format": "yyyy-MM-dd HH:mm:ss"
      },
      "updateTime": {
        "type": "date",
        "format": "yyyy-MM-dd HH:mm:ss"
      },
      "creatorId": {
        "type": "long"
      },
      "status": {
        "type": "keyword"
      },
      "level": {
        "type": "keyword"
      }
    }
  }
}'

echo -e "\n"

# 4. 创建用户索引 (user)
echo "4. 创建用户索引..."
curl -X PUT "${ES_HOST}/user" \
  ${ES_AUTH} \
  -H 'Content-Type: application/json' \
  -d '{
  "settings": {
    "number_of_shards": 2,
    "number_of_replicas": 1
  },
  "mappings": {
    "properties": {
      "id": {
        "type": "long"
      },
      "username": {
        "type": "keyword"
      },
      "nickname": {
        "type": "text",
        "analyzer": "ik_max_synonym",
        "search_analyzer": "ik_smart_synonym",
        "fields": {
          "keyword": {
            "type": "keyword"
          }
        }
      },
      "avatar": {
        "type": "keyword"
      },
      "email": {
        "type": "keyword"
      },
      "phone": {
        "type": "keyword"
      },
      "gender": {
        "type": "keyword"
      },
      "birthday": {
        "type": "date",
        "format": "yyyy-MM-dd"
      },
      "bio": {
        "type": "text",
        "analyzer": "ik_max_synonym",
        "search_analyzer": "ik_smart_synonym"
      },
      "registerTime": {
        "type": "date",
        "format": "yyyy-MM-dd HH:mm:ss"
      },
      "lastLoginTime": {
        "type": "date",
        "format": "yyyy-MM-dd HH:mm:ss"
      },
      "status": {
        "type": "keyword"
      },
      "followCount": {
        "type": "integer"
      },
      "followerCount": {
        "type": "integer"
      },
      "likeCount": {
        "type": "integer"
      },
      "level": {
        "type": "integer"
      },
      "points": {
        "type": "integer"
      },
      "isVerified": {
        "type": "boolean"
      },
      "verifiedType": {
        "type": "keyword"
      }
    }
  }
}'

echo -e "\n"

# 5. 创建收藏夹索引 (collection_folder)
echo "5. 创建收藏夹索引..."
curl -X PUT "${ES_HOST}/collection_folder" \
  ${ES_AUTH} \
  -H 'Content-Type: application/json' \
  -d '{
  "settings": {
    "number_of_shards": 1,
    "number_of_replicas": 1
  },
  "mappings": {
    "properties": {
      "id": {
        "type": "long"
      },
      "userId": {
        "type": "long"
      },
      "name": {
        "type": "text",
        "analyzer": "ik_max_synonym",
        "search_analyzer": "ik_smart_synonym",
        "fields": {
          "keyword": {
            "type": "keyword"
          }
        }
      },
      "description": {
        "type": "text",
        "analyzer": "ik_max_synonym",
        "search_analyzer": "ik_smart_synonym"
      },
      "coverImage": {
        "type": "keyword"
      },
      "createTime": {
        "type": "date",
        "format": "yyyy-MM-dd HH:mm:ss"
      },
      "updateTime": {
        "type": "date",
        "format": "yyyy-MM-dd HH:mm:ss"
      },
      "articleCount": {
        "type": "integer"
      },
      "isPublic": {
        "type": "boolean"
      },
      "status": {
        "type": "keyword"
      },
      "articleIds": {
        "type": "long"
      }
    }
  }
}'

echo -e "\n"

# 6. 验证索引创建结果
echo "6. 验证索引创建结果..."
echo "查看所有索引:"
curl -X GET "${ES_HOST}/_cat/indices?v" ${ES_AUTH}

echo -e "\n查看索引映射:"
curl -X GET "${ES_HOST}/article/_mapping" ${ES_AUTH} | jq '.'
curl -X GET "${ES_HOST}/comment/_mapping" ${ES_AUTH} | jq '.'
curl -X GET "${ES_HOST}/sensitive_word/_mapping" ${ES_AUTH} | jq '.'

echo -e "\n索引创建完成！"