package com.coffee.pos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.coffee.pos.model.Goods;
import com.coffee.pos.model.GoodsPrice;
import com.coffee.pos.repository.GoodsPriceRepository;
import com.coffee.pos.repository.GoodsRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser
@ExtendWith(OutputCaptureExtension.class)
class ApiRegressionTests {
    @Autowired MockMvc mvc;
    @Autowired GoodsRepository goodsRepository;
    @Autowired GoodsPriceRepository goodsPriceRepository;

    Goods milk;
    Goods beans;

    @BeforeEach
    void seed() {
        milk = saveGoods("milk");
        beans = saveGoods("beans");
    }

    private Goods saveGoods(String name) {
        Goods goods = new Goods();
        goods.setName(name);
        goods.setAmount(5);
        return goodsRepository.save(goods);
    }

    private GoodsPrice savePrice(Goods goods, String price) {
        return goodsPriceRepository.save(
                GoodsPrice.builder().goods(goods).price(new BigDecimal(price)).build());
    }

    private static MockHttpServletRequestBuilder json(
            MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    @Test
    void patchGoodsUsesPathIdAndKeepsOmittedFields() throws Exception {
        mvc.perform(json(patch("/api/v1/goods/{id}", milk.getId()), "{\"amount\":7}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.amount").value(7))
                .andExpect(jsonPath("$.data.name").value("milk"));
    }

    @Test
    void filtersPricesByExactGoodsId() throws Exception {
        savePrice(milk, "10");
        savePrice(beans, "20");
        mvc.perform(get("/api/v1/good_price").param("goods_id", milk.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].price").value(10));
    }

    @Test
    void keepsDecimalsInPrice() throws Exception {
        mvc.perform(
                        json(
                                post("/api/v1/good_price"),
                                "{\"goods_id\":" + milk.getId() + ",\"price\":12.5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.price").value(12.5));
        GoodsPrice price = savePrice(milk, "10");
        mvc.perform(patch("/api/v1/good_price/{id}", price.getId()).param("price", "12.75"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.price").value(12.75));
    }

    @Test
    void rejectsNegativePriceOnPatch() throws Exception {
        GoodsPrice price = savePrice(milk, "10");
        mvc.perform(patch("/api/v1/good_price/{id}", price.getId()).param("price", "-3"))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "/api/v1/goods/999999",
                "/api/v1/good_price/999999",
                "/api/products/999999",
                "/api/users/nobody"
            })
    void missingRecordIsNotFound(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "/api/v1/goods/abc",
                "/api/v1/goods?page=0",
                "/api/v1/goods?size=101",
                "/api/v1/goods?sortBy=nope",
                "/api/v1/good_price?page=0",
                "/api/v1/good_price?sort=nope",
                "/api/products?size=0"
            })
    void invalidQueryIsBadRequest(String url) throws Exception {
        mvc.perform(get(url))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"));
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            quoteCharacter = '`',
            value = {
                "/api/v1/goods|{\"amount\":5}",
                "/api/v1/goods|{\"name\":\"x\"}",
                "/api/v1/goods|{\"name\":\"x\",\"amount\":-1}",
                "/api/v1/good_price|{\"price\":12}",
                "/api/v1/good_price|{\"goods_id\":1}",
                "/api/products|{\"name\":\" \"}",
                "/api/users|{\"userName\":\"b\",\"email\":\"zzz\"}",
                "/api/users|{"
            })
    void invalidBodyIsBadRequest(String url, String body) throws Exception {
        mvc.perform(json(post(url), body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAILED"));
    }

    @Test
    void patchRejectsBlankName() throws Exception {
        mvc.perform(json(patch("/api/v1/goods/{id}", milk.getId()), "{\"name\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateUserIsConflict() throws Exception {
        String body = "{\"userName\":\"a\",\"email\":\"a@example.com\"}";
        mvc.perform(json(post("/api/users"), body)).andExpect(status().isOk());
        mvc.perform(json(post("/api/users"), body)).andExpect(status().isConflict());
    }

    @Test
    void doesNotLogPersonalData(CapturedOutput output) throws Exception {
        String body = "{\"userName\":\"c\",\"email\":\"private@example.com\"}";
        mvc.perform(json(post("/api/users"), body)).andExpect(status().isOk());
        mvc.perform(json(post("/api/users"), body)).andExpect(status().isConflict());
        assertThat(output.getAll()).contains("UserController").doesNotContain("private@example");
    }
}
