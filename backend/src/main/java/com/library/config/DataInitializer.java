package com.library.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.entity.Category;
import com.library.entity.User;
import com.library.mapper.CategoryMapper;
import com.library.mapper.UserMapper;
import com.library.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final CategoryMapper categoryMapper;
    private final UserService userService;

    @Override
    public void run(String... args) {
        initAdmin();
        initCategories();
    }

    private void initAdmin() {
        User admin = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, "admin"));
        if (admin == null) {
            admin = new User();
            admin.setUsername("admin");
            admin.setPassword(userService.encrypt("admin123"));
            admin.setNickname("管理员");
            admin.setRole("ADMIN");
            admin.setStatus(1);
            userMapper.insert(admin);
            log.info("初始化管理员账号: admin/admin123");
        }
    }

    private void initCategories() {
        if (categoryMapper.selectCount(null) == 0) {
            String[] names = {"文学小说", "科技工程", "历史人文", "教育教材", "艺术设计", "经济管理"};
            for (int i = 0; i < names.length; i++) {
                Category cat = new Category();
                cat.setName(names[i]);
                cat.setSortOrder(i);
                categoryMapper.insert(cat);
            }
            log.info("初始化默认分类数据");
        }
    }
}
