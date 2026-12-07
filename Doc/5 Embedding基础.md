## Embedding

### 环境搭建推荐

ollama启动nomic-embed-text向量模型 + docker启动qdrant向量库

```shell
# Ollama 并拉取 Embedding 模型
ollama pull nomic-embed-text
# 用 Docker 启动 Qdrant 向量库
docker run -d --name qdrant \
  -p 6333:6333 -p 6334:6334 \
  -v $(pwd)/qdrant_storage:/qdrant/storage \
  qdrant/qdrant
```

