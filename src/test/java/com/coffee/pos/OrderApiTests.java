package com.coffee.pos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.coffee.pos.model.Goods;
import com.coffee.pos.repository.GoodsRepository;
import com.coffee.pos.repository.OrderRepository;
import com.coffee.pos.repository.StockRecordRepository;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** 不使用 @Transactional：這裡要驗證真正的 commit、rollback 與資料列鎖定。 */
@SpringBootTest(
        properties = {
            "spring.datasource.url=jdbc:h2:mem:orders;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;LOCK_TIMEOUT=10000",
            "pos.cors.allowed-origins=https://pos.example.com"
        })
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderApiTests {
    private static final String LATTE = "{\"productCode\":\"latte\",\"size\":\"中\"}";
    private static final String BAGEL =
            "{\"productCode\":\"blueberry_bagel\",\"temperature\":\"加熱\"}";

    @Autowired MockMvc mvc;
    @Autowired GoodsRepository goodsRepository;
    @Autowired OrderRepository orderRepository;
    @Autowired StockRecordRepository stockRecordRepository;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void reset() {
        for (String table : List.of("sales_record", "orders", "stock_record")) {
            jdbc.update("delete from " + table);
        }
        jdbc.update("update goods set amount = 10000");
    }

    private Goods goods(String name) {
        return goodsRepository.findAll().stream()
                .filter(g -> g.getName().equals(name))
                .findFirst()
                .orElseThrow();
    }

    private void setStock(String name, int amount) {
        jdbc.update("update goods set amount = ? where name = ?", amount, name);
    }

    private ResultActions send(String url, String body) throws Exception {
        return mvc.perform(
                post(url)
                        .with(
                                SecurityMockMvcRequestPostProcessors.httpBasic(
                                        "test-user", "test-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body));
    }

    private ResultActions order(UUID requestId, int total, String... items) throws Exception {
        return send(
                "/api/v1/orders",
                "{\"requestId\":\"%s\",\"expectedTotal\":%d,\"items\":[%s]}"
                        .formatted(requestId, total, String.join(",", items)));
    }

    private ResultActions list(String query) throws Exception {
        return mvc.perform(
                get("/api/v1/orders" + query)
                        .with(
                                SecurityMockMvcRequestPostProcessors.httpBasic(
                                        "test-user", "test-password")));
    }

    @Test
    void createsOrderAndConsumesStock() throws Exception {
        order(UUID.randomUUID(), 220, LATTE, BAGEL)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.totalPrice").value(220))
                .andExpect(jsonPath("$.data.items[0].price").value(140));

        assertThat(goods("Milk").getAmount()).isEqualTo(9800);
        assertThat(goods("Coffee").getAmount()).isEqualTo(9960);
        assertThat(goods("Sugar").getAmount()).isEqualTo(10000);
        assertThat(stockRecordRepository.findAll())
                .extracting("origAmount", "changedAmount")
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple(10000, -200),
                        org.assertj.core.groups.Tuple.tuple(10000, -40));
        list("").andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.totalElements").value(1))
                .andExpect(jsonPath("$.data[0].items[0].name").value("拿鐵(Latte)"))
                .andExpect(jsonPath("$.data[0].items[0].size").value("中"))
                .andExpect(jsonPath("$.data[0].items[1].temperature").value("加熱"));
    }

    @Test
    void rejectsWholeOrderWhenCombinedItemsExceedStock() throws Exception {
        setStock("Milk", 300);
        order(UUID.randomUUID(), 280, LATTE, LATTE)
                .andExpect(status().isConflict())
                .andExpect(
                        jsonPath("$.message")
                                .value("Not enough Milk for this order. Please restock."));

        assertThat(goods("Milk").getAmount()).isEqualTo(300);
        assertThat(goods("Coffee").getAmount()).isEqualTo(10000);
        assertThat(orderRepository.count()).isZero();
        assertThat(stockRecordRepository.count()).isZero();
    }

    @Test
    void resendingTheSameRequestDoesNotSellTwice() throws Exception {
        UUID requestId = UUID.randomUUID();
        order(requestId, 140, LATTE).andExpect(status().isCreated());
        order(requestId, 140, LATTE)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.items.length()").value(1));

        assertThat(orderRepository.count()).isEqualTo(1);
        assertThat(goods("Milk").getAmount()).isEqualTo(9800);
    }

    @Test
    void rejectsTotalThatDiffersFromDatabasePrice() throws Exception {
        order(UUID.randomUUID(), 1, LATTE)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Total price should be 140"));
        assertThat(orderRepository.count()).isZero();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{\"expectedTotal\":0,\"items\":[{\"productCode\":\"latte\"}]}",
                "{\"requestId\":\"x\",\"expectedTotal\":0,\"items\":[{\"productCode\":\"latte\"}]}",
                "{\"requestId\":\"5f0c7d0e-6a55-4b0c-9a51-0d6c1f1f2a34\",\"expectedTotal\":0,\"items\":[]}",
                "{\"requestId\":\"5f0c7d0e-6a55-4b0c-9a51-0d6c1f1f2a34\",\"expectedTotal\":0,\"items\":[null]}",
                "{\"requestId\":\"5f0c7d0e-6a55-4b0c-9a51-0d6c1f1f2a34\",\"expectedTotal\":0,\"items\":[{\"productCode\":\"nope\"}]}",
                "{\"requestId\":\"5f0c7d0e-6a55-4b0c-9a51-0d6c1f1f2a34\",\"expectedTotal\":120,\"items\":[{\"productCode\":\"latte\",\"size\":\"XL\"}]}"
            })
    void invalidOrderIsBadRequest(String body) throws Exception {
        send("/api/v1/orders", body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"));
    }

    @Test
    void concurrentOrdersNeverOversell() throws Exception {
        setStock("Milk", 1000); // 只夠 5 杯
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            Callable<Integer> buy =
                    () ->
                            order(UUID.randomUUID(), 140, LATTE)
                                    .andReturn()
                                    .getResponse()
                                    .getStatus();
            List<Integer> statuses =
                    pool.invokeAll(Stream.generate(() -> buy).limit(12).toList()).stream()
                            .map(
                                    f -> {
                                        try {
                                            return f.get();
                                        } catch (Exception e) {
                                            throw new IllegalStateException(e);
                                        }
                                    })
                            .toList();
            assertThat(statuses).filteredOn(s -> s == 201).hasSize(5);
            assertThat(statuses).filteredOn(s -> s == 409).hasSize(7);
        } finally {
            pool.shutdownNow();
        }
        assertThat(goods("Milk").getAmount()).isZero();
        assertThat(orderRepository.count()).isEqualTo(5);
    }

    @Test
    void listsNewestFirstWithinPeriod() throws Exception {
        for (int hour : new int[] {1, 2, 3}) {
            jdbc.update(
                    "insert into orders (total_amount, total_price, create_at) values (0, ?, ?)",
                    hour,
                    "2026-01-10 0" + hour + ":00:00");
        }
        list("?from=2026-01-10T01:00:00Z&to=2026-01-10T03:00:00Z")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].totalPrice").value(2))
                .andExpect(jsonPath("$.data[0].createAt").value("2026-01-10T02:00:00Z"))
                .andExpect(jsonPath("$.data[1].totalPrice").value(1));
        list("?from=yesterday").andExpect(status().isBadRequest());
    }

    @Test
    void restockAddsToCurrentAmount() throws Exception {
        setStock("Milk", 5);
        String url = "/api/v1/goods/" + goods("Milk").getId() + "/restock";
        send(url, "{\"amount\":10}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.amount").value(15));
        assertThat(goods("Milk").getAmount()).isEqualTo(15);

        send(url, "{\"amount\":0}").andExpect(status().isBadRequest());
        send("/api/v1/goods/999999/restock", "{\"amount\":1}").andExpect(status().isNotFound());
        setStock("Milk", Integer.MAX_VALUE);
        send(url, "{\"amount\":1}").andExpect(status().isConflict());
        assertThat(goods("Milk").getAmount()).isEqualTo(Integer.MAX_VALUE);
    }

    @Test
    void corsAllowsOnlyConfiguredOrigins() throws Exception {
        mvc.perform(
                        options("/api/v1/orders")
                                .header("Origin", "https://pos.example.com")
                                .header("Access-Control-Request-Method", "POST")
                                .header(
                                        "Access-Control-Request-Headers",
                                        "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(
                        header().string("Access-Control-Allow-Origin", "https://pos.example.com"));
        mvc.perform(
                        options("/api/v1/orders")
                                .header("Origin", "https://evil.example.com")
                                .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }
}
