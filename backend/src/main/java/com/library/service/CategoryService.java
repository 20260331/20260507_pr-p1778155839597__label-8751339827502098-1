package com.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.entity.Book;
import com.library.entity.Category;
import com.library.exception.BusinessException;
import com.library.mapper.BookMapper;
import com.library.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryMapper categoryMapper;
    private final BookMapper bookMapper;

    public List<Category> list() {
        return categoryMapper.selectList(new LambdaQueryWrapper<Category>().orderByAsc(Category::getSortOrder));
    }

    public void create(Category category) {
        if (categoryMapper.selectOne(new LambdaQueryWrapper<Category>().eq(Category::getName, category.getName())) != null) {
            throw new BusinessException("分类名称已存在");
        }
        if (category.getSortOrder() == null) category.setSortOrder(0);
        categoryMapper.insert(category);
        log.info("分类创建: {}", category.getName());
    }

    public void update(Category category) {
        Category dup = categoryMapper.selectOne(
                new LambdaQueryWrapper<Category>().eq(Category::getName, category.getName()).ne(Category::getId, category.getId()));
        if (dup != null) {
            throw new BusinessException("分类名称已存在");
        }
        categoryMapper.updateById(category);
        log.info("分类更新: id={}", category.getId());
    }

    public void delete(Long id) {
        long bookCount = bookMapper.selectCount(new LambdaQueryWrapper<Book>().eq(Book::getCategoryId, id));
        if (bookCount > 0) {
            throw new BusinessException("该分类下存在图书，无法删除");
        }
        categoryMapper.deleteById(id);
        log.info("分类删除: id={}", id);
    }

    public long count() {
        return categoryMapper.selectCount(null);
    }
}
