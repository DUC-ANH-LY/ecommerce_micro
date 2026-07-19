package com.ecommerce.product_service.infrastructure.search;

import com.ecommerce.product_service.application.port.dtos.SearchResult;
import com.ecommerce.product_service.application.port.interfaces.ProductSearchPort;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.data.elasticsearch.core.query.StringQuery;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProductSearchAdapter implements ProductSearchPort {

  private final ElasticsearchOperations elasticsearchOperations;

  @Override
  public SearchResult search(String keyword, int page, int size) {
    log.info("Searching Elasticsearch for keyword '{}' (page: {}, size: {})", keyword, page, size);
    String queryString =
        "{\"query_string\": {\"query\": \"*"
            + keyword
            + "* OR "
            + keyword
            + "~\", \"fields\": [\"name\", \"description\", \"categories\"], \"lenient\": true}}";
    Query query = new StringQuery(queryString);
    query.setPageable(PageRequest.of(page, size));

    SearchHits<Object> searchHits =
        elasticsearchOperations.search(
            query, Object.class, IndexCoordinates.of("products", "categories"));

    List<String> productIds = new ArrayList<>();
    List<String> categoryIds = new ArrayList<>();
    Map<String, Float> scoreMap = new HashMap<>();

    for (SearchHit<Object> hit : searchHits) {
      scoreMap.put(hit.getId(), hit.getScore());
      if ("products".equals(hit.getIndex())) {
        productIds.add(hit.getId());
      } else if ("categories".equals(hit.getIndex())) {
        categoryIds.add(hit.getId());
      }
    }

    return new SearchResult(productIds, categoryIds, scoreMap);
  }
}
