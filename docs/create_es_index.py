import json, urllib.request, urllib.error, sys

ES_URL = "http://localhost:9200"

INDEX_BODY = {
    "settings": {
        "number_of_shards": 1,
        "number_of_replicas": 0,
        "analysis": {
            "analyzer": {
                "default": {"type": "ik_max_word"}
            }
        }
    },
    "mappings": {
        "properties": {
            "id":          {"type": "keyword"},
            "name":       {"type": "text",  "analyzer": "ik_max_word", "search_analyzer": "ik_smart",
                           "fields": {"keyword": {"type": "keyword"}}},
            "description": {"type": "text",  "analyzer": "ik_max_word", "search_analyzer": "ik_smart"},
            "category":    {"type": "keyword"},
            "brand":       {"type": "keyword"},
            "price":       {"type": "double"},
            "stock":       {"type": "integer"},
            "sales":       {"type": "integer"},
            "rating":      {"type": "double"},
            "imageUrl":    {"type": "keyword", "index": False},
            "tags":        {"type": "text",  "analyzer": "ik_max_word", "search_analyzer": "ik_smart"},
        }
    }
}


def es_request(method, path, body=None):
    url = f"{ES_URL}/{path}"
    data = json.dumps(body).encode() if body else None
    req = urllib.request.Request(url, data=data,
                               headers={"Content-Type": "application/json"},
                               method=method)
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            return json.loads(resp.read())
    except urllib.error.HTTPError as e:
        msg = e.read().decode("utf-8", errors="replace")
        print(f"  HTTP {e.code}: {msg[:300]}")
        return None


print("Deleting old index...")
es_request("DELETE", "sgt_products")

print("Creating index with IK analyzer...")
result = es_request("PUT", "sgt_products", INDEX_BODY)
if result:
    print(f"  OK: {result.get('acknowledged')}")

# 验证 IK 分词
print("Testing IK analyzer (ik_max_word)...")
test = es_request("POST", "sgt_products/_analyze",
                    {"analyzer": "ik_max_word", "text": "中国人民解放军"})
if test:
    tokens = [t["token"] for t in test.get("tokens", [])]
    print(f"  tokens: {tokens}")

# 验证搜索
print("\nIndex created. Next: reindex from MySQL.")
print("Run: Invoke-RestMethod -Uri 'http://localhost:8080/api/search/reindex' -Method POST")
