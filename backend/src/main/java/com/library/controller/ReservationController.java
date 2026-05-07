package com.library.controller;

import com.library.common.Result;
import com.library.dto.ReservationRequest;
import com.library.security.UserContext;
import com.library.service.ReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    @PostMapping
    public Result<?> createReservation(@RequestBody @Valid ReservationRequest req) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        return Result.success(reservationService.createReservation(userId, req.getBookId()));
    }

    @DeleteMapping("/{id}")
    public Result<?> cancelReservation(@PathVariable Long id) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        reservationService.cancelReservation(id, userId);
        return Result.success("取消预约成功");
    }

    @GetMapping
    public Result<?> page(@RequestParam(defaultValue = "1") int pageNum,
                          @RequestParam(defaultValue = "10") int pageSize,
                          @RequestParam(required = false) String status) {
        String role = UserContext.getRole();
        Long userId = "USER".equals(role) ? UserContext.getUserId() : null;
        return Result.success(reservationService.page(pageNum, pageSize, status, userId, null));
    }

    @GetMapping("/book/{bookId}")
    public Result<?> getBookReservationStatus(@PathVariable Long bookId) {
        Long userId = UserContext.getUserId();
        return Result.success(reservationService.getBookReservationStatus(bookId, userId));
    }

    @GetMapping("/notifications")
    public Result<?> getNotifications() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        return Result.success(reservationService.getPendingNotifications(userId));
    }

    @PutMapping("/notifications/{id}/read")
    public Result<?> markNotificationRead(@PathVariable Long id) {
        reservationService.markNotificationRead(id);
        return Result.success("标记已读成功");
    }
}
