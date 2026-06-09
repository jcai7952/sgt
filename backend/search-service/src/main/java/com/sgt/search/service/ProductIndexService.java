package com.sgt.search.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.mapping.*;
import co.elastic.clients.elasticsearch.indices.*;
import com.sgt.common.entity.Product;
import com.sgt.common.mapper.ProductMapper;
import com.sgt.search.document.ProductDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Service;

import java.io.StringReader;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductIndexService implements CommandLineRunner {

    private static final String INDEX_NAME = "sgt_products";

    private final ElasticsearchClient esClient;
    private final ProductMapper productMapper;

    /**
     * 创建/更新索引 Mapping
     */
    public void createIndex() {
        try {
            boolean exists = esClient.indices().exists(ExistsRequest.of(e -> e.index(INDEX_NAME))).value();
            if (exists) {
                log.info("索引 {} 已存在，先删除再重建", INDEX_NAME);
                esClient.indices().delete(d -> d.index(INDEX_NAME));
            }

            esClient.indices().create(c -> c
                    .index(INDEX_NAME)
                    .settings(s -> buildSettings(s))
                    .mappings(m -> buildMappings(m)));

            log.info("索引 {} 创建成功（使用 IK 分词器）", INDEX_NAME);

        } catch (Exception e) {
            log.error("创建索引失败: {}", INDEX_NAME, e);
        }
    }

    /**
     * 全量同步 MySQL 商品到 ES
     */
    public void fullSync() {
        try {
            List<Product> products = productMapper.selectList(null);
            log.info("开始全量同步，商品数: {}", products.size());

            for (Product p : products) {
                ProductDocument doc = toDocument(p);
                esClient.index(i -> i
                        .index(INDEX_NAME)
                        .id(String.valueOf(p.getId()))
                        .document(doc));
            }
            log.info("全量同步完成，共 {} 条", products.size());

        } catch (Exception e) {
            log.error("全量同步失败", e);
        }
    }

    /**
     * 单条索引
     */
    public void index(Product product) {
        try {
            ProductDocument doc = toDocument(product);
            esClient.index(i -> i
                    .index(INDEX_NAME)
                    .id(String.valueOf(product.getId()))
                    .document(doc));
        } catch (Exception e) {
            log.error("索引商品失败: id={}", product.getId(), e);
        }
    }

    /**
     * 删除索引
     */
    public void delete(Long productId) {
        try {
            esClient.delete(d -> d.index(INDEX_NAME).id(String.valueOf(productId)));
        } catch (Exception e) {
            log.error("删除索引失败: id={}", productId, e);
        }
    }

    // ========== 私有方法 ==========

    private IndexSettings.Builder buildSettings(IndexSettings.Builder s) {
        return s
                .numberOfShards("1")
                .numberOfReplicas("0")
                .refreshInterval(ir -> ir.time("5s"));
    }

    private TypeMapping.Builder buildMappings(TypeMapping.Builder m) {
        return m
                .properties("id", Property.of(p -> p.keyword(k -> k)))
                .properties("name", Property.of(p -> p
                        .text(t -> t
                                .analyzer("ik_max_word")
                                .searchAnalyzer("ik_smart")
                                .fields("keyword", f -> f.keyword(k -> k)))))
                .properties("description", Property.of(p -> p
                        .text(t -> t.analyzer("ik_max_word").searchAnalyzer("ik_smart"))))
                .properties("category", Property.of(p -> p.keyword(k -> k)))
                .properties("brand", Property.of(p -> p.keyword(k -> k)))
                .properties("price", Property.of(p -> p.double_(d -> d)))
                .properties("stock", Property.of(p -> p.integer(i -> i)))
                .properties("sales", Property.of(p -> p.integer(i -> i)))
                .properties("rating", Property.of(p -> p.double_(d -> d)))
                .properties("imageUrl", Property.of(p -> p.keyword(k -> k.index(false))))
                .properties("tags", Property.of(p -> p.text(t -> t.analyzer("ik_max_word").searchAnalyzer("ik_smart"))));
    }

    private ProductDocument toDocument(Product p) {
        return ProductDocument.builder()
                .id(String.valueOf(p.getId()))
                .name(p.getName())
                .description(p.getDescription())
                .category(p.getCategory())
                .brand(p.getBrand())
                .price(p.getPrice())
                .stock(p.getStock())
                .sales(p.getSales())
                .rating(p.getRating())
                .imageUrl(p.getImageUrl())
                .tags(p.getTags())
                .build();
    }

    /**
     * 增量同步单条商品（新增/更新时调用）
     */
    public void syncProduct(Product product) {
        index(product);
    }

    @Override
    public void run(String... args) {
        createIndex();
        // 启动后自动全量同步，确保 ES 数据与 MySQL 一致
        fullSync();
        log.info("ES 索引初始化并全量同步完成");
    }
}
