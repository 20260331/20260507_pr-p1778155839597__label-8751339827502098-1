package com.library.controller;

import com.library.common.Result;
import com.library.dto.LoginRequest;
import com.library.entity.User;
import com.library.security.JwtUtil;
import com.library.security.UserContext;
import com.library.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final JwtUtil jwtUtil;

    @PostMapping("/login")
    public Result<?> login(@RequestBody @Valid LoginRequest req) {
        User user = userService.login(req.getUsername(), req.getPassword());
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("user", user);
        return Result.success(data);
    }

    @PostMapping("/register")
    public Result<?> register(@RequestBody @Valid LoginRequest req) {
        User user = new User();
        user.setUsername(req.getUsername());
        user.setPassword(req.getPassword());
        user.setNickname(req.getUsername());
        userService.register(user);
        return Result.success("注册成功");
    }

    @GetMapping("/info")
    public Result<?> info() {
        User user = userService.getById(UserContext.getUserId());
        return Result.success(user);
    }
}
