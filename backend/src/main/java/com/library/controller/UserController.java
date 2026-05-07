package com.library.controller;

import com.library.common.Result;
import com.library.entity.User;
import com.library.exception.BusinessException;
import com.library.security.UserContext;
import com.library.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    private void requireAdmin() {
        if (!"ADMIN".equals(UserContext.getRole())) {
            throw new BusinessException("无权限操作");
        }
    }

    @GetMapping
    public Result<?> page(@RequestParam(defaultValue = "1") int pageNum,
                          @RequestParam(defaultValue = "10") int pageSize,
                          @RequestParam(required = false) String keyword) {
        requireAdmin();
        return Result.success(userService.page(pageNum, pageSize, keyword));
    }

    @GetMapping("/options")
    public Result<?> options() {
        return Result.success(userService.listAll());
    }

    @PostMapping
    public Result<?> add(@RequestBody User user) {
        requireAdmin();
        userService.register(user);
        return Result.success("新增成功");
    }

    @PutMapping("/{id}")
    public Result<?> update(@PathVariable Long id, @RequestBody User user) {
        requireAdmin();
        user.setId(id);
        userService.update(user);
        return Result.success("更新成功");
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        requireAdmin();
        userService.delete(id);
        return Result.success("删除成功");
    }
}
