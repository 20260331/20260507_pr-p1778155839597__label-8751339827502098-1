package com.library.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.entity.Book;
import com.library.entity.Reservation;
import com.library.entity.User;
import com.library.exception.BusinessException;
import com.library.mapper.BookMapper;
import com.library.mapper.ReservationMapper;
import com.library.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationMapper reservationMapper;

    @Mock
    private BookMapper bookMapper;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private ReservationService reservationService;

    private User testUser;
    private Book testBookWithStock;
    private Book testBookNoStock;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");
        testUser.setStatus(1);

        testBookWithStock = new Book();
        testBookWithStock.setId(1L);
        testBookWithStock.setTitle("测试图书");
        testBookWithStock.setAvailableStock(5);

        testBookNoStock = new Book();
        testBookNoStock.setId(2L);
        testBookNoStock.setTitle("热门图书");
        testBookNoStock.setAvailableStock(0);
    }

    @Test
    @DisplayName("创建预约成功 - 库存为0时")
    void testCreateReservation_Success() {
        when(userMapper.selectById(1L)).thenReturn(testUser);
        when(bookMapper.selectById(2L)).thenReturn(testBookNoStock);
        when(reservationMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(reservationMapper.insert(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation r = invocation.getArgument(0);
            r.setId(100L);
            return 1;
        });

        Reservation result = reservationService.createReservation(1L, 2L);

        assertNotNull(result);
        assertEquals(1L, result.getUserId());
        assertEquals(2L, result.getBookId());
        assertEquals(ReservationService.STATUS_PENDING, result.getStatus());
        assertEquals(1, result.getQueuePosition());
        verify(reservationMapper).insert(any(Reservation.class));
    }

    @Test
    @DisplayName("创建预约失败 - 用户不存在")
    void testCreateReservation_UserNotFound() {
        when(userMapper.selectById(999L)).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> reservationService.createReservation(999L, 2L));
        assertEquals("用户不存在", exception.getMessage());
        verify(reservationMapper, never()).insert(any());
    }

    @Test
    @DisplayName("创建预约失败 - 用户被禁用")
    void testCreateReservation_UserDisabled() {
        User disabledUser = new User();
        disabledUser.setId(2L);
        disabledUser.setStatus(0);
        when(userMapper.selectById(2L)).thenReturn(disabledUser);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> reservationService.createReservation(2L, 2L));
        assertEquals("该用户已被禁用，无法预约", exception.getMessage());
    }

    @Test
    @DisplayName("创建预约失败 - 图书不存在")
    void testCreateReservation_BookNotFound() {
        when(userMapper.selectById(1L)).thenReturn(testUser);
        when(bookMapper.selectById(999L)).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> reservationService.createReservation(1L, 999L));
        assertEquals("图书不存在", exception.getMessage());
    }

    @Test
    @DisplayName("创建预约失败 - 有库存时不能预约")
    void testCreateReservation_BookHasStock() {
        when(userMapper.selectById(1L)).thenReturn(testUser);
        when(bookMapper.selectById(1L)).thenReturn(testBookWithStock);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> reservationService.createReservation(1L, 1L));
        assertEquals("该图书当前有库存，可以直接借阅", exception.getMessage());
    }

    @Test
    @DisplayName("创建预约失败 - 已存在未完成的预约")
    void testCreateReservation_DuplicateReservation() {
        when(userMapper.selectById(1L)).thenReturn(testUser);
        when(bookMapper.selectById(2L)).thenReturn(testBookNoStock);
        when(reservationMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> reservationService.createReservation(1L, 2L));
        assertEquals("您已经预约过该书，请等待通知", exception.getMessage());
    }

    @Test
    @DisplayName("创建预约 - 排队位置正确递增")
    void testCreateReservation_QueuePositionIncrement() {
        when(userMapper.selectById(1L)).thenReturn(testUser);
        when(bookMapper.selectById(2L)).thenReturn(testBookNoStock);
        when(reservationMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(3L);
        when(reservationMapper.insert(any(Reservation.class))).thenReturn(1);

        Reservation result = reservationService.createReservation(1L, 2L);

        assertEquals(4, result.getQueuePosition());
    }

    @Test
    @DisplayName("取消预约成功")
    void testCancelReservation_Success() {
        Reservation reservation = new Reservation();
        reservation.setId(1L);
        reservation.setUserId(1L);
        reservation.setBookId(2L);
        reservation.setStatus(ReservationService.STATUS_PENDING);

        when(reservationMapper.selectById(1L)).thenReturn(reservation);
        when(reservationMapper.updateById(any(Reservation.class))).thenReturn(1);

        reservationService.cancelReservation(1L, 1L);

        ArgumentCaptor<Reservation> captor = ArgumentCaptor.forClass(Reservation.class);
        verify(reservationMapper).updateById(captor.capture());
        assertEquals(ReservationService.STATUS_CANCELLED, captor.getValue().getStatus());
    }

    @Test
    @DisplayName("取消预约失败 - 预约不存在")
    void testCancelReservation_NotFound() {
        when(reservationMapper.selectById(999L)).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> reservationService.cancelReservation(999L, 1L));
        assertEquals("预约记录不存在", exception.getMessage());
    }

    @Test
    @DisplayName("取消预约失败 - 状态不允许取消")
    void testCancelReservation_InvalidStatus() {
        Reservation reservation = new Reservation();
        reservation.setId(1L);
        reservation.setUserId(1L);
        reservation.setStatus(ReservationService.STATUS_FULFILLED);

        when(reservationMapper.selectById(1L)).thenReturn(reservation);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> reservationService.cancelReservation(1L, 1L));
        assertEquals("该预约状态不允许取消", exception.getMessage());
    }

    @Test
    @DisplayName("取消预约失败 - 无权取消他人预约")
    void testCancelReservation_NotOwner() {
        Reservation reservation = new Reservation();
        reservation.setId(1L);
        reservation.setUserId(2L);
        reservation.setStatus(ReservationService.STATUS_PENDING);

        when(reservationMapper.selectById(1L)).thenReturn(reservation);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> reservationService.cancelReservation(1L, 1L));
        assertEquals("无权取消他人的预约", exception.getMessage());
    }

    @Test
    @DisplayName("归还时处理预约 - 通知排队第一的用户")
    void testProcessReservationOnReturn_NotifyFirstUser() {
        Book book = new Book();
        book.setId(2L);
        book.setTitle("热门图书");
        book.setAvailableStock(1);

        Reservation reservation1 = new Reservation();
        reservation1.setId(1L);
        reservation1.setUserId(1L);
        reservation1.setBookId(2L);
        reservation1.setQueuePosition(1);
        reservation1.setStatus(ReservationService.STATUS_PENDING);

        Reservation reservation2 = new Reservation();
        reservation2.setId(2L);
        reservation2.setUserId(2L);
        reservation2.setBookId(2L);
        reservation2.setQueuePosition(2);
        reservation2.setStatus(ReservationService.STATUS_PENDING);

        when(bookMapper.selectById(2L)).thenReturn(book);
        when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Arrays.asList(reservation1, reservation2));
        when(userMapper.selectById(1L)).thenReturn(testUser);

        reservationService.processReservationOnReturn(2L);

        ArgumentCaptor<Reservation> captor = ArgumentCaptor.forClass(Reservation.class);
        verify(reservationMapper, times(1)).updateById(captor.capture());
        List<Reservation> updated = captor.getAllValues();
        assertEquals(1, updated.size());
        assertEquals(ReservationService.STATUS_NOTIFIED, updated.get(0).getStatus());
        assertNull(updated.get(0).getNotifiedAt());
        assertEquals(1L, updated.get(0).getId());
    }

    @Test
    @DisplayName("归还时处理预约 - 库存足够时通知多个用户")
    void testProcessReservationOnReturn_NotifyMultipleUsers() {
        Book book = new Book();
        book.setId(2L);
        book.setTitle("热门图书");
        book.setAvailableStock(2);

        Reservation r1 = createPendingReservation(1L, 1L);
        Reservation r2 = createPendingReservation(2L, 2L);
        Reservation r3 = createPendingReservation(3L, 3L);

        when(bookMapper.selectById(2L)).thenReturn(book);
        when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Arrays.asList(r1, r2, r3));
        when(userMapper.selectById(anyLong())).thenReturn(testUser);

        reservationService.processReservationOnReturn(2L);

        ArgumentCaptor<Reservation> captor = ArgumentCaptor.forClass(Reservation.class);
        verify(reservationMapper, times(2)).updateById(captor.capture());
        List<Reservation> updated = captor.getAllValues();
        assertEquals(2, updated.size());
        assertEquals(ReservationService.STATUS_NOTIFIED, updated.get(0).getStatus());
        assertEquals(ReservationService.STATUS_NOTIFIED, updated.get(1).getStatus());
    }

    @Test
    @DisplayName("归还时处理预约 - 无等待预约时不处理")
    void testProcessReservationOnReturn_NoPendingReservations() {
        Book book = new Book();
        book.setId(2L);
        book.setAvailableStock(1);

        when(bookMapper.selectById(2L)).thenReturn(book);
        when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

        reservationService.processReservationOnReturn(2L);

        verify(reservationMapper, never()).updateById(any());
    }

    @Test
    @DisplayName("归还时处理预约 - 无库存时不处理")
    void testProcessReservationOnReturn_NoStock() {
        Book book = new Book();
        book.setId(2L);
        book.setAvailableStock(0);

        when(bookMapper.selectById(2L)).thenReturn(book);

        reservationService.processReservationOnReturn(2L);

        verify(reservationMapper, never()).selectList(any());
    }

    @Test
    @DisplayName("获取图书预约状态 - 用户未预约")
    void testGetBookReservationStatus_UserNotReserved() {
        when(reservationMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(3L);
        when(reservationMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        Map<String, Object> result = reservationService.getBookReservationStatus(2L, 1L);

        assertEquals(3L, result.get("pendingCount"));
        assertEquals(false, result.get("userHasReservation"));
        assertEquals(0, result.get("userQueuePosition"));
        assertEquals("", result.get("userReservationStatus"));
    }

    @Test
    @DisplayName("获取图书预约状态 - 用户已预约")
    void testGetBookReservationStatus_UserReserved() {
        Reservation reservation = new Reservation();
        reservation.setId(1L);
        reservation.setQueuePosition(2);
        reservation.setStatus(ReservationService.STATUS_PENDING);

        when(reservationMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(5L);
        when(reservationMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(reservation);

        Map<String, Object> result = reservationService.getBookReservationStatus(2L, 1L);

        assertEquals(5L, result.get("pendingCount"));
        assertEquals(true, result.get("userHasReservation"));
        assertEquals(2, result.get("userQueuePosition"));
        assertEquals(ReservationService.STATUS_PENDING, result.get("userReservationStatus"));
    }

    private Reservation createPendingReservation(Long id, Long queuePos) {
        Reservation r = new Reservation();
        r.setId(id);
        r.setBookId(2L);
        r.setQueuePosition(queuePos.intValue());
        r.setStatus(ReservationService.STATUS_PENDING);
        return r;
    }

    @Test
    @DisplayName("获取待通知预约 - 返回NOTIFIED且notifiedAt为null的记录")
    void testGetPendingNotifications_ReturnsUnread() {
        Reservation r1 = new Reservation();
        r1.setId(1L);
        r1.setUserId(1L);
        r1.setBookId(2L);
        r1.setStatus(ReservationService.STATUS_NOTIFIED);
        r1.setNotifiedAt(null);
        r1.setBookTitle("测试图书");

        Reservation r2 = new Reservation();
        r2.setId(2L);
        r2.setUserId(1L);
        r2.setBookId(3L);
        r2.setStatus(ReservationService.STATUS_NOTIFIED);
        r2.setNotifiedAt("2026-05-07 10:00:00");

        when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Arrays.asList(r1));
        when(userMapper.selectBatchIds(any())).thenReturn(Arrays.asList(testUser));
        when(bookMapper.selectBatchIds(any())).thenReturn(Arrays.asList(testBookNoStock));

        List<Reservation> result = reservationService.getPendingNotifications(1L);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getId());
        assertNull(result.get(0).getNotifiedAt());
    }

    @Test
    @DisplayName("获取待通知预约 - 没有待通知时返回空列表")
    void testGetPendingNotifications_NoNotifications() {
        when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Collections.emptyList());

        List<Reservation> result = reservationService.getPendingNotifications(1L);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("标记通知已读 - 状态为NOTIFIED且notifiedAt为null时设置时间")
    void testMarkNotificationRead_SetsNotifiedAt() {
        Reservation reservation = new Reservation();
        reservation.setId(1L);
        reservation.setStatus(ReservationService.STATUS_NOTIFIED);
        reservation.setNotifiedAt(null);

        when(reservationMapper.selectById(1L)).thenReturn(reservation);
        when(reservationMapper.updateById(any(Reservation.class))).thenReturn(1);

        reservationService.markNotificationRead(1L);

        ArgumentCaptor<Reservation> captor = ArgumentCaptor.forClass(Reservation.class);
        verify(reservationMapper).updateById(captor.capture());
        assertNotNull(captor.getValue().getNotifiedAt());
    }

    @Test
    @DisplayName("标记通知已读 - 通知不存在时不处理")
    void testMarkNotificationRead_NotFound() {
        when(reservationMapper.selectById(999L)).thenReturn(null);

        reservationService.markNotificationRead(999L);

        verify(reservationMapper, never()).updateById(any());
    }

    @Test
    @DisplayName("标记通知已读 - 状态不是NOTIFIED时不处理")
    void testMarkNotificationRead_WrongStatus() {
        Reservation reservation = new Reservation();
        reservation.setId(1L);
        reservation.setStatus(ReservationService.STATUS_PENDING);

        when(reservationMapper.selectById(1L)).thenReturn(reservation);

        reservationService.markNotificationRead(1L);

        verify(reservationMapper, never()).updateById(any());
    }

    @Test
    @DisplayName("标记通知已读 - 已经是notifiedAt不为null时不重复设置")
    void testMarkNotificationRead_AlreadyRead() {
        Reservation reservation = new Reservation();
        reservation.setId(1L);
        reservation.setStatus(ReservationService.STATUS_NOTIFIED);
        reservation.setNotifiedAt("2026-05-07 10:00:00");

        when(reservationMapper.selectById(1L)).thenReturn(reservation);

        reservationService.markNotificationRead(1L);

        verify(reservationMapper, never()).updateById(any());
    }

    @Test
    @DisplayName("获取图书预约状态 - 用户状态为NOTIFIED时页面显示正确")
    void testGetBookReservationStatus_UserNotified() {
        Reservation reservation = new Reservation();
        reservation.setId(1L);
        reservation.setQueuePosition(1);
        reservation.setStatus(ReservationService.STATUS_NOTIFIED);

        when(reservationMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(reservationMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(reservation);

        Map<String, Object> result = reservationService.getBookReservationStatus(2L, 1L);

        assertEquals(true, result.get("userHasReservation"));
        assertEquals(1, result.get("userQueuePosition"));
        assertEquals(ReservationService.STATUS_NOTIFIED, result.get("userReservationStatus"));
    }

    @Test
    @DisplayName("取消预约后 - 重新调整排队位置")
    void testCancelReservation_AdjustsQueuePositions() {
        Reservation reservation = new Reservation();
        reservation.setId(1L);
        reservation.setUserId(1L);
        reservation.setBookId(2L);
        reservation.setStatus(ReservationService.STATUS_PENDING);
        reservation.setQueuePosition(2);

        Reservation r2 = new Reservation();
        r2.setId(2L);
        r2.setBookId(2L);
        r2.setStatus(ReservationService.STATUS_PENDING);
        r2.setQueuePosition(1);

        Reservation r3 = new Reservation();
        r3.setId(3L);
        r3.setBookId(2L);
        r3.setStatus(ReservationService.STATUS_PENDING);
        r3.setQueuePosition(3);

        when(reservationMapper.selectById(1L)).thenReturn(reservation);
        when(reservationMapper.updateById(any(Reservation.class))).thenReturn(1);
        when(reservationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(Arrays.asList(r2, r3));

        reservationService.cancelReservation(1L, 1L);

        ArgumentCaptor<Reservation> captor = ArgumentCaptor.forClass(Reservation.class);
        verify(reservationMapper, times(3)).updateById(captor.capture());
        List<Reservation> updated = captor.getAllValues();

        assertEquals(ReservationService.STATUS_CANCELLED, updated.get(0).getStatus());
        assertEquals(1, updated.get(1).getQueuePosition());
        assertEquals(2, updated.get(2).getQueuePosition());
    }
}
