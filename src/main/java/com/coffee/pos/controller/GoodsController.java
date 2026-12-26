package com.coffee.pos.controller;

import com.coffee.pos.dto.CommonListResponse;
import com.coffee.pos.dto.CommonObjectResponse;
import com.coffee.pos.dto.goods.CreateGoodsDTO;
import com.coffee.pos.dto.goods.RestockDTO;
import com.coffee.pos.dto.goods.UpdateGoodsDTO;
import com.coffee.pos.enums.CommonStatus;
import com.coffee.pos.model.Goods;
import com.coffee.pos.service.GoodsService;
import com.coffee.pos.service.StockService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/v1/goods")
public class GoodsController {

    @Autowired private GoodsService goodsService;
    @Autowired private StockService stockService;

    @GetMapping
    public ResponseEntity<CommonListResponse<Goods>> getGoods(
            @RequestParam(required = false) String name,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDirection) {

        Sort.Direction direction =
                sortDirection.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
        //        Sort.Direction direction;
        //        if (sortDirection.equalsIgnoreCase("desc")) {
        //            direction = Sort.Direction.DESC;
        //        } else {
        //            direction = Sort.Direction.ASC;
        //        }

        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(direction, sortBy));
        Page<Goods> goodsList;
        if (name != null && !name.isEmpty()) {
            goodsList = goodsService.findByName(name, pageable);
        } else {
            goodsList = goodsService.getAll(pageable);
        }
        CommonListResponse<Goods> response =
                new CommonListResponse<>("Success", CommonStatus.SUCCESS, goodsList);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CommonObjectResponse> getGoodsById(@PathVariable Long id) {
        Goods goods = goodsService.findById(id);
        if (goods == null) {
            return ResponseEntity.notFound().build();
        }
        CommonObjectResponse response =
                new CommonObjectResponse("Success", CommonStatus.SUCCESS, goods);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping
    public ResponseEntity<CommonObjectResponse> saveGoods(
            @Valid @RequestBody CreateGoodsDTO goods) {
        Goods newGoods = goodsService.save(goods);
        CommonObjectResponse response =
                new CommonObjectResponse("Success", CommonStatus.SUCCESS, newGoods);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/{id}/restock")
    public ResponseEntity<CommonObjectResponse> restock(
            @PathVariable Long id, @Valid @RequestBody RestockDTO restock) {
        Goods goods = stockService.restock(id, restock.getAmount());
        return ResponseEntity.ok(new CommonObjectResponse("Success", CommonStatus.SUCCESS, goods));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<CommonObjectResponse> updateGoods(
            @PathVariable Long id, @Valid @RequestBody UpdateGoodsDTO updateGoodsDTO) {
        Goods existGoods = goodsService.findById(id);
        if (existGoods == null) {
            return ResponseEntity.notFound().build();
        }
        if (updateGoodsDTO.getName() != null) {
            existGoods.setName(updateGoodsDTO.getName());
        }
        if (updateGoodsDTO.getAmount() != null) {
            existGoods.setAmount(updateGoodsDTO.getAmount());
        }
        if (updateGoodsDTO.getDescription() != null) {
            existGoods.setDescription(updateGoodsDTO.getDescription());
        }
        if (updateGoodsDTO.getGoodsUnit() != null) {
            existGoods.setGoodsUnit(updateGoodsDTO.getGoodsUnit());
        }
        existGoods.setUpdateAt(LocalDateTime.now());
        existGoods = goodsService.save(existGoods);
        CommonObjectResponse response =
                new CommonObjectResponse("Success", CommonStatus.SUCCESS, existGoods);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
