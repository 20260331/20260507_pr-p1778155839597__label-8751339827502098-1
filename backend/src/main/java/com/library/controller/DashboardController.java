package com.library.controller;

import com.library.common.Result;
import com.library.service.BookService;
import com.library.service.BorrowService;
import com.library.service.CategoryService;
import com.library.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final BookService bookService;
    private final UserService userService;
    private final BorrowService borrowService;
    private final CategoryService categoryService;

    @GetMapping("/stats")
    public Result<?> stats() {
        Map<String, Object> data = new HashMap<>();
        data.put("bookCount", bookService.count());
        data.put("userCount", userService.count());
        data.put("borrowCount", borrowService.countBorrowed());
        data.put("categoryCount", categoryService.count());
        data.put("overdueCount", borrowService.countOverdue());
        return Result.success(data);
    }
}
