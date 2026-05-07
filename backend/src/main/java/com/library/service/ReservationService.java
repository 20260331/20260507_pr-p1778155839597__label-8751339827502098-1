package com.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.library.entity.Book;
import com.library.entity.Reservation;
import com.library.entity.User;
import com.library.exception.BusinessException;
import com.library.mapper.BookMapper;
import com.library.mapper.ReservationMapper;
import com.library.mapper.UserMapper;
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
public class ReservationService {

    private final ReservationMapper reservationMapper;
    private final BookMapper bookMapper;
    private final UserMapper userMapper;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 预约状态 */
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_NOTIFIED = "NOTIFIED";
    public static final String STATUS_CANCELLED = "CANCELLED";
    public static final String STATUS_FULFILLED = "FULFILLED";

    @Transactional
    public Reservation createReservation(Long userId, Long bookId) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new BusinessException("用户不存在");
        if (user.getStatus() != null && user.getStatus() != 1) throw new BusinessException("该用户已被禁用，无法预约");

        Book book = bookMapper.selectById(bookId);
        if (book == null) throw new BusinessException("图书不存在");

        if (book.getAvailableStock() > 0) {
            throw new BusinessException("该图书当前有库存，可以直接借阅");
        }

        Long existingCount = reservationMapper.selectCount(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getUserId, userId)
                        .eq(Reservation::getBookId, bookId)
                        .in(Reservation::getStatus, STATUS_PENDING, STATUS_NOTIFIED));
        if (existingCount > 0) {
            throw new BusinessException("您已经预约过该书，请等待通知");
        }

        long pendingCount = reservationMapper.selectCount(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getBookId, bookId)
                        .eq(Reservation::getStatus, STATUS_PENDING));

        Reservation reservation = new Reservation();
        reservation.setUserId(userId);
        reservation.setBookId(bookId);
        reservation.setStatus(STATUS_PENDING);
        reservation.setQueuePosition((int) pendingCount + 1);
        reservationMapper.insert(reservation);

        log.info("预约成功: userId={}, bookId={}, queuePosition={}", userId, bookId, reservation.getQueuePosition());
        return reservation;
    }

    @Transactional
    public void cancelReservation(Long reservationId, Long userId) {
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null) throw new BusinessException("预约记录不存在");

        if (!STATUS_PENDING.equals(reservation.getStatus()) && !STATUS_NOTIFIED.equals(reservation.getStatus())) {
            throw new BusinessException("该预约状态不允许取消");
        }

        if (!reservation.getUserId().equals(userId)) {
            throw new BusinessException("无权取消他人的预约");
        }

        reservation.setStatus(STATUS_CANCELLED);
        reservationMapper.updateById(reservation);

        adjustQueuePositions(reservation.getBookId());
        log.info("预约取消: reservationId={}, userId={}, bookId={}", reservationId, userId, reservation.getBookId());
    }

    @Transactional
    public void processReservationOnReturn(Long bookId) {
        Book book = bookMapper.selectById(bookId);
        if (book == null || book.getAvailableStock() <= 0) {
            return;
        }

        List<Reservation> pendingList = reservationMapper.selectList(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getBookId, bookId)
                        .eq(Reservation::getStatus, STATUS_PENDING)
                        .orderByAsc(Reservation::getQueuePosition)
                        .orderByAsc(Reservation::getId));

        if (pendingList.isEmpty()) {
            return;
        }

        int availableStock = book.getAvailableStock();
        int processedCount = 0;

        for (Reservation reservation : pendingList) {
            if (processedCount >= availableStock) {
                break;
            }

            reservation.setStatus(STATUS_NOTIFIED);
            reservationMapper.updateById(reservation);
            processedCount++;

            User user = userMapper.selectById(reservation.getUserId());
            String username = user != null ? user.getUsername() : "Unknown";
            log.info("预约通知: 图书《{}》已可借阅，通知用户: {}", book.getTitle(), username);
        }

        adjustQueuePositions(bookId);
    }

    @Transactional
    public void markAsFulfilled(Long reservationId) {
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null) throw new BusinessException("预约记录不存在");

        if (!STATUS_NOTIFIED.equals(reservation.getStatus())) {
            throw new BusinessException("该预约状态不允许标记为已完成");
        }

        reservation.setStatus(STATUS_FULFILLED);
        reservationMapper.updateById(reservation);
        log.info("预约完成: reservationId={}", reservationId);
    }

    public Page<Reservation> page(int pageNum, int pageSize, String status, Long userId, Long bookId) {
        LambdaQueryWrapper<Reservation> wrapper = new LambdaQueryWrapper<>();
        if (userId != null) {
            wrapper.eq(Reservation::getUserId, userId);
        }
        if (bookId != null) {
            wrapper.eq(Reservation::getBookId, bookId);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(Reservation::getStatus, status);
        }
        wrapper.orderByDesc(Reservation::getId);
        Page<Reservation> page = reservationMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        fillExtraInfo(page.getRecords());
        return page;
    }

    public Map<String, Object> getBookReservationStatus(Long bookId, Long userId) {
        long pendingCount = reservationMapper.selectCount(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getBookId, bookId)
                        .eq(Reservation::getStatus, STATUS_PENDING));

        boolean userHasReservation = false;
        Integer userQueuePosition = null;
        String userReservationStatus = null;

        if (userId != null) {
            Reservation userReservation = reservationMapper.selectOne(
                    new LambdaQueryWrapper<Reservation>()
                            .eq(Reservation::getUserId, userId)
                            .eq(Reservation::getBookId, bookId)
                            .in(Reservation::getStatus, STATUS_PENDING, STATUS_NOTIFIED)
                            .orderByDesc(Reservation::getId)
                            .last("LIMIT 1"));

            if (userReservation != null) {
                userHasReservation = true;
                userQueuePosition = userReservation.getQueuePosition();
                userReservationStatus = userReservation.getStatus();
            }
        }

        return Map.of(
                "pendingCount", pendingCount,
                "userHasReservation", userHasReservation,
                "userQueuePosition", userQueuePosition != null ? userQueuePosition : 0,
                "userReservationStatus", userReservationStatus != null ? userReservationStatus : ""
        );
    }

    public List<Reservation> getPendingNotifications(Long userId) {
        List<Reservation> list = reservationMapper.selectList(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getUserId, userId)
                        .eq(Reservation::getStatus, STATUS_NOTIFIED)
                        .isNull(Reservation::getNotifiedAt)
                        .orderByAsc(Reservation::getId));
        fillExtraInfo(list);
        return list;
    }

    @Transactional
    public void markNotificationRead(Long reservationId) {
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null) return;
        if (!STATUS_NOTIFIED.equals(reservation.getStatus())) return;
        if (reservation.getNotifiedAt() == null) {
            reservation.setNotifiedAt(LocalDateTime.now().format(FMT));
            reservationMapper.updateById(reservation);
        }
    }

    private void adjustQueuePositions(Long bookId) {
        List<Reservation> pendingList = reservationMapper.selectList(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getBookId, bookId)
                        .eq(Reservation::getStatus, STATUS_PENDING)
                        .orderByAsc(Reservation::getQueuePosition)
                        .orderByAsc(Reservation::getId));

        for (int i = 0; i < pendingList.size(); i++) {
            Reservation r = pendingList.get(i);
            if (r.getQueuePosition() != i + 1) {
                r.setQueuePosition(i + 1);
                reservationMapper.updateById(r);
            }
        }
    }

    private void fillExtraInfo(List<Reservation> records) {
        if (records.isEmpty()) return;
        List<Long> userIds = records.stream().map(Reservation::getUserId).distinct().collect(Collectors.toList());
        List<Long> bookIds = records.stream().map(Reservation::getBookId).distinct().collect(Collectors.toList());
        Map<Long, String> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername));
        Map<Long, Book> bookMap = bookMapper.selectBatchIds(bookIds).stream()
                .collect(Collectors.toMap(Book::getId, b -> b));
        records.forEach(r -> {
            r.setUsername(userMap.get(r.getUserId()));
            Book book = bookMap.get(r.getBookId());
            if (book != null) {
                r.setBookTitle(book.getTitle());
                r.setBookAuthor(book.getAuthor());
            }
        });
    }
}
