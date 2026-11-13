package com.study.esnotes.constant;

public class EsIndexConstant {
    public final static String NOTE_INDEX = "note_index";

    public final static String NOTE_INDEX_MAPPING= """
    {
    "mappings": {
    "properties": {
    "author_id": {
    "type": "integer"
    },
    "author_name": {
    "type": "text"
    },
    "category": {
    "type": "keyword"
    },
    "comment_count": {
    "type": "integer"
    },
    "content": {
    "type": "text"
    },
    "cover_url": {
    "type": "keyword"
    },
    "note_id": {
    "type": "integer"
    },
    "published_at": {
    "type": "date",
    "format": "yyyy-MM-dd HH:mm:ss"
    },
    "status": {
    "type": "keyword"
    },
    "tags": {
    "type": "keyword"
    },
    "title": {
    "type": "text"
    },
    "updated_at": {
    "type": "date",
    "format": "yyyy-MM-dd HH:mm:ss"
    }
    }
    }
    }
    """;
}
