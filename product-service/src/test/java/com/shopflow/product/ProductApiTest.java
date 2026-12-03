package com.shopflow.product;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.shopflow.product.entity.Product;
import com.shopflow.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@Import(TestcontainersConfiguration.class)
class ProductApiTest {

    @LocalServerPort
    private int port;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        assertEquals(
                "product_test_db",
                jdbcTemplate.queryForObject(
                        "SELECT current_database()", String.class
                )
        );

        productRepository.deleteAll();
    }

    private static final String VALID_PRODUCT = """
        {
            "name": "Dell Laptop",
            "description": "16GB RAM, 512GB SSD",
            "sku": "LAP-DELL-001",
            "price": 999.99
        }
        """;

    @Test
    void shouldReturnEmptyListWhenNoProductsExist()
            throws Exception {

        HttpResponse<String> response = getProducts();

        assertEquals(200, response.statusCode());

        List<?> products = JsonPath.parse(response.body()).read("$");

        assertEquals(0, products.size());
    }

    @Test
    void shouldReturnProductWhenProductExists()
            throws Exception {

        Product product = productRepository.save(
                new Product(
                        "Dell Laptop",
                        "16GB RAM, 512GB SSD",
                        "LAP-DELL-001",
                        new BigDecimal("999.99")
                )
        );

        HttpResponse<String> response = getProducts();

        assertEquals(200, response.statusCode());

        DocumentContext json = JsonPath.parse(response.body());

        List<?> products = json.read("$");

        assertEquals(1, products.size());

        assertEquals(
                product.getId().toString(),
                json.read("$[0].id", String.class)
        );

        assertEquals(
                "Dell Laptop",
                json.read("$[0].name", String.class)
        );

        assertEquals(
                "LAP-DELL-001",
                json.read("$[0].sku", String.class)
        );

        assertEquals(
                "16GB RAM, 512GB SSD",
                json.read("$[0].description", String.class)
        );

        Number price = json.read("$[0].price");

        assertEquals(
                0,
                new BigDecimal("999.99")
                        .compareTo(new BigDecimal(price.toString()))
        );
    }

    @Test
    void shouldReturnAllProductsWhenMultipleProductsExist()
            throws Exception {

        productRepository.saveAll(List.of(
                new Product(
                        "Dell Laptop",
                        "16GB RAM",
                        "LAP-DELL-001",
                        new BigDecimal("999.99")
                ),
                new Product(
                        "LG Monitor",
                        "27 inch monitor",
                        "MON-LG-001",
                        new BigDecimal("249.99")
                )
        ));

        HttpResponse<String> response = getProducts();

        assertEquals(200, response.statusCode());

        DocumentContext json = JsonPath.parse(response.body());

        List<String> skus = json.read("$[*].sku");

        assertEquals(2, skus.size());

        assertEquals(
                Set.of("LAP-DELL-001", "MON-LG-001"),
                Set.copyOf(skus)
        );
    }

    @Test
    void shouldCreateProductSuccessfully() throws Exception {

        HttpResponse<String> response = createProduct(VALID_PRODUCT);

        assertEquals(201, response.statusCode());

        String id = JsonPath.parse(response.body())
                .read("$.id", String.class);

        assertTrue(
                productRepository.findById(
                        java.util.UUID.fromString(id)
                ).isPresent()
        );

        assertEquals(1L, productRepository.count());

        String name = JsonPath.parse(response.body())
                .read("$.name", String.class);

        assertEquals("Dell Laptop", name);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            """
            {"name":"","sku":"LAP-001","price":999.99}
            """,
            """
            {"name":"Laptop","sku":"","price":999.99}
            """,
            """
            {"name":"Laptop","sku":"LAP-001","price":-100}
            """,
            """
            {"name":"Laptop","sku":"LAP-001"}
            """
    })
    void shouldRejectInvalidProduct(String json) throws Exception {

        HttpResponse<String> response = createProduct(json);

        assertEquals(400, response.statusCode());
        assertEquals(0L, productRepository.count());
    }

    @Test
    void shouldRejectDuplicateSku() throws Exception {

        HttpResponse<String> firstResponse =
                createProduct(VALID_PRODUCT);

        assertEquals(201, firstResponse.statusCode());

        HttpResponse<String> secondResponse =
                createProduct(VALID_PRODUCT);

        assertEquals(409, secondResponse.statusCode());

        assertEquals(1L, productRepository.count());
    }

    private HttpResponse<String> getProducts()
            throws Exception {

        try (HttpClient client = HttpClient.newHttpClient()) {

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + port + "/api/products"
                    ))
                    .GET()
                    .build();

            return client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );
        }
    }

    private HttpResponse<String> createProduct(String json)
            throws Exception {

        try (HttpClient client = HttpClient.newHttpClient()) {

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(
                            "http://localhost:" + port + "/api/products"
                    ))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            return client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );
        }
    }
}