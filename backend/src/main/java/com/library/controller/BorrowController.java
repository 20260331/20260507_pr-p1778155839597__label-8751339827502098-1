package com.library.controller;

import com.library.common.Result;
import com.library.dto.BorrowRequest;
import com.library.dto.RenewRequest;
import com.library.security.UserContext;
import com.library.service.BorrowService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/borrows")
@RequiredArgsConstructor
public class BorrowController {

    private final BorrowService borrowService;

    @GetMapping
    public Result<?> page(@RequestParam(defaultValue = "1") int pageNum,
                          @RequestParam(defaultValue = "10") int pageSize,
                          @RequestParam(required = false) String status,
                          @RequestParam(required = false) String keyword) {
        String role = UserContext.getRole();
        Long userId = "USER".equals(role) ? UserContext.getUserId() : null;
        return Result.success(borrowService.page(pageNum, pageSize, status, keyword, userId));
    }

    @PostMapping
    public Result<?> borrow(@RequestBody @Valid BorrowRequest req) {
        borrowService.borrow(req.getUserId(), req.getBookId(), req.getDays());
        return Result.success("借阅成功");
    }

    @PutMapping("/{id}/return")
    public Result<?> returnBook(@PathVariable Long id) {
        borrowService.returnBook(id);
        return Result.success("归还成功");
    }

    @PutMapping("/{id}/renew")
    public Result<?> renew(@PathVariable Long id, @RequestBody @Valid RenewRequest req) {
        borrowService.renew(id, req.getExtraDays());
        return Result.success("续借成功");
    }

    @GetMapping("/overdue/count")
    public Result<?> overdueCount() {
        return Result.success(borrowService.countOverdue());
    }
}
