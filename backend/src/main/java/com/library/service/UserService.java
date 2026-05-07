package com.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.library.entity.User;
import com.library.exception.BusinessException;
import com.library.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;

    private static final String SALT = "library_salt_";

    public User getByUsername(String username) {
        return userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
    }

    public User login(String username, String password) {
        User user = getByUsername(username);
        if (user == null) {
            throw new BusinessException("用户名或密码错误");
        }
        // 支持前端传入已加密密码（32位MD5十六进制）或明文
        String toCompare = (password != null && password.length() == 32 && password.matches("^[a-fA-F0-9]{32}$"))
                ? password
                : encrypt(password);
        if (!user.getPassword().equals(toCompare)) {
            throw new BusinessException("用户名或密码错误");
        }
        if (user.getStatus() != 1) {
            throw new BusinessException("账号已被禁用");
        }
        return user;
    }

    public void register(User user) {
        if (getByUsername(user.getUsername()) != null) {
            throw new BusinessException("用户名已存在");
        }
        user.setPassword(encrypt(user.getPassword()));
        if (!StringUtils.hasText(user.getRole())) {
            user.setRole("USER");
        }
        if (user.getStatus() == null) {
            user.setStatus(1);
        }
        userMapper.insert(user);
        log.info("用户注册: {}", user.getUsername());
    }

    public Page<User> page(int pageNum, int pageSize, String keyword) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(User::getUsername, keyword).or().like(User::getNickname, keyword);
        }
        wrapper.orderByDesc(User::getId);
        return userMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    public List<User> listAll() {
        return userMapper.selectList(new LambdaQueryWrapper<User>().select(User::getId, User::getUsername, User::getNickname));
    }

    public User getById(Long id) {
        return userMapper.selectById(id);
    }

    public void update(User user) {
        if (StringUtils.hasText(user.getPassword())) {
            user.setPassword(encrypt(user.getPassword()));
        } else {
            user.setPassword(null);
        }
        userMapper.updateById(user);
        log.info("用户更新: id={}", user.getId());
    }

    public void delete(Long id) {
        userMapper.deleteById(id);
        log.info("用户删除: id={}", id);
    }

    public long count() {
        return userMapper.selectCount(null);
    }

    public String encrypt(String password) {
        return DigestUtils.md5DigestAsHex((SALT + password).getBytes());
    }
}
