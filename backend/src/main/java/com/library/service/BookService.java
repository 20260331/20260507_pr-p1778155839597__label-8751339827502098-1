package com.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.library.entity.Book;
import com.library.entity.Category;
import com.library.exception.BusinessException;
import com.library.mapper.BookMapper;
import com.library.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookService {

    private final BookMapper bookMapper;
    private final CategoryMapper categoryMapper;

    public Page<Book> page(int pageNum, int pageSize, String keyword, Long categoryId) {
        LambdaQueryWrapper<Book> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Book::getTitle, keyword)
                    .or().like(Book::getAuthor, keyword)
                    .or().like(Book::getIsbn, keyword));
        }
        if (categoryId != null) {
            wrapper.eq(Book::getCategoryId, categoryId);
        }
        wrapper.orderByDesc(Book::getId);
        Page<Book> page = bookMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        fillCategoryNames(page.getRecords());
        return page;
    }

    public List<Book> listAll() {
        List<Book> books = bookMapper.selectList(new LambdaQueryWrapper<Book>()
                .select(Book::getId, Book::getTitle, Book::getAvailableStock));
        return books;
    }

    public Book getById(Long id) {
        Book book = bookMapper.selectById(id);
        if (book != null && book.getCategoryId() != null) {
            Category cat = categoryMapper.selectById(book.getCategoryId());
            if (cat != null) {
                book.setCategoryName(cat.getName());
            }
        }
        return book;
    }

    public void create(Book book) {
        if (book.getTotalStock() == null) book.setTotalStock(0);
        book.setAvailableStock(book.getTotalStock());
        bookMapper.insert(book);
        log.info("图书创建: {}", book.getTitle());
    }

    public void update(Book book) {
        Book existing = bookMapper.selectById(book.getId());
        if (existing == null) {
            throw new BusinessException("图书不存在");
        }
        if (book.getTotalStock() != null) {
            int diff = book.getTotalStock() - existing.getTotalStock();
            int newAvailable = existing.getAvailableStock() + diff;
            if (newAvailable < 0) {
                throw new BusinessException("可用库存不能为负数，当前有图书被借出");
            }
            book.setAvailableStock(newAvailable);
        }
        bookMapper.updateById(book);
        log.info("图书更新: id={}", book.getId());
    }

    public void delete(Long id) {
        bookMapper.deleteById(id);
        log.info("图书删除: id={}", id);
    }

    public long count() {
        return bookMapper.selectCount(null);
    }

    private void fillCategoryNames(List<Book> books) {
        if (books.isEmpty()) return;
        List<Long> catIds = books.stream()
                .map(Book::getCategoryId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        if (catIds.isEmpty()) return;
        Map<Long, String> catMap = categoryMapper.selectBatchIds(catIds).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));
        books.forEach(b -> {
            if (b.getCategoryId() != null) {
                b.setCategoryName(catMap.get(b.getCategoryId()));
            }
        });
    }
}
