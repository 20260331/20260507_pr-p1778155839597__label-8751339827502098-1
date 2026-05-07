package com.library.controller;

import com.library.common.Result;
import com.library.entity.Reservation;
import com.library.security.UserContext;
import com.library.service.ReservationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    @GetMapping
    public Result<?> page(@RequestParam(defaultValue = "1") int pageNum,
                          @RequestParam(defaultValue = "10") int pageSize,
                          @RequestParam(required = false) String status) {
        String role = UserContext.getRole();
        Long userId = "USER".equals(role) ? UserContext.getUserId() : null;
        return Result.success(reservationService.page(pageNum, pageSize, status, userId));
    }

    @PostMapping
    public Result<?> reserve(@RequestBody Map<String, Long> body) {
        Long bookId = body.get("bookId");
        if (bookId == null) return Result.error("图书ID不能为空");
        String role = UserContext.getRole();
        Long userId;
        if ("ADMIN".equals(role)) {
            userId = body.get("userId");
            if (userId == null) return Result.error("用户ID不能为空");
        } else {
            userId = UserContext.getUserId();
        }
        reservationService.reserve(userId, bookId);
        return Result.success("预约成功");
    }

    @DeleteMapping("/{id}")
    public Result<?> cancel(@PathVariable Long id) {
        String role = UserContext.getRole();
        if (!"ADMIN".equals(role)) {
            Long currentUserId = UserContext.getUserId();
            Reservation r = reservationService.getById(id);
            if (r == null || !r.getUserId().equals(currentUserId)) return Result.error("预约记录不存在");
        }
        reservationService.cancel(id);
        return Result.success("取消预约成功");
    }

    @PutMapping("/{id}/fulfill")
    public Result<?> fulfill(@PathVariable Long id) {
        reservationService.fulfill(id);
        return Result.success("预约已确认完成");
    }
}
