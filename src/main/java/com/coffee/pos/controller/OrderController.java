package com.coffee.pos.controller;

import com.coffee.pos.dto.CommonListResponse;
import com.coffee.pos.dto.CommonObjectResponse;
import com.coffee.pos.dto.orders.CreateOrderDTO;
import com.coffee.pos.dto.orders.OrderDTO;
import com.coffee.pos.enums.CommonStatus;
import com.coffee.pos.service.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    @Autowired private OrderService orderService;

    @PostMapping
    public ResponseEntity<CommonObjectResponse> create(@Valid @RequestBody CreateOrderDTO order) {
        return new ResponseEntity<>(
                new CommonObjectResponse(
                        "Success", CommonStatus.SUCCESS, orderService.create(order)),
                HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<CommonListResponse<OrderDTO>> getOrders(
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        Page<OrderDTO> orders =
                orderService.find(
                        from, to, PageRequest.of(page - 1, size, Sort.by("id").descending()));
        return ResponseEntity.ok(new CommonListResponse<>("Success", CommonStatus.SUCCESS, orders));
    }
}
