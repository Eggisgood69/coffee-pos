package com.coffee.pos.service;

import com.coffee.pos.config.ApiException;
import com.coffee.pos.dto.orders.CreateOrderDTO;
import com.coffee.pos.dto.orders.OrderDTO;
import com.coffee.pos.model.Order;
import com.coffee.pos.model.ProductIngredient;
import com.coffee.pos.model.ProductPrice;
import com.coffee.pos.model.Products;
import com.coffee.pos.model.SalesRecord;
import com.coffee.pos.repository.OrderRepository;
import com.coffee.pos.repository.ProductIngredientRepository;
import com.coffee.pos.repository.ProductPriceRepository;
import com.coffee.pos.repository.ProductsRepository;
import com.coffee.pos.repository.SalesRecordRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private static final Map<String, BigDecimal> SIZE_SURCHARGE =
            Map.of("中", BigDecimal.valueOf(20), "大", BigDecimal.valueOf(40));

    @Autowired private OrderRepository orderRepository;
    @Autowired private SalesRecordRepository salesRecordRepository;
    @Autowired private ProductsRepository productsRepository;
    @Autowired private ProductPriceRepository productPriceRepository;
    @Autowired private ProductIngredientRepository productIngredientRepository;
    @Autowired private StockService stockService;

    /** 建立訂單、銷售明細並扣庫存，任何一步失敗就全部 rollback。 */
    @Transactional
    public OrderDTO create(CreateOrderDTO dto) {
        String requestId = dto.getRequestId().toString();
        Optional<Order> existing = orderRepository.findByRequestId(requestId);
        if (existing.isPresent()) {
            return toDTOs(List.of(existing.get())).get(0);
        }

        List<SalesRecord> records = new ArrayList<>();
        Map<Long, Integer> needed = new HashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (CreateOrderDTO.Item item : dto.getItems()) {
            SalesRecord record = toRecord(item);
            records.add(record);
            total = total.add(record.getTotalPrice());
            for (ProductIngredient ingredient :
                    productIngredientRepository.findByProductId(record.getProduct().getId())) {
                needed.merge(ingredient.getGoodsId(), ingredient.getAmount(), Integer::sum);
            }
        }
        if (total.compareTo(dto.getExpectedTotal()) != 0) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Total price should be " + total.stripTrailingZeros().toPlainString());
        }

        Order order = new Order();
        order.setRequestId(requestId);
        order.setTotalAmount(records.size());
        order.setTotalPrice(total);
        order.setCreateAt(LocalDateTime.now(ZoneOffset.UTC));
        orderRepository.save(order);
        stockService.consume(needed, "order " + order.getId());
        records.forEach(record -> record.setOrderId(order.getId()));
        salesRecordRepository.saveAll(records);
        return OrderDTO.of(order, records);
    }

    @Transactional(readOnly = true)
    public Page<OrderDTO> find(Instant from, Instant to, Pageable pageable) {
        Page<Order> orders = orderRepository.findByPeriod(toUtc(from), toUtc(to), pageable);
        Map<Long, OrderDTO> byId =
                toDTOs(orders.getContent()).stream()
                        .collect(Collectors.toMap(OrderDTO::id, order -> order));
        return orders.map(order -> byId.get(order.getId()));
    }

    private SalesRecord toRecord(CreateOrderDTO.Item item) {
        Products product =
                productsRepository
                        .findByCode(item.getProductCode())
                        .orElseThrow(
                                () -> new ApiException(HttpStatus.BAD_REQUEST, "Unknown product"));
        ProductPrice price =
                productPriceRepository
                        .findFirstByProductIdOrderByIdDesc(product.getId())
                        .orElseThrow(
                                () ->
                                        new ApiException(
                                                HttpStatus.CONFLICT,
                                                product.getName() + " has no price"));
        BigDecimal surcharge =
                item.getSize() == null
                        ? BigDecimal.ZERO
                        : SIZE_SURCHARGE.getOrDefault(item.getSize(), BigDecimal.ZERO);

        SalesRecord record = new SalesRecord();
        record.setProduct(product);
        record.setProductPriceId(price.getId());
        record.setAmount(1);
        record.setTotalPrice(price.getPrice().add(surcharge));
        record.setSize(item.getSize());
        record.setTemperature(item.getTemperature());
        record.setSugarLevel(item.getSugarLevel());
        record.setIceLevel(item.getIceLevel());
        return record;
    }

    private List<OrderDTO> toDTOs(List<Order> orders) {
        Map<Long, List<SalesRecord>> records =
                salesRecordRepository
                        .findByOrderIdInOrderById(orders.stream().map(Order::getId).toList())
                        .stream()
                        .collect(Collectors.groupingBy(SalesRecord::getOrderId));
        return orders.stream()
                .map(order -> OrderDTO.of(order, records.getOrDefault(order.getId(), List.of())))
                .toList();
    }

    private static LocalDateTime toUtc(Instant instant) {
        return instant == null ? null : LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}
