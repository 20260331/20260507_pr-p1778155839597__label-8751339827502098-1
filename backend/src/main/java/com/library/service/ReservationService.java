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

    @Transactional
    public void reserve(Long userId, Long bookId) {
        User user = userMapper.selectById(userId);
        if (user == null) throw new BusinessException("用户不存在");
        if (user.getStatus() != null && user.getStatus() != 1) throw new BusinessException("该用户已被禁用");

        Book book = bookMapper.selectById(bookId);
        if (book == null) throw new BusinessException("图书不存在");

        long existingCount = reservationMapper.selectCount(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getUserId, userId)
                        .eq(Reservation::getBookId, bookId)
                        .in(Reservation::getStatus, List.of("WAITING", "NOTIFIED")));
        if (existingCount > 0) throw new BusinessException("您已预约过该图书，请勿重复预约");

        Long maxPos = getMaxQueuePosition(bookId);
        int nextPos = (maxPos == null) ? 1 : maxPos.intValue() + 1;

        Reservation reservation = new Reservation();
        reservation.setUserId(userId);
        reservation.setBookId(bookId);
        reservation.setStatus("WAITING");
        reservation.setQueuePosition(nextPos);
        reservationMapper.insert(reservation);
        log.info("图书预约: userId={}, bookId={}, queuePosition={}", userId, bookId, nextPos);
    }

    @Transactional
    public void cancel(Long reservationId) {
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null) throw new BusinessException("预约记录不存在");
        if (!"WAITING".equals(reservation.getStatus()) && !"NOTIFIED".equals(reservation.getStatus())) {
            throw new BusinessException("该预约已处理，无法取消");
        }

        reservation.setStatus("CANCELLED");
        reservationMapper.updateById(reservation);
        rebuildQueuePositions(reservation.getBookId());
        log.info("取消预约: reservationId={}", reservationId);
    }

    @Transactional
    public Reservation notifyNextInQueue(Long bookId) {
        Reservation next = reservationMapper.selectOne(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getBookId, bookId)
                        .eq(Reservation::getStatus, "WAITING")
                        .orderByAsc(Reservation::getQueuePosition)
                        .last("LIMIT 1"));
        if (next == null) return null;

        next.setStatus("NOTIFIED");
        next.setNotifiedAt(LocalDateTime.now().format(FMT));
        reservationMapper.updateById(next);
        log.info("预约通知: reservationId={}, userId={}, bookId={}", next.getId(), next.getUserId(), bookId);
        return next;
    }

    @Transactional
    public void fulfill(Long reservationId) {
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null) throw new BusinessException("预约记录不存在");
        if (!"NOTIFIED".equals(reservation.getStatus())) throw new BusinessException("该预约尚未被通知，无法完成");

        reservation.setStatus("FULFILLED");
        reservationMapper.updateById(reservation);
        rebuildQueuePositions(reservation.getBookId());
        log.info("预约完成: reservationId={}", reservationId);
    }

    public Page<Reservation> page(int pageNum, int pageSize, String status, Long userId) {
        LambdaQueryWrapper<Reservation> wrapper = new LambdaQueryWrapper<>();
        if (userId != null) {
            wrapper.eq(Reservation::getUserId, userId);
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(Reservation::getStatus, status);
        }
        wrapper.orderByAsc(Reservation::getQueuePosition);
        wrapper.orderByDesc(Reservation::getId);
        Page<Reservation> page = reservationMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        fillExtraInfo(page.getRecords());
        return page;
    }

    public long countWaiting(Long bookId) {
        return reservationMapper.selectCount(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getBookId, bookId)
                        .eq(Reservation::getStatus, "WAITING"));
    }

    public Reservation getById(Long reservationId) {
        return reservationMapper.selectById(reservationId);
    }

    private Long getMaxQueuePosition(Long bookId) {
        List<Reservation> list = reservationMapper.selectList(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getBookId, bookId)
                        .in(Reservation::getStatus, List.of("WAITING", "NOTIFIED"))
                        .orderByDesc(Reservation::getQueuePosition)
                        .last("LIMIT 1"));
        if (list.isEmpty()) return null;
        return list.get(0).getQueuePosition().longValue();
    }

    void rebuildQueuePositions(Long bookId) {
        List<Reservation> active = reservationMapper.selectList(
                new LambdaQueryWrapper<Reservation>()
                        .eq(Reservation::getBookId, bookId)
                        .in(Reservation::getStatus, List.of("WAITING", "NOTIFIED"))
                        .orderByAsc(Reservation::getId));
        for (int i = 0; i < active.size(); i++) {
            Reservation r = active.get(i);
            int newPos = i + 1;
            if (!Integer.valueOf(newPos).equals(r.getQueuePosition())) {
                r.setQueuePosition(newPos);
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
        Map<Long, String> bookMap = bookMapper.selectBatchIds(bookIds).stream()
                .collect(Collectors.toMap(Book::getId, Book::getTitle));
        records.forEach(r -> {
            r.setUsername(userMap.get(r.getUserId()));
            r.setBookTitle(bookMap.get(r.getBookId()));
        });
    }
}
