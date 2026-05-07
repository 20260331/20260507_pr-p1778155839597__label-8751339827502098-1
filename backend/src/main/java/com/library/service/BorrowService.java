package com.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.library.entity.Book;
import com.library.entity.BorrowRecord;
import com.library.entity.User;
import com.library.exception.BusinessException;
import com.library.mapper.BookMapper;
import com.library.mapper.BorrowRecordMapper;
import com.library.mapper.UserMapper;
import com.library.service.ReservationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BorrowService {

    private final BorrowRecordMapper borrowRecordMapper;
    private final BookMapper bookMapper;
    private final UserMapper userMapper;
    private final ReservationService reservationService;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    /** 每人最多同时借阅数量 */
    private static final int MAX_BORROW_PER_USER = 5;
    /** 最大续借次数 */
    private static final int MAX_RENEW_COUNT = 2;

    @Transactional
    public void borrow(Long userId, Long bookId, int days) {
        // 校验用户
        User user = userMapper.selectById(userId);
        if (user == null) throw new BusinessException("用户不存在");
        if (user.getStatus() != null && user.getStatus() != 1) throw new BusinessException("该用户已被禁用，无法借阅");

        // 校验图书
        Book book = bookMapper.selectById(bookId);
        if (book == null) throw new BusinessException("图书不存在");
        if (book.getAvailableStock() <= 0) throw new BusinessException("图书库存不足");

        // 重复借阅检查
        long duplicateCount = borrowRecordMapper.selectCount(
                new LambdaQueryWrapper<BorrowRecord>()
                        .eq(BorrowRecord::getUserId, userId)
                        .eq(BorrowRecord::getBookId, bookId)
                        .eq(BorrowRecord::getStatus, "BORROWED"));
        if (duplicateCount > 0) throw new BusinessException("该用户已借阅此书且尚未归还");

        // 借阅上限检查
        long borrowedCount = borrowRecordMapper.selectCount(
                new LambdaQueryWrapper<BorrowRecord>()
                        .eq(BorrowRecord::getUserId, userId)
                        .eq(BorrowRecord::getStatus, "BORROWED"));
        if (borrowedCount >= MAX_BORROW_PER_USER) {
            throw new BusinessException("该用户借阅数量已达上限（" + MAX_BORROW_PER_USER + "本）");
        }

        LocalDateTime now = LocalDateTime.now();
        BorrowRecord record = new BorrowRecord();
        record.setUserId(userId);
        record.setBookId(bookId);
        record.setBorrowDate(now.format(FMT));
        record.setDueDate(now.plusDays(days).format(FMT));
        record.setStatus("BORROWED");
        record.setRenewCount(0);
        borrowRecordMapper.insert(record);

        book.setAvailableStock(book.getAvailableStock() - 1);
        bookMapper.updateById(book);
        log.info("图书借阅: userId={}, bookId={}, days={}", userId, bookId, days);
    }

    @Transactional
    public void returnBook(Long recordId) {
        BorrowRecord record = borrowRecordMapper.selectById(recordId);
        if (record == null) throw new BusinessException("借阅记录不存在");
        if (!"BORROWED".equals(record.getStatus())) throw new BusinessException("该书已归还");

        record.setStatus("RETURNED");
        record.setReturnDate(LocalDateTime.now().format(FMT));
        borrowRecordMapper.updateById(record);

        Book book = bookMapper.selectById(record.getBookId());
        if (book != null) {
            book.setAvailableStock(book.getAvailableStock() + 1);
            bookMapper.updateById(book);
            reservationService.notifyNextInQueue(book.getId());
        }
        log.info("图书归还: recordId={}", recordId);
    }

    @Transactional
    public void renew(Long recordId, int extraDays) {
        BorrowRecord record = borrowRecordMapper.selectById(recordId);
        if (record == null) throw new BusinessException("借阅记录不存在");
        if (!"BORROWED".equals(record.getStatus())) throw new BusinessException("该书已归还，无法续借");

        int currentRenewCount = record.getRenewCount() != null ? record.getRenewCount() : 0;
        if (currentRenewCount >= MAX_RENEW_COUNT) {
            throw new BusinessException("续借次数已达上限（最多" + MAX_RENEW_COUNT + "次）");
        }

        // 在当前应还日期基础上延长
        LocalDateTime currentDue = LocalDateTime.parse(record.getDueDate(), FMT);
        record.setDueDate(currentDue.plusDays(extraDays).format(FMT));
        record.setRenewCount(currentRenewCount + 1);
        borrowRecordMapper.updateById(record);
        log.info("图书续借: recordId={}, extraDays={}, renewCount={}", recordId, extraDays, currentRenewCount + 1);
    }

    public Page<BorrowRecord> page(int pageNum, int pageSize, String status, String keyword, Long userId) {
        LambdaQueryWrapper<BorrowRecord> wrapper = new LambdaQueryWrapper<>();
        if (userId != null) {
            wrapper.eq(BorrowRecord::getUserId, userId);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(BorrowRecord::getStatus, status);
        }
        wrapper.orderByDesc(BorrowRecord::getId);
        Page<BorrowRecord> page = borrowRecordMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        fillExtraInfo(page.getRecords());

        // 关键字过滤（按用户名/书名，需在填充后过滤）
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.toLowerCase();
            List<BorrowRecord> filtered = page.getRecords().stream()
                    .filter(r -> (r.getUsername() != null && r.getUsername().toLowerCase().contains(kw))
                            || (r.getBookTitle() != null && r.getBookTitle().toLowerCase().contains(kw)))
                    .collect(Collectors.toList());
            page.setRecords(filtered);
        }

        // 计算逾期标记
        markOverdue(page.getRecords());
        return page;
    }

    public long countBorrowed() {
        return borrowRecordMapper.selectCount(
                new LambdaQueryWrapper<BorrowRecord>().eq(BorrowRecord::getStatus, "BORROWED"));
    }

    public long countOverdue() {
        String now = LocalDateTime.now().format(FMT);
        return borrowRecordMapper.selectCount(
                new LambdaQueryWrapper<BorrowRecord>()
                        .eq(BorrowRecord::getStatus, "BORROWED")
                        .lt(BorrowRecord::getDueDate, now));
    }

    private void fillExtraInfo(List<BorrowRecord> records) {
        if (records.isEmpty()) return;
        List<Long> userIds = records.stream().map(BorrowRecord::getUserId).distinct().collect(Collectors.toList());
        List<Long> bookIds = records.stream().map(BorrowRecord::getBookId).distinct().collect(Collectors.toList());
        Map<Long, String> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername));
        Map<Long, String> bookMap = bookMapper.selectBatchIds(bookIds).stream()
                .collect(Collectors.toMap(Book::getId, Book::getTitle));
        records.forEach(r -> {
            r.setUsername(userMap.get(r.getUserId()));
            r.setBookTitle(bookMap.get(r.getBookId()));
        });
    }

    private void markOverdue(List<BorrowRecord> records) {
        LocalDateTime now = LocalDateTime.now();
        records.forEach(r -> {
            if ("BORROWED".equals(r.getStatus()) && r.getDueDate() != null) {
                LocalDateTime due = LocalDateTime.parse(r.getDueDate(), FMT);
                r.setOverdue(now.isAfter(due));
            } else {
                r.setOverdue(false);
            }
        });
    }
}
